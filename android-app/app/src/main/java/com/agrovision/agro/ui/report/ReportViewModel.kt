package com.agrovision.agro.ui.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.BaseUrlProvider
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.DiagnosisReportOut
import com.agrovision.agro.data.repository.DiagnosisRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportUiState(
    val report: DiagnosisReportOut? = null,
    val phoneForSms: String = "",
    val feedbackSubmitted: String? = null,
    val statusNotice: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class ReportViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val diagnosisRepository: DiagnosisRepository,
    private val sessionManager: SessionManager,
    private val baseUrlProvider: BaseUrlProvider,
    private val voicePlayer: AgroVoicePlayer,
) : ViewModel() {

    private val reportId: String = savedStateHandle.get<String>("reportId").orEmpty()

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    val isPlayingAudio: StateFlow<Boolean> = voicePlayer.isPlaying

    init {
        load()
    }

    fun resolveImageUrl(path: String?): String? = baseUrlProvider.resolveRelativeUrl(path)

    fun load() {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    phoneForSms = session.phone.ifBlank { "9382657200" },
                )
            }
            when (val res = diagnosisRepository.getReportDetail(reportId)) {
                is ApiResult.Success -> _uiState.update { it.copy(report = res.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun togglePlayAdvisory() {
        val rep = _uiState.value.report ?: return
        if (isPlayingAudio.value) {
            voicePlayer.stop()
            return
        }
        val lang = LocaleManager.syncedApiLanguageCode()
        voicePlayer.playAdvisorySpeech(
            condition = rep.prediction.conditionDisplayName.ifBlank { rep.prediction.primaryCondition },
            crop = rep.cropType,
            risk = rep.riskAssessment.riskLevel,
            languageCode = lang,
            utteranceId = "report_${rep.reportId}",
        )
    }

    fun submitFeedback(outcome: String) {
        val rep = _uiState.value.report ?: return
        viewModelScope.launch {
            when (val res = diagnosisRepository.submitFeedback(rep.reportId, outcome)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        feedbackSubmitted = outcome,
                        statusNotice = "Feedback recorded (${res.data.outcome}). Thank you!",
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun onSmsPhoneChange(v: String) = _uiState.update { it.copy(phoneForSms = v) }

    fun resendSms() {
        val rep = _uiState.value.report ?: return
        val phone = _uiState.value.phoneForSms.trim().ifBlank { "9382657200" }
        viewModelScope.launch {
            when (val res = diagnosisRepository.resendSms(rep.reportId, phone)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(statusNotice = "SMS dispatched to ${res.data.phoneNumber} (${res.data.status}).")
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }
}
