package com.example.mob1.data.auth

import android.content.Context
import android.net.Uri
import com.example.mob1.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.*
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL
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

    @Volatile
    private var authState: AuthState = AuthState()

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
        val serviceConfig = AuthorizationServiceConfiguration(
            Uri.parse(AUTH_ENDPOINT),
            Uri.parse(TOKEN_ENDPOINT)
        )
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
    ): AuthExchangeResult = suspendCancellableCoroutine { continuation ->
        val request = response.request
        val expectedRedirect = Uri.parse(REDIRECT_URI)
        val validResponse = request.clientId == CLIENT_ID &&
            request.redirectUri == expectedRedirect &&
            request.configuration.authorizationEndpoint.toString() == AUTH_ENDPOINT &&
            request.configuration.tokenEndpoint.toString() == TOKEN_ENDPOINT

        if (!validResponse) {
            continuation.resume(AuthExchangeResult(false, "La réponse Keycloak ne correspond pas à la configuration MOB."))
            return@suspendCancellableCoroutine
        }

        val service = getAuthService(context)
        service.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, exception ->
            authState.update(tokenResponse, exception)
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
    }

    suspend fun getFreshAccessToken(context: Context): String? = suspendCancellableCoroutine { continuation ->
        if (!authState.isAuthorized) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        getAuthService(context).let { service ->
            authState.performActionWithFreshTokens(service) { accessToken, _, exception ->
                if (!continuation.isActive) return@performActionWithFreshTokens
                continuation.resume(if (exception == null) accessToken else null)
            }
        }
    }

    fun isAuthorized(): Boolean = authState.isAuthorized

    fun logout() {
        authState = AuthState()
        synchronized(this) {
            authService?.dispose()
            authService = null
        }
    }
}

data class AuthExchangeResult(val success: Boolean, val message: String?)
