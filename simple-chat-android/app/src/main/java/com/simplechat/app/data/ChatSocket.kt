package com.simplechat.app.data

import com.google.gson.Gson
import com.simplechat.app.data.model.MessageDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.random.Random

sealed interface SocketState {
    data object Disconnected : SocketState
    data object Connecting : SocketState
    data object Connected : SocketState
}

sealed interface SocketEvent {
    data object Ready : SocketEvent
    data class MessageNew(val conversationId: String, val message: MessageDto) : SocketEvent
    data class ConversationChanged(val conversationId: String, val action: String) : SocketEvent
    data class FriendRequest(val conversationId: String?) : SocketEvent
}

/**
 * 长连接：OkHttp 25s ping，断线 1s→30s 指数退避 + 抖动重连。
 */
class ChatSocket(
    private val gson: Gson,
    private val url: String = ApiClient.WS_URL,
) {

    private val client = OkHttpClient.Builder()
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<SocketState>(SocketState.Disconnected)
    val state: StateFlow<SocketState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<SocketEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<SocketEvent> = _events.asSharedFlow()

    private var webSocket: WebSocket? = null
    private var token: String? = null
    private var manualClose = false
    private var attempt = 0
    private var generation = 0
    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null

    @Synchronized
    fun connect(newToken: String) {
        if (newToken == token && _state.value != SocketState.Disconnected) {
            return
        }
        token = newToken
        manualClose = false
        attempt = 0
        reconnectJob?.cancel()
        openSocket()
    }

    @Synchronized
    fun disconnect() {
        manualClose = true
        reconnectJob?.cancel()
        heartbeatJob?.cancel()
        webSocket?.close(NORMAL_CLOSURE, "bye")
        webSocket = null
        token = null
        _state.value = SocketState.Disconnected
    }

    private fun openSocket() {
        val currentToken = token ?: return
        _state.value = SocketState.Connecting
        generation++
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $currentToken")
            .build()
        webSocket?.cancel()
        webSocket = client.newWebSocket(request, SocketListener(generation))
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (true) {
                delay(HEARTBEAT_MILLIS)
                webSocket?.send(PING_FRAME)
            }
        }
    }

    private fun scheduleReconnect(closedGeneration: Int) {
        if (closedGeneration != generation) {
            return
        }
        heartbeatJob?.cancel()
        _state.value = SocketState.Disconnected
        if (manualClose || token == null) {
            return
        }
        val backoff = min(MAX_BACKOFF_MILLIS, BASE_BACKOFF_MILLIS shl min(attempt, 5))
        attempt++
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(backoff + Random.nextLong(0, JITTER_MILLIS))
            if (!manualClose) {
                openSocket()
            }
        }
    }

    private inner class SocketListener(private val listenerGeneration: Int) : WebSocketListener() {

        override fun onOpen(webSocket: WebSocket, response: Response) {
            if (listenerGeneration != generation) {
                return
            }
            attempt = 0
            _state.value = SocketState.Connected
            startHeartbeat()
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            if (listenerGeneration != generation) {
                return
            }
            parseEvent(text)?.let { _events.tryEmit(it) }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            scheduleReconnect(listenerGeneration)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            scheduleReconnect(listenerGeneration)
        }
    }

    private fun parseEvent(text: String): SocketEvent? {
        val frame = try {
            JSONObject(text)
        } catch (_: Exception) {
            return null
        }
        return when (frame.optString("type")) {
            "ready" -> SocketEvent.Ready
            "message.new" -> {
                val data = frame.optJSONObject("data") ?: return null
                val message = data.optJSONObject("message") ?: return null
                SocketEvent.MessageNew(
                    conversationId = data.optString("conversationId"),
                    message = gson.fromJson(message.toString(), MessageDto::class.java),
                )
            }
            "conversation.changed" -> {
                val data = frame.optJSONObject("data") ?: return null
                SocketEvent.ConversationChanged(
                    conversationId = data.optString("conversationId"),
                    action = data.optString("action"),
                )
            }
            "friend.request" -> SocketEvent.FriendRequest(null)
            else -> null
        }
    }

    companion object {
        private const val NORMAL_CLOSURE = 1000
        private const val BASE_BACKOFF_MILLIS = 1_000L
        private const val MAX_BACKOFF_MILLIS = 30_000L
        private const val JITTER_MILLIS = 300L
        private const val HEARTBEAT_MILLIS = 30_000L
        private const val PING_FRAME = """{"type":"ping"}"""
    }
}
