package com.example.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.i18n.LanguageTogglePill
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
) {
    if (onBackClick != null) {
        BackHandler(onBack = onBackClick)
    }

    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val forgotState by viewModel.forgotPasswordState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val errorMessage = formState.resolveErrorMessage(strings)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_login")
            .background(colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.14f),
                            colorScheme.primary.copy(alpha = 0.0f),
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = size.minDimension * 0.85f,
                    ),
                    radius = size.minDimension * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
            // Top bar with Back arrow (returns to guest browsing), theme toggle, and Gujarati / English switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (onBackClick != null) Arrangement.SpaceBetween else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBackClick != null) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("login_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                            tint = colorScheme.onBackground,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("login_theme_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (isDarkTheme) {
                                strings.loginToggleThemeToLightCd
                            } else {
                                strings.loginToggleThemeToDarkCd
                            },
                            tint = colorScheme.onBackground,
                        )
                    }
                    LanguageTogglePill(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // App Brand Emblem
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colorScheme.primaryContainer)
                    .border(
                        width = 1.dp,
                        color = colorScheme.outlineVariant,
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ajmeri_community_icon),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.headlineLarge,
                color = colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.loginSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Login Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (formState.mode == LoginMode.ADMIN) {
                        Text(
                            text = strings.loginModeAdmin,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                            modifier = Modifier.testTag("login_admin_card_title"),
                        )
                    }

                    // Identifier or Email Input
                    if (formState.mode == LoginMode.MEMBER) {
                        OutlinedTextField(
                            value = formState.identifier,
                            onValueChange = viewModel::onIdentifierChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_identifier_input"),
                            label = { Text(strings.memberIdentifierLabel) },
                            placeholder = { Text(strings.memberIdentifierPlaceholder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Badge,
                                    contentDescription = null,
                                )
                            },
                            singleLine = true,
                            enabled = !formState.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next,
                            ),
                        )
                    } else {
                        OutlinedTextField(
                            value = formState.email,
                            onValueChange = viewModel::onEmailChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input"),
                            label = { Text(strings.adminEmailLabel) },
                            placeholder = { Text(strings.adminEmailPlaceholder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                )
                            },
                            singleLine = true,
                            enabled = !formState.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                        )
                    }

                    // Password Input
                    OutlinedTextField(
                        value = formState.password,
                        onValueChange = viewModel::onPasswordChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                        label = { Text(strings.passwordLabel) },
                        placeholder = { Text(strings.passwordPlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = viewModel::onTogglePasswordVisibility,
                                modifier = Modifier.testTag("login_password_visibility_button"),
                            ) {
                                Icon(
                                    imageVector = if (formState.passwordVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (formState.passwordVisible) {
                                        strings.hidePasswordCd
                                    } else {
                                        strings.showPasswordCd
                                    },
                                )
                            }
                        },
                        singleLine = true,
                        enabled = !formState.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        visualTransformation = if (formState.passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.submitLogin() },
                        ),
                    )

                    if (formState.mode == LoginMode.ADMIN) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = viewModel::openForgotPasswordDialog,
                                enabled = !formState.isSubmitting,
                                modifier = Modifier.testTag("login_forgot_password_button"),
                            ) {
                                Text(strings.forgotPasswordButton)
                            }
                        }
                    } else {
                        Text(
                            text = strings.memberForgotPasswordHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_member_forgot_password_hint"),
                        )
                    }

                    if (errorMessage != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_banner"),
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
                        onClick = viewModel::submitLogin,
                        enabled = !formState.isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                        ),
                    ) {
                        if (formState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.signingInLabel,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Text(
                                text = strings.signInButton,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    if (formState.mode == LoginMode.ADMIN) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    enabled = !formState.isSubmitting,
                                    role = Role.Button,
                                ) { viewModel.onModeSelected(LoginMode.MEMBER) }
                                .testTag("login_back_to_member_link"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.loginBackToMemberLink,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Helpful non-blocking banner while placeholder Supabase credentials are active
            if (!formState.isSupabaseConfigured) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_config_notice"),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.configPlaceholderTitle,
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = strings.configPlaceholderMessage,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

                }

                if (formState.mode == LoginMode.MEMBER) {
                    Box(
                        modifier = Modifier
                            .padding(top = 16.dp)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                enabled = !formState.isSubmitting,
                                role = Role.Button,
                            ) { viewModel.onModeSelected(LoginMode.ADMIN) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("login_switch_to_admin_link"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.loginAdminSwitchLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (forgotState.isDialogVisible) {
        val dialogError = when (forgotState.validationError) {
            LoginErrorType.EMPTY_EMAIL -> strings.errorEmptyEmail
            LoginErrorType.INVALID_EMAIL -> strings.errorInvalidEmail
            LoginErrorType.CONFIG_MISSING -> strings.errorConfigMissing
            else -> null
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissForgotPasswordDialog,
            modifier = Modifier.testTag("forgot_password_dialog"),
            title = { Text(strings.forgotPasswordDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.forgotPasswordDialogSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = forgotState.email,
                        onValueChange = viewModel::onForgotPasswordEmailChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_email_input"),
                        label = { Text(strings.adminEmailLabel) },
                        placeholder = { Text(strings.adminEmailPlaceholder) },
                        singleLine = true,
                        enabled = !forgotState.isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.submitForgotPassword() },
                        ),
                    )
                    if (dialogError != null) {
                        Text(
                            text = dialogError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                            modifier = Modifier.testTag("forgot_password_error"),
                        )
                    }
                    if (forgotState.showNeutralSuccess) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_password_success_banner"),
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        ) {
                            Text(
                                text = strings.forgotPasswordNeutralSuccess,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::submitForgotPassword,
                    enabled = !forgotState.isSubmitting,
                    modifier = Modifier.testTag("forgot_password_submit_button"),
                ) {
                    if (forgotState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.forgotPasswordSendingLabel)
                    } else {
                        Text(strings.forgotPasswordSendButton)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissForgotPasswordDialog,
                    modifier = Modifier.testTag("forgot_password_cancel_button"),
                ) {
                    Text(strings.commonCancel)
                }
            },
        )
    }
}
