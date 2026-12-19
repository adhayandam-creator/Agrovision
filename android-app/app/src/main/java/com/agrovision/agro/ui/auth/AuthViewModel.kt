package com.agrovision.agro.ui.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.BuildConfig
import com.agrovision.agro.core.auth.GoogleFirebaseAuthHelper
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.BaseUrlProvider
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
                baseUrlProvider.setBaseUrl(session.serverBaseUrl)
                _uiState.update {
                    it.copy(
                        selectedLanguage = session.preferredLanguage,
                        currentBaseUrl = session.serverBaseUrl,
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

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch {
            sessionManager.updatePreferredLanguage(language.code)
            LocaleManager.applyLanguage(language)
        }
    }

    fun updateServerBaseUrl(url: String) {
        viewModelScope.launch {
            val normalized = BaseUrlProvider.normalizeUrl(url) ?: BaseUrlProvider.defaultBaseUrlForDevice()
            sessionManager.updateServerBaseUrl(normalized)
            baseUrlProvider.setBaseUrl(normalized)
            pingHealth()
        }
    }

    fun pingHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(healthStatus = "CHECKING…") }
            val sessionUrl = sessionManager.getCurrentSession().serverBaseUrl
            baseUrlProvider.setBaseUrl(sessionUrl)
            when (val res = diagnosisRepository.healthCheck()) {
                is ApiResult.Success -> {
                    val label = if (res.data.visionAiReady) "ONLINE • VISION AI" else "ONLINE"
                    _uiState.update { it.copy(healthStatus = label, currentBaseUrl = baseUrlProvider.getBaseUrl()) }
                }
                is ApiResult.Error -> {
                    val discovered = baseUrlProvider.autoResolveHealthyUrl(sessionUrl)
                    if (discovered != null) {
                        sessionManager.updateServerBaseUrl(discovered)
                        when (val retry = diagnosisRepository.healthCheck()) {
                            is ApiResult.Success -> {
                                val label = if (retry.data.visionAiReady) "ONLINE • VISION AI" else "ONLINE"
                                _uiState.update {
                                    it.copy(
                                        currentBaseUrl = discovered,
                                        healthStatus = label,
                                        errorMessage = null,
                                    )
                                }
                            }
                            is ApiResult.Error -> _uiState.update { it.copy(healthStatus = "OFFLINE") }
                        }
                    } else {
                        _uiState.update { it.copy(healthStatus = "OFFLINE") }
                    }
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
                        it.copy(isLoading = false, errorMessage = formatNetworkError(result))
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
        val targetPhone = if (demoShortcut) "9876543210" else current.phone.filter { it.isDigit() }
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
                demoShortcut -> authFarmRepository.login(phone = "9876543210", demoLogin = true)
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
                    val autoSwitchToOtp = !demoShortcut &&
                        !current.isSignUpMode &&
                        current.loginMethod == PhoneLoginMethod.PIN &&
                        (result.message.contains("Security PIN", ignoreCase = true) ||
                            result.message.contains("locked", ignoreCase = true) ||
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
        val lanHint = BuildConfig.LAN_BASE_URLS.split(",").firstOrNull { it.isNotBlank() }
            ?: "http://<PC_LAN_IP>:8000/"
        return "${error.message}\n\nWithout USB: allow inbound TCP port 8000 on Windows Firewall (so $lanHint works over Wi-Fi) or save an HTTPS tunnel URL in Server settings below. With USB: run adb reverse tcp:8000 tcp:8000."
    }
}
