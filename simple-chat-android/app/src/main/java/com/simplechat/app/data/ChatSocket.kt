package com.simplechat.app.data

import android.util.Log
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
    data class CallEvent(val type: String, val data: String) : SocketEvent
}

/**
 * 长连接：OkHttp 25s ping，断线 1s→30s 指数退避 + 抖动重连。
 * 每次建连前通过 tokenProvider 取可用 access token，握手 401 时强制刷新一次。
 */
class ChatSocket(
    private val gson: Gson,
    private val tokenProvider: suspend (Boolean) -> String?,
    private val hasSession: () -> Boolean,
    private val onAuthFailure: suspend () -> Unit = {},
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
    private var authFailureCount = 0
    private var generation = 0
    private var connectJob: Job? = null
    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null

    @Synchronized
    fun connect() {
        if (_state.value == SocketState.Connected) {
            return
        }
        manualClose = false
        attempt = 0
        authFailureCount = 0
        reconnectJob?.cancel()
        connectJob?.cancel()
        connectJob = scope.launch {
            val fresh = tokenProvider(false)
            if (fresh == null) {
                _state.value = SocketState.Disconnected
                if (hasSession()) {
                    scheduleRetry(false)
                }
                return@launch
            }
            token = fresh
            openSocket()
        }
    }

    @Synchronized
    fun disconnect() {
        Log.d(TAG, "disconnect")
        manualClose = true
        connectJob?.cancel()
        reconnectJob?.cancel()
        heartbeatJob?.cancel()
        webSocket?.close(NORMAL_CLOSURE, "bye")
        webSocket = null
        token = null
        authFailureCount = 0
        _state.value = SocketState.Disconnected
    }

    @Synchronized
    private fun openSocket() {
        val currentToken = token ?: return
        if (manualClose) {
            return
        }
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

    private fun scheduleReconnect(closedGeneration: Int, forceRefresh: Boolean, authFailure: Boolean) {
        if (closedGeneration != generation) {
            return
        }
        heartbeatJob?.cancel()
        _state.value = SocketState.Disconnected
        if (manualClose || !hasSession()) {
            return
        }
        if (authFailure) {
            authFailureCount++
            if (authFailureCount >= MAX_AUTH_FAILURES) {
                manualClose = true
                scope.launch { onAuthFailure() }
                return
            }
        }
        scheduleRetry(forceRefresh)
    }

    /**
     * 取 token 失败与会话失效是两种状态：会话还在时按退避继续取，只有本地会话清空才停止。
     */
    private fun scheduleRetry(forceRefresh: Boolean) {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            while (!manualClose) {
                val backoff = min(MAX_BACKOFF_MILLIS, BASE_BACKOFF_MILLIS shl min(attempt, 5))
                attempt++
                delay(backoff + Random.nextLong(0, JITTER_MILLIS))
                if (manualClose) {
                    return@launch
                }
                val fresh = tokenProvider(forceRefresh)
                if (fresh != null) {
                    token = fresh
                    openSocket()
                    return@launch
                }
                if (!hasSession()) {
                    _state.value = SocketState.Disconnected
                    return@launch
                }
            }
        }
    }

    private inner class SocketListener(private val listenerGeneration: Int) : WebSocketListener() {

        override fun onOpen(webSocket: WebSocket, response: Response) {
            if (listenerGeneration != generation) {
                return
            }
            Log.d(TAG, "onOpen")
            attempt = 0
            authFailureCount = 0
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
            Log.w(TAG, "onFailure code=" + response?.code, t)
            val authFailure = response?.code == 401
            scheduleReconnect(listenerGeneration, authFailure, authFailure)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.d(TAG, "onClosed code=" + code + ", reason=" + reason)
            scheduleReconnect(listenerGeneration, false, false)
        }
    }

    private fun parseEvent(text: String): SocketEvent? {
        val frame = try {
            JSONObject(text)
        } catch (_: Exception) {
            return null
        }
        val type = frame.optString("type")
        return when (type) {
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
            else -> if (type.startsWith("call.")) {
                SocketEvent.CallEvent(type, (frame.optJSONObject("data") ?: JSONObject()).toString())
            } else {
                null
            }
        }
    }

    companion object {
        private const val TAG = "ChatSocket"
        private const val NORMAL_CLOSURE = 1000
        private const val BASE_BACKOFF_MILLIS = 1_000L
        private const val MAX_BACKOFF_MILLIS = 30_000L
        private const val JITTER_MILLIS = 300L
        private const val HEARTBEAT_MILLIS = 30_000L
        private const val MAX_AUTH_FAILURES = 2
        private const val PING_FRAME = """{"type":"ping"}"""
    }
}
