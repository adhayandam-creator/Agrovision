package com.agrovision.agro.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import retrofit2.HttpException
import java.io.IOException

@Serializable
data class AccountLockInfo(
    val code: String = "ACCOUNT_LOCKED",
    val message: String = "Your AGROVISION account has been locked by an administrator.",
    val reason: String = "Administrative security review",
    @SerialName("reason_i18n") val reasonI18n: Map<String, String> = emptyMap(),
    @SerialName("farmer_id") val farmerId: String? = null,
    @SerialName("farmer_name") val farmerName: String? = null,
    val phone: String? = null,
)

@Serializable
data class UnlockRequestResponse(
    val submitted: Boolean = false,
    @SerialName("request_id") val requestId: String = "",
    val status: String = "PENDING",
    val message: String = "",
)

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val message: String,
        val code: Int? = null,
        val lockInfo: AccountLockInfo? = null,
    ) : ApiResult<Nothing>
}

private val errorJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: HttpException) {
        val raw = e.response()?.errorBody()?.string()
        var parsedMessage: String? = null
        var lockInfo: AccountLockInfo? = null
        if (!raw.isNullOrBlank()) {
            runCatching {
                val root = errorJson.parseToJsonElement(raw).jsonObject
                val detailEl = root["detail"]
                when {
                    detailEl is JsonPrimitive -> parsedMessage = detailEl.contentOrNull
                    detailEl is JsonObject -> {
                        val code = (detailEl["code"] as? JsonPrimitive)?.contentOrNull
                        if (e.code() == 423 || code == "ACCOUNT_LOCKED") {
                            lockInfo = errorJson.decodeFromJsonElement(AccountLockInfo.serializer(), detailEl)
                            parsedMessage = lockInfo?.message
                        } else {
                            parsedMessage = (detailEl["message"] as? JsonPrimitive)?.contentOrNull
                        }
                    }
                    else -> parsedMessage = (root["message"] as? JsonPrimitive)?.contentOrNull
                }
            }
        }
        if (e.code() == 423 && lockInfo == null) {
            lockInfo = AccountLockInfo(message = parsedMessage ?: "Your AGROVISION account has been locked by an administrator.")
        }
        ApiResult.Error(
            message = parsedMessage ?: "Server error (${e.code()})",
            code = e.code(),
            lockInfo = lockInfo,
        )
    } catch (e: IOException) {
        ApiResult.Error(
            message = e.localizedMessage ?: "Cannot reach FastAPI server. Verify it is running on port 8000.",
        )
    } catch (e: Exception) {
        ApiResult.Error(message = e.localizedMessage ?: "Unexpected error occurred.")
    }
}
