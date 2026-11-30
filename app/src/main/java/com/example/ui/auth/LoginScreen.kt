package com.example.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.theme.ElectricCyanLight

@Composable
fun LoginScreen(
    onAuthSuccess: (PendingRegistration?) -> Unit,
    authViewModel: AuthViewModel = viewModel(),
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val credentialManager = remember { CredentialManager.create(context) }
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        authViewModel.attemptAutoSignInIfNeeded(
            context = context,
            credentialManager = credentialManager,
            onAuthenticated = onAuthSuccess,
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LoginHeaderBanner()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SegmentedButton(
                                selected = uiState.mode == AuthMode.LOGIN,
                                onClick = { authViewModel.selectMode(AuthMode.LOGIN) },
                                enabled = !uiState.isLoading,
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("auth_tab_login"),
                            ) {
                                Text(stringResource(R.string.auth_tab_login))
                            }
                            SegmentedButton(
                                selected = uiState.mode == AuthMode.REGISTER,
                                onClick = { authViewModel.selectMode(AuthMode.REGISTER) },
                                enabled = !uiState.isLoading,
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("auth_tab_register"),
                            ) {
                                Text(stringResource(R.string.auth_tab_register))
                            }
                        }

                        if (!uiState.errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = uiState.errorMessage!!,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = uiState.mode,
                            label = "auth_mode_transition",
                        ) { mode ->
                            when (mode) {
                                AuthMode.LOGIN -> {
                                    LoginPane(
                                        isLoading = uiState.isLoading,
                                        onSignInClick = {
                                            authViewModel.submitLogin(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthenticated = onAuthSuccess,
                                            )
                                        },
                                    )
                                }
                                AuthMode.REGISTER -> {
                                    RegistrationFormPane(
                                        uiState = uiState,
                                        onUsernameChange = authViewModel::onUsernameChanged,
                                        onDisplayNameChange = authViewModel::onDisplayNameChanged,
                                        onTermsChange = authViewModel::onTermsChanged,
                                        onSubmit = {
                                            authViewModel.submitRegistration(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthenticated = onAuthSuccess,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginHeaderBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_hero),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33090D16), Color(0xF0111827))
                    )
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
        ) {
            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD1D5DB),
            )
        }
    }
}

@Composable
private fun LoginPane(
    isLoading: Boolean,
    onSignInClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.auth_login_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Button(
            onClick = onSignInClick,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyanLight,
                contentColor = Color(0xFF090D16),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("google_sign_in_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF090D16),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Login,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.auth_sign_in_google),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun RegistrationFormPane(
    uiState: AuthUiState,
    onUsernameChange: (String) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.auth_register_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = uiState.username,
            onValueChange = onUsernameChange,
            enabled = !uiState.isLoading,
            singleLine = true,
            label = { Text(stringResource(R.string.auth_username_label)) },
            placeholder = { Text("ornek_oyuncu") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.AlternateEmail,
                    contentDescription = null,
                )
            },
            isError = uiState.usernameError != null,
            supportingText = uiState.usernameError?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next,
                capitalization = KeyboardCapitalization.None,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_username_input"),
        )

        OutlinedTextField(
            value = uiState.displayName,
            onValueChange = onDisplayNameChange,
            enabled = !uiState.isLoading,
            singleLine = true,
            label = { Text(stringResource(R.string.auth_display_name_label)) },
            placeholder = { Text("Oyuncu Adı") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                )
            },
            isError = uiState.displayNameError != null,
            supportingText = uiState.displayNameError?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done,
                capitalization = KeyboardCapitalization.Words,
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_display_name_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = !uiState.isLoading) {
                        onTermsChange(!uiState.termsAccepted)
                    }
                    .padding(end = 8.dp),
            ) {
                Checkbox(
                    checked = uiState.termsAccepted,
                    onCheckedChange = if (!uiState.isLoading) onTermsChange else null,
                    modifier = Modifier.testTag("register_terms_checkbox"),
                )
                Text(
                    text = stringResource(R.string.auth_terms_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (uiState.termsError != null) {
                Text(
                    text = uiState.termsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }

        Button(
            onClick = onSubmit,
            enabled = !uiState.isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyanLight,
                contentColor = Color(0xFF090D16),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("register_submit_button"),
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF090D16),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.HowToReg,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.auth_register_submit),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
