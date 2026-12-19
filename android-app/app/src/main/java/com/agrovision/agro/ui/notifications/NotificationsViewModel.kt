package com.agrovision.agro.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.SseStreamState
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.BridgeStatusOut
import com.agrovision.agro.data.model.ChannelConfigUpdateRequest
import com.agrovision.agro.data.model.NotificationConfigOut
import com.agrovision.agro.data.model.NotificationLogOut
import com.agrovision.agro.data.model.SendNotificationRequest
import com.agrovision.agro.data.model.SimulateInboundRequest
import com.agrovision.agro.data.repository.AssistantNotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val farmerId: String? = null,
    val config: NotificationConfigOut? = null,
    val bridgeStatus: BridgeStatusOut? = null,
    val logs: List<NotificationLogOut> = emptyList(),
    val channelFilter: String = "all",
    val sseConnected: Boolean = false,
    val testPhoneInput: String = "9382657200",
    val customMessageInput: String = "",
    val simulateInboundInput: String = "WEATHER",
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val assistantNotificationRepository: AssistantNotificationRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            _uiState.update { it.copy(farmerId = session.farmerId) }
            refresh()
            observeSse(session.farmerId)
        }
    }

    private fun observeSse(farmerId: String?) {
        viewModelScope.launch {
            assistantNotificationRepository.observeNotificationStream(farmerId).collect { state ->
                when (state) {
                    is SseStreamState.Connected -> {
                        _uiState.update { it.copy(sseConnected = true) }
                    }
                    is SseStreamState.Disconnected -> {
                        _uiState.update { it.copy(sseConnected = false) }
                    }
                    is SseStreamState.EventReceived -> {
                        refreshLogsOnly()
                    }
                }
            }
        }
    }

    fun refresh() {
        val fid = _uiState.value.farmerId
        val filter = _uiState.value.channelFilter
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val cfgDef = async { assistantNotificationRepository.getNotificationConfig(fid) }
            val logsDef = async {
                assistantNotificationRepository.listNotificationLogs(
                    farmerId = fid,
                    channel = if (filter == "all") null else filter,
                )
            }
            val cfgRes = cfgDef.await()
            val logsRes = logsDef.await()

            _uiState.update {
                val cfg = (cfgRes as? ApiResult.Success)?.data
                it.copy(
                    config = cfg ?: it.config,
                    bridgeStatus = cfg?.bridgeStatus ?: it.bridgeStatus,
                    testPhoneInput = cfg?.testPhone ?: it.testPhoneInput,
                    logs = (logsRes as? ApiResult.Success)?.data ?: it.logs,
                    isLoading = false,
                    errorMessage = (logsRes as? ApiResult.Error)?.message ?: (cfgRes as? ApiResult.Error)?.message,
                )
            }
        }
    }

    private fun refreshLogsOnly() {
        val fid = _uiState.value.farmerId
        val filter = _uiState.value.channelFilter
        viewModelScope.launch {
            val res = assistantNotificationRepository.listNotificationLogs(
                farmerId = fid,
                channel = if (filter == "all") null else filter,
            )
            if (res is ApiResult.Success) {
                _uiState.update { it.copy(logs = res.data) }
            }
        }
    }

    fun selectChannelFilter(channel: String) {
        _uiState.update { it.copy(channelFilter = channel) }
        refreshLogsOnly()
    }

    fun onTestPhoneChange(v: String) = _uiState.update { it.copy(testPhoneInput = v) }
    fun onCustomMessageChange(v: String) = _uiState.update { it.copy(customMessageInput = v) }
    fun onSimulateInputChange(v: String) = _uiState.update { it.copy(simulateInboundInput = v) }

    fun sendTestAlert(channel: String = "both") {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val res = assistantNotificationRepository.sendNotification(
                SendNotificationRequest(
                    farmerId = s.farmerId,
                    phoneNumber = s.testPhoneInput.ifBlank { "9382657200" },
                    channel = channel,
                    messageText = s.customMessageInput.takeIf { it.isNotBlank() },
                    live = true,
                )
            )
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            customMessageInput = "",
                            statusMessage = "Dispatched ${res.data.sent.size} notification(s) to +91 ${res.data.phoneNumber}.",
                        )
                    }
                    refreshLogsOnly()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isBusy = false, errorMessage = res.message)
                }
            }
        }
    }

    fun simulateInboundReply() {
        val s = _uiState.value
        val text = s.simulateInboundInput.trim().ifBlank { "WEATHER" }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val res = assistantNotificationRepository.simulateInbound(
                SimulateInboundRequest(
                    farmerId = s.farmerId,
                    phoneNumber = s.testPhoneInput.ifBlank { "9382657200" },
                    channel = "whatsapp",
                    messageText = text,
                    liveReply = false,
                )
            )
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Inbound reply processed & Kisan AI response logged.",
                        )
                    }
                    refreshLogsOnly()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isBusy = false, errorMessage = res.message) }
            }
        }
    }

    fun toggleConfigFlag(
        whatsappEnabled: Boolean? = null,
        smsEnabled: Boolean? = null,
        autoReplyEnabled: Boolean? = null,
    ) {
        val s = _uiState.value
        viewModelScope.launch {
            val res = assistantNotificationRepository.updateNotificationConfig(
                ChannelConfigUpdateRequest(
                    farmerId = s.farmerId ?: "global",
                    testPhone = s.testPhoneInput.takeIf { it.isNotBlank() },
                    whatsappEnabled = whatsappEnabled,
                    smsEnabled = smsEnabled,
                    autoReplyEnabled = autoReplyEnabled,
                )
            )
            if (res is ApiResult.Success) {
                _uiState.update { it.copy(config = res.data, bridgeStatus = res.data.bridgeStatus) }
            }
        }
    }

    fun connectWaBridge() {
        viewModelScope.launch {
            val res = assistantNotificationRepository.connectWaBridge()
            if (res is ApiResult.Success) {
                _uiState.update { it.copy(bridgeStatus = res.data) }
            }
        }
    }

    fun requestPairingCode() {
        viewModelScope.launch {
            val res = assistantNotificationRepository.requestWaPairingCode()
            if (res is ApiResult.Success) {
                _uiState.update { it.copy(bridgeStatus = res.data) }
            }
        }
    }

    fun markAllRead() {
        val fid = _uiState.value.farmerId
        viewModelScope.launch {
            assistantNotificationRepository.markNotificationsRead(farmerId = fid)
            refreshLogsOnly()
        }
    }

    fun clearLogs() {
        val fid = _uiState.value.farmerId
        viewModelScope.launch {
            assistantNotificationRepository.clearNotificationLogs(fid)
            refreshLogsOnly()
        }
    }
}
