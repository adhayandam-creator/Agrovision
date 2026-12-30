package com.agrovision.agro.ui.auth

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.io.File
import kotlin.math.max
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
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroSage
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroPasswordField
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.AgroShinyText
import com.agrovision.agro.ui.components.AgroSplitWordText
import com.agrovision.agro.ui.components.LanguageSwitcherChips
import com.agrovision.agro.ui.components.agroTr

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
        onAppealNoteChange = viewModel::onAppealNoteChange,
        onAppealRecorded = viewModel::onAppealRecorded,
        onSubmitAppeal = viewModel::submitUnlockAppeal,
        onDismissLock = viewModel::dismissLockedAccount,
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
    onAppealNoteChange: (String) -> Unit = {},
    onAppealRecorded: (String?, Int?) -> Unit = { _, _ -> },
    onSubmitAppeal: () -> Unit = {},
    onDismissLock: () -> Unit = {},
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
                        val lang = LocalAppLanguage.current.code
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = state.loginMethod == PhoneLoginMethod.PIN,
                                onClick = { onSelectLoginMethod(PhoneLoginMethod.PIN) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            ) {
                                Text(
                                    text = agroTr(lang, "Security PIN", "सुरक्षा पिन", "ਸੁਰੱਖਿਆ ਪਿੰਨ"),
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
                                    text = agroTr(lang, "WhatsApp OTP", "WhatsApp OTP", "WhatsApp OTP"),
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
                                    text = agroTr(lang, "Security PIN / Password", "सुरक्षा पिन / पासवर्ड", "ਸੁਰੱਖਿਆ ਪਿੰਨ / ਪਾਸਵਰਡ"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = agroTr(lang, "Forgot PIN? Use OTP", "पिन भूल गए? OTP चुनें", "ਪਿੰਨ ਭੁੱਲ ਗਏ? OTP ਵਰਤੋ"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { onSelectLoginMethod(PhoneLoginMethod.OTP) },
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            AgroPasswordField(
                                value = state.pin,
                                onValueChange = onPinChange,
                                label = agroTr(lang, "Security PIN / Password", "सुरक्षा पिन / पासवर्ड", "ਸੁਰੱਖਿਆ ਪਿੰਨ / ਪਾਸਵਰਡ"),
                                placeholder = agroTr(lang, "Enter your 4+ char Security PIN", "4+ अक्षर का सुरक्षा पिन दर्ज करें", "4+ ਅੱਖਰਾਂ ਦਾ ਪਿੰਨ ਦਰਜ ਕਰੋ"),
                                enabled = !state.isLoading,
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
                                            text = agroTr(lang, "WhatsApp Verification Code", "WhatsApp सत्यापन कोड", "WhatsApp ਤਸਦੀਕ ਕੋਡ"),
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
                                        AgroPasswordField(
                                            value = state.newPin,
                                            onValueChange = onNewPinChange,
                                            label = "Optional: Set / Update Security PIN (4+ chars)",
                                            isNewPassword = true,
                                            enabled = !state.isLoading,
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
                                    val lang = LocalAppLanguage.current.code
                                    OutlinedTextField(
                                        value = state.otp,
                                        onValueChange = onOtpChange,
                                        label = { Text(agroTr(lang, "WhatsApp Verification OTP (6 digits)", "WhatsApp सत्यापन OTP (6 अंक)", "WhatsApp ਤਸਦੀਕ OTP (6 ਅੰਕ)")) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = AgroMonoMetricStyle,
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val langPin = LocalAppLanguage.current.code
                        AgroPasswordField(
                            value = state.signupPin,
                            onValueChange = onSignupPinChange,
                            label = agroTr(langPin, "Create Security PIN (4+ chars)", "सुरक्षा पिन बनाएं (4+ अक्षर)", "ਸੁਰੱਖਿਆ ਪਿੰਨ ਬਣਾਓ (4+ ਅੱਖਰ)"),
                            isNewPassword = true,
                            enabled = !state.isLoading,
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
                            Text(stringResource(R.string.auth_demo_btn))
                        }
                    }
                }
            }
        }
    }

    state.lockedAccount?.let { lockInfo ->
        LockedAccountAppealDialog(
            state = state,
            lockInfo = lockInfo,
            onAppealNoteChange = onAppealNoteChange,
            onAppealRecorded = onAppealRecorded,
            onSubmitAppeal = onSubmitAppeal,
            onDismiss = onDismissLock,
        )
    }
}

@Composable
private fun LockedAccountAppealDialog(
    state: AuthUiState,
    lockInfo: com.agrovision.agro.core.network.AccountLockInfo,
    onAppealNoteChange: (String) -> Unit,
    onAppealRecorded: (String?, Int?) -> Unit,
    onSubmitAppeal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AgroThemeTokens.colors
    val localizedReason = lockInfo.reasonI18n[state.selectedLanguage]
        ?: lockInfo.reasonI18n["en"]
        ?: lockInfo.reason

    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recStartMs by remember { mutableLongStateOf(0L) }
    var localRecError by remember { mutableStateOf<String?>(null) }

    fun startRecording() {
        localRecError = null
        runCatching {
            val outFile = File(context.cacheDir, "appeal_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            recStartMs = System.currentTimeMillis()
            isRecording = true
            onAppealRecorded(outFile.absolutePath, null)
        }.onFailure { err ->
            localRecError = err.localizedMessage ?: "Unable to start audio recording."
            isRecording = false
        }
    }

    fun stopRecording() {
        val elapsedSec = max(1, ((System.currentTimeMillis() - recStartMs) / 1000L).toInt())
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        onAppealRecorded(state.appealAudioPath, elapsedSec)
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startRecording()
        else localRecError = "Microphone permission is required to record a voice note appeal."
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.release() }
        }
    }

    val lang = LocalAppLanguage.current.code
    AlertDialog(
        onDismissRequest = { if (!isRecording && !state.isSubmittingAppeal) onDismiss() },
        title = { Text(agroTr(lang, "Account Locked", "खाता लॉक है", "ਖਾਤਾ ਬੰਦ ਹੈ")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lockInfo.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.statusDangerBg,
                    border = BorderStroke(1.dp, colors.statusDangerBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(agroTr(lang, "Reason", "कारण", "ਕਾਰਨ"), style = MaterialTheme.typography.labelSmall, color = colors.statusDangerText)
                        Text(localizedReason, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                }

                if (!state.appealSubmittedMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.statusGoodBg,
                        border = BorderStroke(1.dp, colors.statusGoodBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.appealSubmittedMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusGoodText,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            if (isRecording) {
                                stopRecording()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startRecording()
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                isRecording -> agroTr(lang, "Stop Voice Recording", "रिकॉर्डिंग रोकें", "ਰਿਕਾਰਡਿੰਗ ਰੋਕੋ")
                                state.appealDurationSec != null -> agroTr(
                                    lang,
                                    "Voice Note Ready (${state.appealDurationSec}s) · Re-record",
                                    "वॉयस संदेश तैयार (${state.appealDurationSec}s) · पुनः रिकॉर्ड करें",
                                    "ਆਵਾਜ਼ ਸੰਦੇਸ਼ ਤਿਆਰ (${state.appealDurationSec}s) · ਦੁਬਾਰਾ ਰਿਕਾਰਡ ਕਰੋ",
                                )
                                else -> agroTr(lang, "Record Voice Note Appeal", "अपील के लिए आवाज़ रिकॉर्ड करें", "ਅਪੀਲ ਲਈ ਆਵਾਜ਼ ਰਿਕਾਰਡ ਕਰੋ")
                            }
                        )
                    }

                    OutlinedTextField(
                        value = state.appealNote,
                        onValueChange = onAppealNoteChange,
                        label = { Text(agroTr(lang, "Optional message to admin", "एडमिन के लिए संदेश (वैकल्पिक)", "ਐਡਮਿਨ ਲਈ ਸੁਨੇਹਾ (ਵਿਕਲਪਿਕ)")) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                (localRecError ?: state.errorMessage)?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = colors.statusDangerText)
                }
            }
        },
        confirmButton = {
            if (state.appealSubmittedMessage.isNullOrBlank()) {
                Button(
                    enabled = !isRecording && !state.isSubmittingAppeal && !state.appealAudioPath.isNullOrBlank(),
                    onClick = onSubmitAppeal,
                ) {
                    Text(
                        if (state.isSubmittingAppeal) agroTr(lang, "Sending...", "भेजा जा रहा है...", "ਭੇਜਿਆ ਜਾ ਰਿਹਾ ਹੈ...")
                        else agroTr(lang, "Send Appeal", "अपील भेजें", "ਅਪੀਲ ਭੇਜੋ"),
                    )
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(agroTr(lang, "Done", "पूर्ण", "ਮੁਕੰਮਲ"))
                }
            }
        },
        dismissButton = {
            if (state.appealSubmittedMessage.isNullOrBlank()) {
                TextButton(
                    enabled = !isRecording && !state.isSubmittingAppeal,
                    onClick = onDismiss,
                ) {
                    Text(agroTr(lang, "Back to Login", "लॉगिन पर वापस", "ਲਾਗਿਨ 'ਤੇ ਵਾਪਸ"))
                }
            }
        },
    )
}

@Preview(name = "Auth PIN Sign In")
@Composable
private fun AuthSignInPreview() {
    AgroTheme {
        AuthScreenContent(
            state = AuthUiState(phone = "9382657200", pin = "1234", healthStatus = "ONLINE • VISION AI"),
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
        )
    }
}
