package com.example.ui.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AuthCancelledException
import com.example.data.remote.FirebaseAuthService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER,
}

data class PendingRegistration(
    val username: String,
    val displayName: String,
)

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val username: String = "",
    val displayName: String = "",
    val termsAccepted: Boolean = false,
    val usernameError: String? = null,
    val displayNameError: String? = null,
    val termsError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class AuthViewModel(
    private val authService: FirebaseAuthService = FirebaseAuthService(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var autoSignInAttempted = false

    fun attemptAutoSignInIfNeeded(
        context: Context,
        credentialManager: CredentialManager,
        onAuthenticated: (PendingRegistration?) -> Unit,
    ) {
        if (autoSignInAttempted) return
        autoSignInAttempted = true
        viewModelScope.launch {
            val user = authService.attemptAutoSignIn(context, credentialManager)
            if (user != null) {
                onAuthenticated(null)
            }
        }
    }

    fun selectMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                errorMessage = null,
                usernameError = null,
                displayNameError = null,
                termsError = null,
            )
        }
    }

    fun onUsernameChanged(value: String) {
        val sanitized = value.lowercase().replace(" ", "_")
        _uiState.update {
            it.copy(
                username = sanitized.take(32),
                usernameError = null,
                errorMessage = null,
            )
        }
    }

    fun onDisplayNameChanged(value: String) {
        _uiState.update {
            it.copy(
                displayName = value.take(48),
                displayNameError = null,
                errorMessage = null,
            )
        }
    }

    fun onTermsChanged(accepted: Boolean) {
        _uiState.update {
            it.copy(
                termsAccepted = accepted,
                termsError = null,
                errorMessage = null,
            )
        }
    }

    fun submitLogin(
        context: Context,
        credentialManager: CredentialManager,
        onAuthenticated: (PendingRegistration?) -> Unit,
    ) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            authService.signInWithGoogle(context, credentialManager)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false) }
                    onAuthenticated(null)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (err is AuthCancelledException) {
                                null
                            } else {
                                err.localizedMessage ?: "Giriş sırasında bir hata oluştu."
                            },
                        )
                    }
                }
        }
    }

    fun submitRegistration(
        context: Context,
        credentialManager: CredentialManager,
        onAuthenticated: (PendingRegistration?) -> Unit,
    ) {
        if (_uiState.value.isLoading) return
        val current = _uiState.value
        val cleanUsername = current.username.trim().lowercase()
        val cleanDisplayName = current.displayName.trim()

        val usernameErr = when {
            cleanUsername.length < 3 -> "Kullanıcı adı en az 3 karakter olmalıdır."
            !cleanUsername.matches(Regex("^[a-z0-9_\\-]+$")) ->
                "Yalnızca küçük harf, rakam, '_' ve '-' kullanılabilir."
            else -> null
        }
        val displayErr = when {
            cleanDisplayName.length < 2 -> "Görünen ad en az 2 karakter olmalıdır."
            else -> null
        }
        val termsErr = if (!current.termsAccepted) {
            "Devam etmek için koşulları kabul etmelisiniz."
        } else {
            null
        }

        if (usernameErr != null || displayErr != null || termsErr != null) {
            _uiState.update {
                it.copy(
                    usernameError = usernameErr,
                    displayNameError = displayErr,
                    termsError = termsErr,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            authService.signInWithGoogle(context, credentialManager)
                .onSuccess {
                    authService.updateDisplayName(cleanDisplayName)
                    _uiState.update { it.copy(isLoading = false) }
                    onAuthenticated(
                        PendingRegistration(
                            username = cleanUsername,
                            displayName = cleanDisplayName,
                        )
                    )
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (err is AuthCancelledException) {
                                null
                            } else {
                                err.localizedMessage ?: "Kayıt doğrulaması tamamlanamadı."
                            },
                        )
                    }
                }
        }
    }
}
