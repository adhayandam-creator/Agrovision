package com.agrovision.agro.ui.auth

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroSage
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.AgroShinyText
import com.agrovision.agro.ui.components.AgroSplitWordText
import com.agrovision.agro.ui.components.LanguageSwitcherChips
import com.agrovision.agro.ui.components.ServerConnectionCard

@Composable
fun AuthScreen(
    onAuthenticated: (onboarded: Boolean) -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && viewModel.uiState.value.healthStatus == "OFFLINE") {
                viewModel.pingHealth()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.authenticatedUser) {
        state.authenticatedUser?.let { auth ->
            onAuthenticated(auth.onboarded)
        }
    }

    AuthScreenContent(
        state = state,
        onSelectMode = viewModel::selectSignUpMode,
        onSelectLoginMethod = viewModel::selectLoginMethod,
        onToggleShowPin = viewModel::toggleShowPin,
        onPhoneChange = viewModel::onPhoneChange,
        onPinChange = viewModel::onPinChange,
        onOtpChange = viewModel::onOtpChange,
        onNewPinChange = viewModel::onNewPinChange,
        onSignupPinChange = viewModel::onSignupPinChange,
        onNameChange = viewModel::onNameChange,
        onFarmNameChange = viewModel::onFarmNameChange,
        onStateChange = viewModel::onStateChange,
        onDistrictChange = viewModel::onDistrictChange,
        onLanguageSelected = viewModel::onLanguageSelected,
        onGoogleSignIn = { viewModel.signInWithGoogle(context) },
        onSendOtp = { purpose -> viewModel.sendOtp(purpose) },
        onSubmit = { viewModel.submit() },
        onDemoLogin = { viewModel.submit(demoShortcut = true) },
        onUpdateBaseUrl = viewModel::updateServerBaseUrl,
        onTestHealth = viewModel::pingHealth,
    )
}

@Composable
fun AuthScreenContent(
    state: AuthUiState,
    onSelectMode: (Boolean) -> Unit,
    onSelectLoginMethod: (PhoneLoginMethod) -> Unit,
    onToggleShowPin: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onNewPinChange: (String) -> Unit,
    onSignupPinChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onFarmNameChange: (String) -> Unit,
    onStateChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSendOtp: (String) -> Unit,
    onSubmit: () -> Unit,
    onDemoLogin: () -> Unit,
    onUpdateBaseUrl: (String) -> Unit,
    onTestHealth: () -> Unit,
) {
    val colors = AgroThemeTokens.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AgroReveal(index = 0) {
                AgroHeroCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.agrovision_logo),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Column {
                            AgroShinyText(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                baseColor = MaterialTheme.colorScheme.onPrimary,
                                highlightColor = AgroSage,
                            )
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AgroSplitWordText(
                        text = stringResource(R.string.auth_welcome_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        text = stringResource(R.string.auth_welcome_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                }
            }

            AgroReveal(index = 1) {
                LanguageSwitcherChips(
                    selectedCode = state.selectedLanguage,
                    onSelectLanguage = onLanguageSelected,
                )
            }

            AgroReveal(index = 2) {
                AgroCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !state.isSignUpMode,
                            onClick = { onSelectMode(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) {
                            Text(stringResource(R.string.auth_tab_signin))
                        }
                        SegmentedButton(
                            selected = state.isSignUpMode,
                            onClick = { onSelectMode(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) {
                            Text(stringResource(R.string.auth_tab_register))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onGoogleSignIn,
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.auth_google_btn))
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.borderDefault)
                        Text(
                            text = stringResource(R.string.auth_or_phone),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.borderDefault)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    if (!state.isSignUpMode) {
                        OutlinedTextField(
                            value = state.phone,
                            onValueChange = onPhoneChange,
                            label = { Text(stringResource(R.string.auth_phone_label)) },
                            placeholder = { Text(stringResource(R.string.auth_phone_hint)) },
                            prefix = { Text("+91 ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = state.loginMethod == PhoneLoginMethod.PIN,
                                onClick = { onSelectLoginMethod(PhoneLoginMethod.PIN) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            ) {
                                Text(
                                    text = "Security PIN",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SegmentedButton(
                                selected = state.loginMethod == PhoneLoginMethod.OTP,
                                onClick = { onSelectLoginMethod(PhoneLoginMethod.OTP) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            ) {
                                Text(
                                    text = "WhatsApp OTP",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        if (state.loginMethod == PhoneLoginMethod.PIN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Security PIN / Password",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = "Forgot PIN? Use OTP",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { onSelectLoginMethod(PhoneLoginMethod.OTP) },
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = state.pin,
                                onValueChange = onPinChange,
                                placeholder = { Text("Enter your 4+ char Security PIN") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    IconButton(onClick = onToggleShowPin) {
                                        Icon(
                                            imageVector = if (state.showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (state.showPin) "Hide PIN" else "Show PIN",
                                        )
                                    }
                                },
                                visualTransformation = if (state.showPin) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colors.cardWarm,
                                border = BorderStroke(1.dp, colors.borderDefault),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "WhatsApp Verification Code",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textSecondary,
                                        )
                                        Button(
                                            onClick = { onSendOtp("login") },
                                            enabled = !state.isSendingOtp && state.otpCooldownSeconds == 0 && state.phone.length >= 10,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        ) {
                                            Text(
                                                text = when {
                                                    state.isSendingOtp -> "Sending…"
                                                    state.otpCooldownSeconds > 0 -> "${state.otpCooldownSeconds}s"
                                                    state.challengeId != null -> "Resend OTP"
                                                    else -> "Send WhatsApp OTP"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }

                                    state.otpNotice?.let { note ->
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.oliveDeep,
                                        )
                                    }

                                    if (state.challengeId != null) {
                                        OutlinedTextField(
                                            value = state.otp,
                                            onValueChange = onOtpChange,
                                            label = { Text("6-digit WhatsApp OTP") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            textStyle = AgroMonoMetricStyle,
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = state.newPin,
                                            onValueChange = onNewPinChange,
                                            label = { Text("Optional: Set / Update Security PIN (4+ chars)") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Register Farm mode: Full Name + Phone + WhatsApp OTP + Security PIN + Farm metadata
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            label = { Text(stringResource(R.string.auth_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = state.phone,
                                onValueChange = onPhoneChange,
                                label = { Text(stringResource(R.string.auth_phone_label)) },
                                prefix = { Text("+91 ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { onSendOtp("signup") },
                                enabled = !state.isSendingOtp && state.otpCooldownSeconds == 0 && state.phone.length >= 10,
                                modifier = Modifier.height(52.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            ) {
                                Text(
                                    text = when {
                                        state.isSendingOtp -> "…"
                                        state.otpCooldownSeconds > 0 -> "${state.otpCooldownSeconds}s"
                                        state.challengeId != null -> "Resend"
                                        else -> "Send OTP"
                                    },
                                    color = MaterialTheme.colorScheme.onSecondary,
                                )
                            }
                        }

                        if (state.challengeId != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colors.statusGoodBg,
                                border = BorderStroke(1.dp, colors.statusGoodBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    state.otpNotice?.let { note ->
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.statusGoodText,
                                        )
                                    }
                                    OutlinedTextField(
                                        value = state.otp,
                                        onValueChange = onOtpChange,
                                        label = { Text("WhatsApp Verification OTP (6 digits)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = AgroMonoMetricStyle,
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.signupPin,
                            onValueChange = onSignupPinChange,
                            label = { Text("Create Security PIN (4+ chars)") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                IconButton(onClick = onToggleShowPin) {
                                    Icon(
                                        imageVector = if (state.showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (state.showPin) "Hide PIN" else "Show PIN",
                                    )
                                }
                            },
                            visualTransformation = if (state.showPin) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.farmName,
                            onValueChange = onFarmNameChange,
                            label = { Text(stringResource(R.string.auth_farm_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = state.state,
                                onValueChange = onStateChange,
                                label = { Text(stringResource(R.string.auth_state_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.district,
                                onValueChange = onDistrictChange,
                                label = { Text(stringResource(R.string.auth_district_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AgroErrorBanner(message = state.errorMessage)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onSubmit,
                        enabled = !state.isLoading && !state.isSendingOtp,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        if (state.isLoading || state.isSendingOtp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            val primaryLabel = when {
                                state.isSignUpMode && state.challengeId == null -> "Send WhatsApp OTP"
                                state.isSignUpMode -> "Verify & Register Farm"
                                state.loginMethod == PhoneLoginMethod.OTP && state.challengeId == null ->
                                    "Send WhatsApp Verification OTP"
                                state.loginMethod == PhoneLoginMethod.OTP -> "Verify OTP & Sign In"
                                else -> "Verify PIN & Sign In"
                            }
                            Text(primaryLabel)
                        }
                    }

                    if (!state.isSignUpMode) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDemoLogin,
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Eco,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("1-Click Demo Credentials (Ramesh Patel)")
                        }
                    }
                }
            }

            AgroReveal(index = 3) {
                ServerConnectionCard(
                    currentBaseUrl = state.currentBaseUrl.ifBlank { "http://127.0.0.1:8000/" },
                    onUpdateBaseUrl = onUpdateBaseUrl,
                    onTestHealth = onTestHealth,
                    healthStatusText = state.healthStatus,
                )
            }
        }
    }
}

@Preview(name = "Auth PIN Sign In")
@Composable
private fun AuthSignInPreview() {
    AgroTheme {
        AuthScreenContent(
            state = AuthUiState(phone = "9876543210", pin = "1234", healthStatus = "ONLINE • VISION AI"),
            onSelectMode = {},
            onSelectLoginMethod = {},
            onToggleShowPin = {},
            onPhoneChange = {},
            onPinChange = {},
            onOtpChange = {},
            onNewPinChange = {},
            onSignupPinChange = {},
            onNameChange = {},
            onFarmNameChange = {},
            onStateChange = {},
            onDistrictChange = {},
            onLanguageSelected = {},
            onGoogleSignIn = {},
            onSendOtp = {},
            onSubmit = {},
            onDemoLogin = {},
            onUpdateBaseUrl = {},
            onTestHealth = {},
        )
    }
}

@Preview(name = "Auth WhatsApp OTP")
@Composable
private fun AuthOtpPreview() {
    AgroTheme {
        AuthScreenContent(
            state = AuthUiState(
                phone = "9382657200",
                loginMethod = PhoneLoginMethod.OTP,
                challengeId = "ch-demo-12345",
                otpNotice = "6-digit verification OTP sent via WhatsApp to +91 ******7200.",
                healthStatus = "ONLINE • VISION AI",
            ),
            onSelectMode = {},
            onSelectLoginMethod = {},
            onToggleShowPin = {},
            onPhoneChange = {},
            onPinChange = {},
            onOtpChange = {},
            onNewPinChange = {},
            onSignupPinChange = {},
            onNameChange = {},
            onFarmNameChange = {},
            onStateChange = {},
            onDistrictChange = {},
            onLanguageSelected = {},
            onGoogleSignIn = {},
            onSendOtp = {},
            onSubmit = {},
            onDemoLogin = {},
            onUpdateBaseUrl = {},
            onTestHealth = {},
        )
    }
}
