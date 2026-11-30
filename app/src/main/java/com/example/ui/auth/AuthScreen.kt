package com.example.ui.auth

import androidx.compose.runtime.Composable
import androidx.credentials.CredentialManager
import com.example.data.remote.FirebaseAuthService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun signOutWithCleanup(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        FirebaseAuthService().signOut(credentialManager)
        onSignOutComplete()
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    LoginScreen(
        onAuthSuccess = { onAuthSuccess() },
    )
}
