package com.agrovision.agro.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.audio.AgroVoicePlayer
import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.ActionStep
import com.agrovision.agro.data.model.ChatMessageDto
import com.agrovision.agro.data.model.ClarifyingQuestion
import com.agrovision.agro.data.repository.AssistantNotificationRepository
import com.agrovision.agro.data.repository.AuthFarmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AssistantBubble(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val audioText: String? = null,
    val actions: List<ActionStep> = emptyList(),
    val clarifyingQuestion: ClarifyingQuestion? = null,
    val sourceAttribution: String? = null,
)

data class AssistantUiState(
    val messages: List<AssistantBubble> = emptyList(),
    val inputText: String = "",
    val quickSuggestions: List<String> = listOf(
        "Yellowing leaves in Wheat",
        "Best spray window today?",
        "Organic neem oil dosage",
    ),
    val activeCrop: String? = null,
    val activeStage: String? = null,
    val activeLocation: String? = null,
    val languageCode: String = "en",
    val isSending: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val assistantNotificationRepository: AssistantNotificationRepository,
    private val authFarmRepository: AuthFarmRepository,
    private val sessionManager: SessionManager,
    private val voicePlayer: AgroVoicePlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    val isAudioPlaying: StateFlow<Boolean> = voicePlayer.isPlaying

    init {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            val farmsRes = authFarmRepository.listFarms(session.farmerId)
            val farm = (farmsRes as? ApiResult.Success)?.data?.let { list ->
                list.firstOrNull { it.id == session.farmId } ?: list.firstOrNull()
            }
            _uiState.update {
                it.copy(
                    activeCrop = farm?.currentCrop ?: "Wheat",
                    activeStage = farm?.cropStage ?: "Vegetative",
                    activeLocation = farm?.region ?: session.district ?: "India",
                    languageCode = session.preferredLanguage,
                )
            }
        }
    }

    fun onInputChange(v: String) = _uiState.update { it.copy(inputText = v) }

    fun setError(msg: String) = _uiState.update { it.copy(errorMessage = msg) }

    fun sendMessage(overrideText: String? = null) {
        val s = _uiState.value
        val prompt = (overrideText ?: s.inputText).trim()
        if (prompt.isEmpty() || s.isSending) return

        val userBubble = AssistantBubble(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = prompt,
        )
        val history = s.messages.map {
            ChatMessageDto(role = if (it.isUser) "user" else "assistant", content = it.text)
        }

        _uiState.update {
            it.copy(
                messages = it.messages + userBubble,
                inputText = if (overrideText == null) "" else it.inputText,
                isSending = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val res = assistantNotificationRepository.chat(
                message = prompt,
                cropType = s.activeCrop,
                cropStage = s.activeStage,
                currentCondition = null,
                location = s.activeLocation,
                history = history,
            )
            when (res) {
                is ApiResult.Success -> {
                    val reply = res.data
                    val botBubble = AssistantBubble(
                        id = "b_${System.currentTimeMillis()}",
                        isUser = false,
                        text = reply.reply,
                        audioText = reply.audioReadoutText ?: reply.reply,
                        actions = reply.actions,
                        clarifyingQuestion = reply.clarifyingQuestion,
                        sourceAttribution = reply.sourceAttribution,
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + botBubble,
                            quickSuggestions = reply.quickSuggestions.ifEmpty { it.quickSuggestions },
                            isSending = false,
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSending = false, errorMessage = res.message)
                }
            }
        }
    }

    fun speakBubble(bubble: AssistantBubble) {
        if (isAudioPlaying.value) {
            voicePlayer.stop()
            return
        }
        val lang = LocaleManager.syncedApiLanguageCode(_uiState.value.languageCode)
        voicePlayer.playText(bubble.audioText ?: bubble.text, lang, bubble.id)
    }
}
