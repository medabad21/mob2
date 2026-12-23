package com.example.mob1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.mob1.data.auth.AuthManager
import com.example.mob1.data.repository.DossierRepositoryImpl
import com.example.mob1.domain.usecase.GetDossiersUseCase
import com.example.mob1.presentation.dossier.DossierScreen
import com.example.mob1.presentation.dossier.DossierViewModel
import kotlinx.coroutines.launch
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse

class MainActivity : ComponentActivity() {

    private lateinit var repository: DossierRepositoryImpl

    private val viewModel: DossierViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                repository = DossierRepositoryImpl(applicationContext)
                return DossierViewModel(GetDossiersUseCase(repository)) as T
            }
        }
    }

    private val authorizationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data

        if (data == null) {
            viewModel.onAuthenticationError(
                if (result.resultCode == RESULT_CANCELED)
                    "تم إلغاء تسجيل الدخول. يمكنك المحاولة مرة أخرى."
                else
                    "لم يتم استلام رد من Keycloak."
            )
            return@registerForActivityResult
        }

        val exception = AuthorizationException.fromIntent(data)
        val response = AuthorizationResponse.fromIntent(data)

        if (exception != null) {
            viewModel.onAuthenticationError(
                if (result.resultCode == RESULT_CANCELED) {
                    "تم إلغاء تسجيل الدخول. يمكنك المحاولة مرة أخرى."
                } else {
                    "فشل تسجيل الدخول عبر Keycloak: ${exception.errorDescription ?: "خطأ غير معروف"}"
                }
            )
            return@registerForActivityResult
        }

        if (response == null) {
            viewModel.onAuthenticationError(
                if (result.resultCode == RESULT_CANCELED) "تم إلغاء تسجيل الدخول. يمكنك المحاولة مرة أخرى."
                else "لم يتم استلام رد صالح من Keycloak."
            )
            return@registerForActivityResult
        }

        lifecycleScope.launch {
            val exchange = AuthManager.performTokenExchange(applicationContext, response)
            if (!exchange.success) {
                viewModel.onAuthenticationError(exchange.message ?: "فشل تبادل رمز الدخول.")
                return@launch
            }

            // First required MOB verification: authenticated identity and brigade scope.
            val meResult = repository.getSecurityMe()
            if (meResult.statusCode != 200 || meResult.body == null) {
                AuthManager.logout()
                viewModel.onAuthenticationError(
                    meResult.errorMessage ?: "GET /api/security/me a retourné HTTP ${meResult.statusCode}."
                )
                return@launch
            }

            val me = meResult.body
            val role = me.optString("role")
            val isActive = me.optBoolean("isActive", false)
            if (role != "BRIGADE" || !isActive) {
                AuthManager.logout()
                viewModel.onAuthenticationError(
                    "Accès refusé : le compte doit être actif et avoir le rôle BRIGADE. Rôle reçu : ${role.ifBlank { "absent" }}."
                )
                return@launch
            }

            val scopeResult = repository.getCurrentScope()
            if (scopeResult.statusCode != 200 || scopeResult.body == null) {
                AuthManager.logout()
                viewModel.onAuthenticationError(
                    scopeResult.errorMessage ?: "Impossible de confirmer le périmètre de la brigade."
                )
                return@launch
            }

            val meScopeId = me.optString("scopeUnitId")
            val currentScopeId = scopeResult.body.optString("id")
            val meScopeType = me.optString("scopeType")
            val currentScopeType = scopeResult.body.optString("type")
            if (meScopeId.isBlank() || currentScopeId.isBlank() || meScopeId != currentScopeId ||
                (meScopeType.isNotBlank() && meScopeType != "BRIGADE") ||
                (currentScopeType.isNotBlank() && currentScopeType != "BRIGADE")) {
                AuthManager.logout()
                viewModel.onAuthenticationError("Le périmètre retourné par le serveur ne correspond pas à une brigade active.")
                return@launch
            }

            val displayName = me.optString("displayName").ifBlank {
                me.optString("userName").ifBlank { "Compte BRIGADE" }
            }
            viewModel.onAuthenticationVerified(displayName)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DossierScreen(
                viewModel = viewModel,
                onConnectClick = ::startKeycloakLogin,
                onLogoutClick = {
                    AuthManager.logout()
                    viewModel.logout()
                }
            )
        }
    }

    private fun startKeycloakLogin() {
        try {
            viewModel.onAuthenticationStarted()
            val service = AuthManager.getAuthService(applicationContext)
            val request = AuthManager.buildLoginRequest()
            authorizationLauncher.launch(service.getAuthorizationRequestIntent(request))
        } catch (_: Exception) {
            viewModel.onAuthenticationError("Impossible d'ouvrir Keycloak. Vérifiez la connexion au serveur MOB.")
        }
    }
}
