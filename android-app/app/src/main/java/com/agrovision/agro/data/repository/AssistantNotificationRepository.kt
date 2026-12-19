package com.agrovision.agro.data.repository

import com.agrovision.agro.core.i18n.LocaleManager
import com.agrovision.agro.core.network.AgroApiService
import com.agrovision.agro.core.network.AgroSseClient
import com.agrovision.agro.core.network.ApiResult
import com.agrovision.agro.core.network.SseStreamState
import com.agrovision.agro.core.network.safeApiCall
import com.agrovision.agro.core.session.SessionManager
import com.agrovision.agro.data.model.BridgeStatusOut
import com.agrovision.agro.data.model.ChannelConfigUpdateRequest
import com.agrovision.agro.data.model.ChatMessageDto
import com.agrovision.agro.data.model.ChatRequest
import com.agrovision.agro.data.model.ChatResponse
import com.agrovision.agro.data.model.MarkReadRequest
import com.agrovision.agro.data.model.NotificationConfigOut
import com.agrovision.agro.data.model.NotificationLogOut
import com.agrovision.agro.data.model.SendNotificationRequest
import com.agrovision.agro.data.model.SendNotificationResponse
import com.agrovision.agro.data.model.SimpleOkResponse
import com.agrovision.agro.data.model.SimulateInboundRequest
import com.agrovision.agro.data.model.SimulateInboundResponse
import kotlinx.coroutines.flow.Flow

class AssistantNotificationRepository(
    private val api: AgroApiService,
    private val sseClient: AgroSseClient,
    private val sessionManager: SessionManager,
) {
    suspend fun chat(
        message: String,
        cropType: String?,
        cropStage: String?,
        currentCondition: String?,
        location: String?,
        history: List<ChatMessageDto>,
    ): ApiResult<ChatResponse> {
        val session = sessionManager.getCurrentSession()
        val syncedLang = LocaleManager.syncedApiLanguageCode(session.preferredLanguage)
        return safeApiCall {
            api.chat(
                ChatRequest(
                    message = message.trim(),
                    cropType = cropType,
                    cropStage = cropStage,
                    currentCondition = currentCondition,
                    location = location,
                    language = syncedLang,
                    history = history.takeLast(10),
                )
            )
        }
    }

    fun observeNotificationStream(farmerId: String?): Flow<SseStreamState> =
        sseClient.observeNotifications(farmerId)

    suspend fun getNotificationConfig(farmerId: String?): ApiResult<NotificationConfigOut> =
        safeApiCall { api.getNotificationConfig(farmerId) }

    suspend fun updateNotificationConfig(request: ChannelConfigUpdateRequest): ApiResult<NotificationConfigOut> =
        safeApiCall { api.updateNotificationConfig(request) }

    suspend fun sendNotification(request: SendNotificationRequest): ApiResult<SendNotificationResponse> =
        safeApiCall { api.sendNotification(request) }

    suspend fun listNotificationLogs(
        farmerId: String? = null,
        channel: String? = null,
        limit: Int = 40,
    ): ApiResult<List<NotificationLogOut>> =
        safeApiCall { api.listNotificationLogs(farmerId, channel, limit) }

    suspend fun markNotificationsRead(
        farmerId: String? = null,
        logId: String? = null,
    ): ApiResult<SimpleOkResponse> =
        safeApiCall { api.markNotificationsRead(MarkReadRequest(farmerId, logId)) }

    suspend fun clearNotificationLogs(farmerId: String? = null): ApiResult<SimpleOkResponse> =
        safeApiCall { api.clearNotificationLogs(farmerId) }

    suspend fun simulateInbound(request: SimulateInboundRequest): ApiResult<SimulateInboundResponse> =
        safeApiCall { api.simulateInboundNotification(request) }

    suspend fun getWaBridgeStatus(): ApiResult<BridgeStatusOut> =
        safeApiCall { api.getWaBridgeStatus() }

    suspend fun connectWaBridge(): ApiResult<BridgeStatusOut> =
        safeApiCall { api.connectWaBridge() }

    suspend fun logoutWaBridge(): ApiResult<BridgeStatusOut> =
        safeApiCall { api.logoutWaBridge() }

    suspend fun requestWaPairingCode(): ApiResult<BridgeStatusOut> =
        safeApiCall { api.requestWaPairingCode() }
}
