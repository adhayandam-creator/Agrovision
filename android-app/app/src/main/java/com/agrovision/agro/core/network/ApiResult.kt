package com.agrovision.agro.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>
}

@Serializable
private data class FastApiErrorBody(
    val detail: String? = null,
    val message: String? = null,
)

private val errorJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: HttpException) {
        val raw = e.response()?.errorBody()?.string()
        val parsedMessage = raw?.let {
            runCatching { errorJson.decodeFromString<FastApiErrorBody>(it) }.getOrNull()
        }?.let { it.detail ?: it.message }
        ApiResult.Error(
            message = parsedMessage ?: "Server error (${e.code()})",
            code = e.code(),
        )
    } catch (e: IOException) {
        ApiResult.Error(
            message = e.localizedMessage ?: "Cannot reach FastAPI server. Verify it is running on port 8000.",
        )
    } catch (e: Exception) {
        ApiResult.Error(message = e.localizedMessage ?: "Unexpected error occurred.")
    }
}
