package com.example.mob1.data.auth

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.mob1.BuildConfig
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.*
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** OIDC client for the MOB development environment. Tokens are kept in memory for this first test. */
object AuthManager {
    const val SERVER_ORIGIN = "http://192.168.130.95:5173"
    const val ISSUER = "$SERVER_ORIGIN/realms/mobilisation"
    private const val OIDC_ENDPOINT = "$ISSUER/protocol/openid-connect"
    const val TOKEN_ENDPOINT = "$OIDC_ENDPOINT/token"
    const val AUTH_ENDPOINT = "$OIDC_ENDPOINT/auth"
    const val CLIENT_ID = "mobilisation-mobile"
    const val REDIRECT_URI = "com.example.mob1:/oauth2redirect"

    val serviceConfig = AuthorizationServiceConfiguration(
        Uri.parse(AUTH_ENDPOINT),
        Uri.parse(TOKEN_ENDPOINT)
    )

    private val mutex = Mutex()

    @Volatile
    private var authState: AuthState = AuthState(serviceConfig)

    @Volatile
    private var authService: AuthorizationService? = null

    fun getAuthService(context: Context): AuthorizationService {
        val existingService = authService
        if (existingService != null) return existingService
        return synchronized(this) {
            authService ?: run {
                check(BuildConfig.DEBUG) {
                    "Le serveur MOB HTTP local est réservé à la variante debug. Configurez HTTPS avant une version release."
                }
                // The local test server is HTTP. Permit only the exact token endpoint.
                val tokenEndpointOnly = ConnectionBuilder { uri ->
                    require(uri.toString() == TOKEN_ENDPOINT) { "Unexpected OIDC endpoint" }
                    (URL(TOKEN_ENDPOINT).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 15_000
                        readTimeout = 20_000
                    }
                }
                val config = AppAuthConfiguration.Builder()
                    .setConnectionBuilder(tokenEndpointOnly)
                    .setSkipIssuerHttpsCheck(true) // Debug/test server only.
                    .build()
                AuthorizationService(context.applicationContext, config).also { authService = it }
            }
        }
    }

    fun buildLoginRequest(): AuthorizationRequest {
        return AuthorizationRequest.Builder(
            serviceConfig,
            CLIENT_ID,
            ResponseTypeValues.CODE,
            Uri.parse(REDIRECT_URI)
        ).setScopes("openid", "profile").build()
    }

    suspend fun performTokenExchange(
        context: Context,
        response: AuthorizationResponse
    ): AuthExchangeResult = mutex.withLock {
        suspendCancellableCoroutine { continuation ->
            val request = response.request
            val expectedRedirect = Uri.parse(REDIRECT_URI)
            val validResponse = request.clientId == CLIENT_ID &&
                request.redirectUri == expectedRedirect &&
                request.configuration.authorizationEndpoint.toString() == AUTH_ENDPOINT &&
                request.configuration.tokenEndpoint.toString() == TOKEN_ENDPOINT

            if (!validResponse) {
                if (continuation.isActive) {
                    continuation.resume(AuthExchangeResult(false, "La réponse Keycloak ne correspond pas à la configuration MOB."))
                }
                return@suspendCancellableCoroutine
            }

            // Always create AuthState from response so lastAuthorizationResponse is populated
            val newState = AuthState(response, null)
            val service = getAuthService(context)

            try {
                service.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, exception ->
                    newState.update(tokenResponse, exception)
                    authState = newState

                    if (!continuation.isActive) return@performTokenRequest
                    if (tokenResponse?.accessToken?.isNotBlank() == true) {
                        continuation.resume(AuthExchangeResult(true, null))
                    } else {
                        continuation.resume(
                            AuthExchangeResult(
                                false,
                                exception?.localizedMessage ?: "Keycloak n'a pas retourné de jeton d'accès."
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "Token exchange failed: ${e.message}")
                if (continuation.isActive) {
                    continuation.resume(AuthExchangeResult(false, e.localizedMessage ?: "Échec de l'échange de jetons."))
                }
            }
        }
    }

    suspend fun getFreshAccessToken(context: Context): String? = mutex.withLock {
        if (!authState.isAuthorized) {
            return@withLock null
        }

        val currentRefreshToken = authState.refreshToken

        // Check if manual refresh is needed (e.g., lastAuthorizationResponse == null or needsTokenRefresh)
        if (authState.needsTokenRefresh && authState.lastAuthorizationResponse == null && !currentRefreshToken.isNullOrBlank()) {
            return@withLock performManualRefresh(context, currentRefreshToken)
        }

        // Standard AppAuth token refresh action
        suspendCancellableCoroutine { continuation ->
            try {
                val service = getAuthService(context)
                authState.performActionWithFreshTokens(service) { accessToken, _, exception ->
                    if (!continuation.isActive) return@performActionWithFreshTokens
                    if (exception != null) {
                        Log.d("MOB_API_RAW", "Token refresh action failed: ${exception.message}")
                        continuation.resume(null)
                    } else {
                        continuation.resume(accessToken)
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "performActionWithFreshTokens exception: ${e.message}")
                if (currentRefreshToken.isNullOrBlank()) {
                    logout()
                    if (continuation.isActive) continuation.resume(null)
                } else {
                    // Try manual refresh fallback if performActionWithFreshTokens threw an IllegalStateException
                    val refreshedToken = runCatching { performManualRefreshSync(context, currentRefreshToken) }.getOrNull()
                    if (refreshedToken == null) {
                        logout()
                    }
                    if (continuation.isActive) continuation.resume(refreshedToken)
                }
            }
        }
    }

    private suspend fun performManualRefresh(context: Context, refreshToken: String): String? =
        suspendCancellableCoroutine { continuation ->
            try {
                val refreshRequest = TokenRequest.Builder(serviceConfig, CLIENT_ID)
                    .setGrantType(GrantTypeValues.REFRESH_TOKEN)
                    .setRefreshToken(refreshToken)
                    .build()

                val service = getAuthService(context)
                service.performTokenRequest(refreshRequest) { tokenResponse, exception ->
                    if (tokenResponse != null) {
                        authState.update(tokenResponse, exception)
                    }
                    if (!continuation.isActive) return@performTokenRequest
                    if (exception == null && tokenResponse?.accessToken?.isNotBlank() == true) {
                        continuation.resume(tokenResponse.accessToken)
                    } else {
                        Log.d("MOB_API_RAW", "Manual refresh failed: ${exception?.message}")
                        logout()
                        continuation.resume(null)
                    }
                }
            } catch (e: Exception) {
                Log.d("MOB_API_RAW", "Manual refresh exception: ${e.message}")
                logout()
                if (continuation.isActive) continuation.resume(null)
            }
        }

    private fun performManualRefreshSync(context: Context, refreshToken: String): String? {
        val refreshRequest = TokenRequest.Builder(serviceConfig, CLIENT_ID)
            .setGrantType(GrantTypeValues.REFRESH_TOKEN)
            .setRefreshToken(refreshToken)
            .build()

        var resultToken: String? = null
        val latch = CountDownLatch(1)

        val service = getAuthService(context)
        service.performTokenRequest(refreshRequest) { tokenResponse, exception ->
            if (tokenResponse != null) {
                authState.update(tokenResponse, exception)
            }
            if (exception == null && tokenResponse?.accessToken?.isNotBlank() == true) {
                resultToken = tokenResponse.accessToken
            } else {
                Log.d("MOB_API_RAW", "Sync manual refresh failed: ${exception?.message}")
            }
            latch.countDown()
        }

        latch.await(15, TimeUnit.SECONDS)
        return resultToken
    }

    fun isAuthorized(): Boolean = authState.isAuthorized

    fun logout() {
        authState = AuthState(serviceConfig)
        synchronized(this) {
            authService?.dispose()
            authService = null
        }
    }
}

data class AuthExchangeResult(val success: Boolean, val message: String?)
