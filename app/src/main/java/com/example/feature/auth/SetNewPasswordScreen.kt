package com.example.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetNewPasswordScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.recoveryState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    BackHandler(onBack = { viewModel.closeRecoveryFlow() })

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_set_new_password"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.setNewPasswordTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.closeRecoveryFlow() },
                        modifier = Modifier.testTag("set_new_password_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when {
                    state.isEstablishingSession -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = colorScheme.primary)
                                Text(
                                    text = strings.checkingSessionLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    state.isLinkInvalid -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("set_new_password_invalid_link"),
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.errorContainer,
                            contentColor = colorScheme.onErrorContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                )
                                Text(
                                    text = strings.recoveryLinkInvalidError,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.closeRecoveryFlow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("set_new_password_close_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(strings.accountDialogOk)
                        }
                    }

                    state.isSuccess -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("set_new_password_success_banner"),
                            shape = RoundedCornerShape(20.dp),
                            color = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                )
                                Text(
                                    text = strings.setNewPasswordSuccess,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.closeRecoveryFlow(signOutIfIncomplete = false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("set_new_password_done_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(strings.accountDialogOk)
                        }
                    }

                    else -> {
                        Text(
                            text = strings.setNewPasswordSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                val visualTransformation = if (state.passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                }

                                OutlinedTextField(
                                    value = state.newPassword,
                                    onValueChange = viewModel::onRecoveryNewPasswordChanged,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recovery_new_password_input"),
                                    label = { Text(strings.newPasswordLabel) },
                                    supportingText = { Text(strings.passwordPolicyHint) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = viewModel::onToggleRecoveryPasswordVisibility,
                                            modifier = Modifier.testTag("recovery_password_visibility_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (state.passwordVisible) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = if (state.passwordVisible) {
                                                    strings.hidePasswordCd
                                                } else {
                                                    strings.showPasswordCd
                                                },
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    enabled = !state.isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    visualTransformation = visualTransformation,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next,
                                    ),
                                )

                                OutlinedTextField(
                                    value = state.confirmPassword,
                                    onValueChange = viewModel::onRecoveryConfirmPasswordChanged,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recovery_confirm_password_input"),
                                    label = { Text(strings.confirmNewPasswordLabel) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                        )
                                    },
                                    singleLine = true,
                                    enabled = !state.isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    visualTransformation = visualTransformation,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { viewModel.submitRecoveredPassword() },
                                    ),
                                )

                                val errorMessage = when {
                                    state.validationError != null -> state.validationError!!.resolveMessage(strings)
                                    state.submitFailed -> strings.setNewPasswordErrorGeneric
                                    else -> null
                                }
                                if (errorMessage != null) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("recovery_error_banner"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = colorScheme.errorContainer,
                                        contentColor = colorScheme.onErrorContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ErrorOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = errorMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = viewModel::submitRecoveredPassword,
                                    enabled = !state.isSubmitting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("recovery_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    if (state.isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = colorScheme.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(strings.setNewPasswordSaving)
                                    } else {
                                        Text(strings.setNewPasswordSubmit)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
