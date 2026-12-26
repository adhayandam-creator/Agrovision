package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class BridgeStatusOut(
    val status: String = "offline",
    val qr: String? = null,
    val phone: String? = null,
    @SerialName("pairing_code") val pairingCode: String? = null,
    val error: String? = null,
)

@Serializable
data class NotificationConfigOut(
    val id: String = "",
    @SerialName("farmer_id") val farmerId: String = "global",
    @SerialName("sender_phone") val senderPhone: String = "",
    @SerialName("test_phone") val testPhone: String = "9382657200",
    @SerialName("whatsapp_enabled") val whatsappEnabled: Boolean = true,
    @SerialName("whatsapp_provider") val whatsappProvider: String = "local_qr",
    @SerialName("callmebot_apikey") val callmebotApikey: String = "",
    @SerialName("meta_phone_number_id") val metaPhoneNumberId: String = "",
    @SerialName("meta_access_token") val metaAccessToken: String = "",
    @SerialName("meta_verify_token") val metaVerifyToken: String = "agrovision-verify-2026",
    @SerialName("sms_enabled") val smsEnabled: Boolean = true,
    @SerialName("sms_provider") val smsProvider: String = "android_gateway",
    @SerialName("android_gateway_url") val androidGatewayUrl: String = "",
    @SerialName("android_gateway_key") val androidGatewayKey: String = "",
    @SerialName("fast2sms_apikey") val fast2smsApikey: String = "",
    @SerialName("auto_reply_enabled") val autoReplyEnabled: Boolean = true,
    @SerialName("notify_on_diagnosis") val notifyOnDiagnosis: Boolean = true,
    @SerialName("notify_on_weather_alert") val notifyOnWeatherAlert: Boolean = true,
    @SerialName("channel_preferences") val channelPreferences: Map<String, Map<String, Boolean>> = emptyMap(),
    val version: Int = 1,
    @SerialName("bridge_status") val bridgeStatus: BridgeStatusOut = BridgeStatusOut(),
    @SerialName("lan_sms_webhook_url") val lanSmsWebhookUrl: String = "",
    @SerialName("whatsapp_live_ready") val whatsappLiveReady: Boolean = false,
    @SerialName("sms_live_ready") val smsLiveReady: Boolean = false,
)

@Serializable
data class ChannelConfigUpdateRequest(
    @SerialName("farmer_id") val farmerId: String? = "global",
    @SerialName("test_phone") val testPhone: String? = null,
    @SerialName("whatsapp_enabled") val whatsappEnabled: Boolean? = null,
    @SerialName("whatsapp_provider") val whatsappProvider: String? = null,
    @SerialName("callmebot_apikey") val callmebotApikey: String? = null,
    @SerialName("sms_enabled") val smsEnabled: Boolean? = null,
    @SerialName("sms_provider") val smsProvider: String? = null,
    @SerialName("android_gateway_url") val androidGatewayUrl: String? = null,
    @SerialName("android_gateway_key") val androidGatewayKey: String? = null,
    @SerialName("auto_reply_enabled") val autoReplyEnabled: Boolean? = null,
    @SerialName("notify_on_diagnosis") val notifyOnDiagnosis: Boolean? = null,
    @SerialName("notify_on_weather_alert") val notifyOnWeatherAlert: Boolean? = null,
    @SerialName("channel_preferences") val channelPreferences: Map<String, Map<String, Boolean>>? = null,
    val version: Int? = null,
)

@Serializable
data class NotificationLogOut(
    val id: String = "",
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("report_id") val reportId: String? = null,
    val channel: String = "whatsapp",
    val direction: String = "outbound",
    val provider: String = "",
    @SerialName("phone_number") val phoneNumber: String = "",
    @SerialName("message_text") val messageText: String = "",
    val status: String = "",
    val detail: Map<String, JsonElement> = emptyMap(),
    val read: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class SendNotificationRequest(
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("phone_number") val phoneNumber: String = "9382657200",
    val channel: String = "both",
    @SerialName("message_text") val messageText: String? = null,
    @SerialName("report_id") val reportId: String? = null,
    val live: Boolean = true,
)

@Serializable
data class SendNotificationResponse(
    val sent: List<NotificationLogOut> = emptyList(),
    @SerialName("phone_number") val phoneNumber: String = "",
    @SerialName("message_text") val messageText: String = "",
)

@Serializable
data class SimulateInboundRequest(
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("phone_number") val phoneNumber: String = "9382657200",
    val channel: String = "whatsapp",
    @SerialName("message_text") val messageText: String,
    @SerialName("live_reply") val liveReply: Boolean = false,
)

@Serializable
data class SimulateInboundResponse(
    val inbound: NotificationLogOut? = null,
    val reply: NotificationLogOut? = null,
)

@Serializable
data class MarkReadRequest(
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("log_id") val logId: String? = null,
)

@Serializable
data class SimpleOkResponse(
    val ok: Boolean = true,
    val cleared: Boolean = false,
)

@Serializable
data class SseNotificationEvent(
    val type: String = "",
    val id: String? = null,
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("report_id") val reportId: String? = null,
    val entity: String? = null,
    val action: String? = null,
    @SerialName("entity_id") val entityId: String? = null,
    val version: Int? = null,
    val channel: String? = null,
    val direction: String? = null,
    val provider: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("message_text") val messageText: String? = null,
    val status: String? = null,
    val read: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

object NotificationMatrixHelper {
    val TYPES = listOf("diagnosis", "weather_spray", "system_updates", "security_alerts")
    val CHANNELS = listOf("in_app", "push", "email")

    fun normalize(raw: Map<String, Map<String, Boolean>>?): Map<String, Map<String, Boolean>> {
        val out = linkedMapOf<String, Map<String, Boolean>>()
        TYPES.forEach { t ->
            if (t == "security_alerts") {
                out[t] = CHANNELS.associateWith { true }
            } else {
                val src = raw?.get(t).orEmpty()
                out[t] = mapOf(
                    "in_app" to (src["in_app"] ?: true),
                    "push" to (src["push"] ?: (t != "system_updates")),
                    "email" to (src["email"] ?: false),
                )
            }
        }
        return out
    }
}
