package com.simplechat.app.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.simplechat.app.data.model.CallInviteDto
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface CallSignal {
    data class Accepted(val callId: String) : CallSignal
    data class Rejected(val callId: String) : CallSignal
    data class Canceled(val callId: String) : CallSignal
    data class Ended(val callId: String) : CallSignal
    data class Timeout(val callId: String) : CallSignal
}

/**
 * 全局呼叫状态：保存当前来电邀请，并把 call.* 事件转换成呼叫信号供通话页消费。
 */
class CallCoordinator(private val gson: Gson) {

    private val _incoming = MutableStateFlow<CallInviteDto?>(null)
    val incoming: StateFlow<CallInviteDto?> = _incoming.asStateFlow()

    private val _signals = MutableSharedFlow<CallSignal>(extraBufferCapacity = 16)
    val signals: SharedFlow<CallSignal> = _signals.asSharedFlow()

    fun onSocketEvent(event: SocketEvent.CallEvent) {
        val data = parseObject(event.data) ?: return
        when (event.type) {
            TYPE_INVITE -> {
                val invite = gson.fromJson(data, CallInviteDto::class.java) ?: return
                if (!invite.callId.isNullOrBlank()) {
                    _incoming.value = invite
                }
            }
            TYPE_ACCEPTED -> callIdOf(data)?.let { _signals.tryEmit(CallSignal.Accepted(it)) }
            TYPE_REJECTED -> callIdOf(data)?.let { _signals.tryEmit(CallSignal.Rejected(it)) }
            TYPE_CANCELED -> callIdOf(data)?.let { _signals.tryEmit(CallSignal.Canceled(it)) }
            TYPE_ENDED -> callIdOf(data)?.let { _signals.tryEmit(CallSignal.Ended(it)) }
            TYPE_TIMEOUT -> callIdOf(data)?.let { _signals.tryEmit(CallSignal.Timeout(it)) }
        }
    }

    fun clearIncoming(callId: String) {
        if (_incoming.value?.callId == callId) {
            _incoming.value = null
        }
    }

    fun reset() {
        _incoming.value = null
    }

    fun currentIncoming(): CallInviteDto? = _incoming.value

    private fun parseObject(raw: String): JsonObject? = try {
        JsonParser.parseString(raw).takeIf { it.isJsonObject }?.asJsonObject
    } catch (_: Exception) {
        null
    }

    private fun callIdOf(data: JsonObject): String? =
        data.get("callId")?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }

    companion object {
        private const val TYPE_INVITE = "call.invite"
        private const val TYPE_ACCEPTED = "call.accepted"
        private const val TYPE_REJECTED = "call.rejected"
        private const val TYPE_CANCELED = "call.canceled"
        private const val TYPE_ENDED = "call.ended"
        private const val TYPE_TIMEOUT = "call.timeout"
    }
}
