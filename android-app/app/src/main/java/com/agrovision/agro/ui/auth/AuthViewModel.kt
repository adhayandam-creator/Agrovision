package com.agrovision.agro.ui.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.BuildConfig
import com.agrovision.agro.core.auth.GoogleFirebaseAuthHelper
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.AccountLockInfo
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.BaseUrlProvider
import java.io.File
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.AuthResponse
import com.agrovision.agro.data.repository.AuthFarmRepository
import com.agrovision.agro.data.repository.DiagnosisRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PhoneLoginMethod { PIN, OTP }

data class AuthUiState(
    val isSignUpMode: Boolean = false,
    val loginMethod: PhoneLoginMethod = PhoneLoginMethod.PIN,
    val phone: String = "",
    val pin: String = "",
    val showPin: Boolean = false,
    val otp: String = "",
    val challengeId: String? = null,
    val newPin: String = "",
    val signupPin: String = "",
    val name: String = "",
    val farmName: String = "My Main Farm",
    val state: String = "West Bengal",
    val district: String = "Bardhaman",
    val selectedLanguage: String = "en",
    val currentBaseUrl: String = BaseUrlProvider.defaultBaseUrlForDevice(),
    val healthStatus: String? = null,
    val isLoading: Boolean = false,
    val isSendingOtp: Boolean = false,
    val otpCooldownSeconds: Int = 0,
    val otpNotice: String? = null,
    val errorMessage: String? = null,
    val lockedAccount: AccountLockInfo? = null,
    val appealNote: String = "",
    val appealAudioPath: String? = null,
    val appealDurationSec: Int? = null,
    val isSubmittingAppeal: Boolean = false,
    val appealSubmittedMessage: String? = null,
    val authenticatedUser: AuthResponse? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authFarmRepository: AuthFarmRepository,
    private val diagnosisRepository: DiagnosisRepository,
    private val sessionManager: SessionManager,
    private val baseUrlProvider: BaseUrlProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    init {
        viewModelScope.launch {
            sessionManager.sessionFlow.collect { session ->
                _uiState.update {
                    it.copy(
                        selectedLanguage = session.preferredLanguage,
                        currentBaseUrl = BuildConfig.BASE_URL,
                    )
                }
            }
        }
        pingHealth()
    }

    fun selectSignUpMode(signUp: Boolean) =
        _uiState.update {
            it.copy(
                isSignUpMode = signUp,
                challengeId = null,
                otp = "",
                otpNotice = null,
                errorMessage = null,
            )
        }

    fun selectLoginMethod(method: PhoneLoginMethod) =
        _uiState.update { it.copy(loginMethod = method, errorMessage = null) }

    fun toggleShowPin() = _uiState.update { it.copy(showPin = !it.showPin) }

    fun onPhoneChange(v: String) {
        val digits = v.filter { it.isDigit() }.take(10)
        _uiState.update {
            it.copy(
                phone = digits,
                challengeId = if (digits != it.phone) null else it.challengeId,
                otpNotice = if (digits != it.phone) null else it.otpNotice,
                errorMessage = null,
            )
        }
    }

    fun onPinChange(v: String) = _uiState.update { it.copy(pin = v.take(32), errorMessage = null) }
    fun onOtpChange(v: String) =
        _uiState.update { it.copy(otp = v.filter { c -> c.isDigit() }.take(6), errorMessage = null) }
    fun onNewPinChange(v: String) = _uiState.update { it.copy(newPin = v.take(32), errorMessage = null) }
    fun onSignupPinChange(v: String) = _uiState.update { it.copy(signupPin = v.take(32), errorMessage = null) }
    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, errorMessage = null) }
    fun onFarmNameChange(v: String) = _uiState.update { it.copy(farmName = v) }
    fun onStateChange(v: String) = _uiState.update { it.copy(state = v) }
    fun onDistrictChange(v: String) = _uiState.update { it.copy(district = v) }

    fun onAppealNoteChange(v: String) = _uiState.update { it.copy(appealNote = v.take(500), errorMessage = null) }

    fun onAppealRecorded(path: String?, durationSec: Int?) {
        _uiState.update {
            it.copy(
                appealAudioPath = path,
                appealDurationSec = durationSec,
                errorMessage = null,
            )
        }
    }

    fun dismissLockedAccount() {
        _uiState.update {
            it.copy(
                lockedAccount = null,
                appealNote = "",
                appealAudioPath = null,
                appealDurationSec = null,
                appealSubmittedMessage = null,
                errorMessage = null,
            )
        }
    }

    fun submitUnlockAppeal() {
        val st = _uiState.value
        val lock = st.lockedAccount ?: return
        val audioPath = st.appealAudioPath ?: run {
            _uiState.update { it.copy(errorMessage = "Please record a short voice note appeal before submitting.") }
            return
        }
        val audioFile = File(audioPath)
        if (!audioFile.exists() || audioFile.length() == 0L) {
            _uiState.update { it.copy(errorMessage = "Recorded audio file is empty. Please record again.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingAppeal = true, errorMessage = null) }
            when (
                val res = authFarmRepository.submitUnlockRequest(
                    farmerId = lock.farmerId,
                    phone = lock.phone ?: st.phone,
                    language = st.selectedLanguage,
                    note = st.appealNote,
                    durationSec = st.appealDurationSec,
                    audioFile = audioFile,
                )
            ) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isSubmittingAppeal = false,
                        appealSubmittedMessage = res.data.message.ifBlank {
                            "Your voice note unblock request has been sent to the administrator."
                        },
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmittingAppeal = false, errorMessage = formatNetworkError(res))
                }
            }
        }
    }

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch {
            sessionManager.updatePreferredLanguage(language.code)
            LocaleManager.applyLanguage(language)
        }
    }

    fun pingHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(healthStatus = "CHECKING…") }
            baseUrlProvider.setBaseUrl(BuildConfig.BASE_URL)
            when (val res = diagnosisRepository.healthCheck()) {
                is ApiResult.Success -> {
                    val label = if (res.data.visionAiReady) "ONLINE • VISION AI" else "ONLINE"
                    _uiState.update { it.copy(healthStatus = label, currentBaseUrl = BuildConfig.BASE_URL) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(healthStatus = "OFFLINE") }
                }
            }
        }
    }

    fun sendOtp(purposeOverride: String? = null) {
        val current = _uiState.value
        val digits = current.phone.filter { it.isDigit() }
        if (digits.length < 10) {
            _uiState.update { it.copy(errorMessage = "Enter a valid 10-digit mobile number first.") }
            return
        }
        if (current.isSendingOtp || current.otpCooldownSeconds > 0) return

        val purpose = purposeOverride ?: if (current.isSignUpMode) "signup" else "login"
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingOtp = true, errorMessage = null, otpNotice = null) }
            when (val res = authFarmRepository.sendPhoneOtp(digits, purpose)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSendingOtp = false,
                            challengeId = res.data.challengeId,
                            otp = "",
                            otpNotice = res.data.message.ifBlank {
                                "6-digit verification OTP sent via WhatsApp to ${res.data.maskedPhone}."
                            },
                            errorMessage = null,
                        )
                    }
                    startOtpCooldown()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isSendingOtp = false,
                        errorMessage = formatNetworkError(res),
                    )
                }
            }
        }
    }

    private fun startOtpCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
                _uiState.update { it.copy(otpCooldownSeconds = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(otpCooldownSeconds = 0) }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val firebaseIdToken = GoogleFirebaseAuthHelper.signInAndFetchFirebaseIdToken(activityContext)
                when (val result = authFarmRepository.signInWithGoogle(firebaseIdToken)) {
                    is ApiResult.Success -> _uiState.update {
                        it.copy(isLoading = false, authenticatedUser = result.data)
                    }
                    is ApiResult.Error -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            lockedAccount = result.lockInfo,
                            errorMessage = if (result.lockInfo != null) null else formatNetworkError(result),
                        )
                    }
                }
            } catch (_: GetCredentialCancellationException) {
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Google Sign-In failed.",
                    )
                }
            }
        }
    }

    fun submit(demoShortcut: Boolean = false) {
        val current = _uiState.value
        val targetPhone = if (demoShortcut) DEMO_PHONE else current.phone.filter { it.isDigit() }
        if (targetPhone.length < 10) {
            _uiState.update { it.copy(errorMessage = "Enter a valid 10-digit mobile number.") }
            return
        }

        if (!demoShortcut && current.isSignUpMode) {
            if (current.name.trim().isEmpty()) {
                _uiState.update { it.copy(errorMessage = "Enter your full name to register.") }
                return
            }
            if (current.signupPin.trim().length < 4) {
                _uiState.update { it.copy(errorMessage = "Create a Security PIN of at least 4 characters.") }
                return
            }
            if (current.challengeId.isNullOrBlank()) {
                sendOtp("signup")
                return
            }
            if (current.otp.trim().length < 4) {
                _uiState.update { it.copy(errorMessage = "Enter the 6-digit WhatsApp OTP sent to your phone.") }
                return
            }
        } else if (!demoShortcut) {
            if (current.loginMethod == PhoneLoginMethod.OTP) {
                if (current.challengeId.isNullOrBlank()) {
                    sendOtp("login")
                    return
                }
                if (current.otp.trim().length < 4) {
                    _uiState.update { it.copy(errorMessage = "Enter the 6-digit WhatsApp OTP sent to your phone.") }
                    return
                }
                if (current.newPin.isNotBlank() && current.newPin.trim().length < 4) {
                    _uiState.update { it.copy(errorMessage = "New Security PIN must be at least 4 characters.") }
                    return
                }
            } else {
                if (current.pin.trim().length < 4) {
                    _uiState.update {
                        it.copy(
                            errorMessage = "Enter your Security PIN (min 4 chars) or switch to Verify via WhatsApp OTP."
                        )
                    }
                    return
                }
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = when {
                demoShortcut -> authFarmRepository.login(phone = DEMO_PHONE, demoLogin = true)
                current.isSignUpMode -> authFarmRepository.signUp(
                    phone = targetPhone,
                    name = current.name,
                    pin = current.signupPin.trim(),
                    otp = current.otp.trim(),
                    challengeId = current.challengeId!!,
                    state = current.state,
                    district = current.district,
                    farmName = current.farmName,
                    preferredLanguage = current.selectedLanguage,
                )
                current.loginMethod == PhoneLoginMethod.OTP -> authFarmRepository.login(
                    phone = targetPhone,
                    otp = current.otp.trim(),
                    challengeId = current.challengeId!!,
                    newPin = current.newPin.trim().takeIf { it.isNotEmpty() },
                )
                else -> authFarmRepository.login(
                    phone = targetPhone,
                    pin = current.pin.trim(),
                )
            }

            when (result) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, authenticatedUser = result.data)
                }
                is ApiResult.Error -> {
                    if (result.lockInfo != null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                lockedAccount = result.lockInfo,
                                errorMessage = null,
                            )
                        }
                        return@launch
                    }
                    val autoSwitchToOtp = !demoShortcut &&
                        !current.isSignUpMode &&
                        current.loginMethod == PhoneLoginMethod.PIN &&
                        (result.message.contains("Security PIN", ignoreCase = true) ||
                            result.message.contains("WhatsApp OTP", ignoreCase = true))

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loginMethod = if (autoSwitchToOtp) PhoneLoginMethod.OTP else it.loginMethod,
                            errorMessage = formatNetworkError(result),
                        )
                    }
                }
            }
        }
    }

    private fun formatNetworkError(error: ApiResult.Error): String {
        if (error.code != null) return error.message
        return "${error.message}\n\nCould not reach ${BuildConfig.BASE_URL}. Please check your internet connection and verify the server is running."
    }

    companion object {
        const val DEMO_PHONE = "9382657200"
    }
}
