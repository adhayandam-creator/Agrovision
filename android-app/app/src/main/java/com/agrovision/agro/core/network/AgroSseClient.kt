package com.agrovision.agro.core.network

import com.agrovision.agro.data.model.SseNotificationEvent
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface SseStreamState {
    data class Connected(val farmerId: String?) : SseStreamState
    data class EventReceived(val event: SseNotificationEvent) : SseStreamState
    data class Disconnected(val reason: String?) : SseStreamState
}

/**
 * Subscribes to FastAPI's Server-Sent Events stream at `/api/notifications/stream`
 * using OkHttp SSE, automatically reconnecting while the collector remains active.
 */
class AgroSseClient(
    private val sseOkHttpClient: OkHttpClient,
    private val baseUrlProvider: BaseUrlProvider,
    private val json: Json,
) {
    private val eventSourceFactory = EventSources.createFactory(sseOkHttpClient)

    fun observeNotifications(farmerId: String?): Flow<SseStreamState> = callbackFlow {
        var activeSource: EventSource? = null
        var closed = false

        val connectionJob = launch {
            var retryDelayMs = 2_000L
            while (isActive && !closed) {
                val base = baseUrlProvider.getBaseUrl().trimEnd('/')
                val query = if (!farmerId.isNullOrBlank()) {
                    "?farmer_id=${URLEncoder.encode(farmerId, StandardCharsets.UTF_8.name())}"
                } else {
                    ""
                }
                val request = Request.Builder()
                    .url("$base/api/notifications/stream$query")
                    .header("Accept", "text/event-stream")
                    .build()

                val gate = kotlinx.coroutines.CompletableDeferred<Unit>()

                activeSource = eventSourceFactory.newEventSource(
                    request,
                    object : EventSourceListener() {
                        override fun onOpen(eventSource: EventSource, response: Response) {
                            retryDelayMs = 2_000L
                            trySend(SseStreamState.Connected(farmerId))
                        }

                        override fun onEvent(
                            eventSource: EventSource,
                            id: String?,
                            type: String?,
                            data: String,
                        ) {
                            val trimmed = data.trim()
                            if (trimmed.isEmpty()) return
                            val parsed = runCatching {
                                json.decodeFromString<SseNotificationEvent>(trimmed)
                            }.getOrNull() ?: return

                            if (parsed.type == "connected") {
                                trySend(SseStreamState.Connected(parsed.farmerId ?: farmerId))
                            } else {
                                trySend(SseStreamState.EventReceived(parsed))
                            }
                        }

                        override fun onClosed(eventSource: EventSource) {
                            trySend(SseStreamState.Disconnected("Stream closed"))
                            gate.complete(Unit)
                        }

                        override fun onFailure(
                            eventSource: EventSource,
                            t: Throwable?,
                            response: Response?,
                        ) {
                            trySend(SseStreamState.Disconnected(t?.localizedMessage ?: "HTTP ${response?.code}"))
                            gate.complete(Unit)
                        }
                    },
                )

                gate.await()
                if (!closed && isActive) {
                    delay(retryDelayMs)
                    retryDelayMs = (retryDelayMs * 2).coerceAtMost(20_000L)
                }
            }
        }

        awaitClose {
            closed = true
            activeSource?.cancel()
            connectionJob.cancel()
        }
    }
}
