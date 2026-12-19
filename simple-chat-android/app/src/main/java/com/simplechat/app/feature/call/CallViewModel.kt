package com.simplechat.app.feature.call

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.CallCoordinator
import com.simplechat.app.data.CallRepository
import com.simplechat.app.data.CallSignal
import com.simplechat.app.data.model.CallDto
import com.simplechat.app.data.model.CallStatus
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.LocalParticipant
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoEncoding
import io.livekit.android.room.track.VideoPreset169
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class CallEndReason {
    PEER_REJECTED,
    PEER_CANCELED,
    PEER_HUNG_UP,
    TIMEOUT,
    LOCAL_HANG_UP,
}

sealed interface CallUiState {
    data object Idle : CallUiState
    data object Starting : CallUiState
    data class Ringing(val callId: String) : CallUiState
    data class Incoming(val callId: String, val callerName: String) : CallUiState
    data object Connecting : CallUiState
    data class Active(val callId: String) : CallUiState
    data class Ended(val reason: CallEndReason) : CallUiState
    data class Failed(val message: String?) : CallUiState
}

/**
 * 一对一视频通话页状态机：呼叫 API + WS 信号 + 轮询对账 + LiveKit Room 生命周期。
 */
class CallViewModel(
    application: Application,
    private val role: String,
    private val initialCallId: String?,
    private val conversationId: String?,
    private val repository: CallRepository,
    private val coordinator: CallCoordinator,
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow<CallUiState>(CallUiState.Idle)
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    private val _room = MutableStateFlow<Room?>(null)
    val room: StateFlow<Room?> = _room.asStateFlow()

    private val _localVideo = MutableStateFlow<VideoTrack?>(null)
    val localVideo: StateFlow<VideoTrack?> = _localVideo.asStateFlow()

    private val _remoteVideo = MutableStateFlow<VideoTrack?>(null)
    val remoteVideo: StateFlow<VideoTrack?> = _remoteVideo.asStateFlow()

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    private val _cameraEnabled = MutableStateFlow(true)
    val cameraEnabled: StateFlow<Boolean> = _cameraEnabled.asStateFlow()

    private val _reconnecting = MutableStateFlow(false)
    val reconnecting: StateFlow<Boolean> = _reconnecting.asStateFlow()

    private val _volume = MutableStateFlow(0.5f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private var callId: String? = initialCallId
    private var accepted = false
    private var ended = false
    private var closing = false
    private var started = false
    private var pendingConnect = false
    private var permissionGranted = false
    private var endingRemote = false
    private var pollJob: Job? = null
    private var signalJob: Job? = null
    private var roomJob: Job? = null
    private var startJob: Job? = null
    private var acceptJob: Job? = null
    private var connectJob: Job? = null

    init {
        syncInitialVolume()
        observeSignals()
        when {
            role == ROLE_CALLEE -> initIncoming()
            initialCallId != null -> resumeCall(initialCallId)
            else -> _state.value = CallUiState.Starting
        }
    }

    private fun initIncoming() {
        val invite = coordinator.currentIncoming()
        val inviteCallId = invite?.callId
        if (inviteCallId.isNullOrBlank()) {
            _state.value = CallUiState.Failed(null)
            return
        }
        callId = inviteCallId
        _state.value = CallUiState.Incoming(inviteCallId, invite.callerName.orEmpty())
        startRingingPoll(inviteCallId)
    }

    private fun resumeCall(id: String) {
        _state.value = CallUiState.Starting
        startJob = viewModelScope.launch {
            try {
                val call = repository.getCall(id)
                if (!ended && !closing) {
                    applyRemoteCall(call)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!ended && !closing) {
                    _state.value = CallUiState.Failed(e.message)
                }
            }
        }
    }

    fun onPermissionGranted() {
        if (ended || closing) {
            return
        }
        permissionGranted = true
        when {
            role == ROLE_CALLEE && _state.value is CallUiState.Incoming && !accepted -> accept()
            role == ROLE_CALLER && initialCallId == null && !started -> startOutgoingCall()
            pendingConnect -> {
                pendingConnect = false
                callId?.let { connectToRoom(it) }
            }
        }
    }

    private fun startOutgoingCall() {
        if (started || ended || closing) {
            return
        }
        val targetConversation = conversationId
        if (targetConversation.isNullOrBlank()) {
            _state.value = CallUiState.Failed(null)
            return
        }
        started = true
        _state.value = CallUiState.Starting
        startJob = viewModelScope.launch {
            try {
                val call = repository.startCall(targetConversation)
                if (ended || closing) {
                    return@launch
                }
                val newCallId = call.id ?: throw IllegalStateException()
                callId = newCallId
                _state.value = CallUiState.Ringing(newCallId)
                startRingingPoll(newCallId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!ended && !closing) {
                    _state.value = CallUiState.Failed(e.message)
                }
            }
        }
    }

    private fun observeSignals() {
        signalJob = viewModelScope.launch {
            coordinator.signals.collect { signal ->
                if (ended || closing) {
                    return@collect
                }
                val currentCallId = callId ?: return@collect
                when {
                    signal is CallSignal.Accepted && signal.callId == currentCallId ->
                        onAccepted(currentCallId)
                    signal is CallSignal.Rejected && signal.callId == currentCallId ->
                        finish(CallUiState.Ended(CallEndReason.PEER_REJECTED))
                    signal is CallSignal.Canceled && signal.callId == currentCallId ->
                        finish(CallUiState.Ended(CallEndReason.PEER_CANCELED))
                    signal is CallSignal.Ended && signal.callId == currentCallId ->
                        finish(CallUiState.Ended(CallEndReason.PEER_HUNG_UP))
                    signal is CallSignal.Timeout && signal.callId == currentCallId ->
                        finish(CallUiState.Ended(CallEndReason.TIMEOUT))
                }
            }
        }
    }

    /**
     * 响铃阶段每 2 秒对账一次：兜底 WS 漏事件，也用于发现被其他端处理或超时。
     */
    private fun startRingingPoll(id: String) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (!ended && !closing) {
                delay(RING_POLL_INTERVAL_MILLIS)
                try {
                    val call = repository.getCall(id)
                    if (!ended && !closing) {
                        applyRemoteCall(call)
                    }
                    if (call.status != CallStatus.RINGING && call.status != CallStatus.ACTIVE) {
                        return@launch
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // 网络抖动继续下一轮，由 WS 或下次轮询纠正。
                }
            }
        }
    }

    private fun applyRemoteCall(call: CallDto) {
        if (ended || closing) {
            return
        }
        val id = call.id ?: return
        when (call.status) {
            CallStatus.RINGING -> {
                if (role == ROLE_CALLER && _state.value !is CallUiState.Ringing) {
                    callId = id
                    _state.value = CallUiState.Ringing(id)
                }
            }
            CallStatus.ACTIVE -> onAccepted(id)
            CallStatus.REJECTED -> finish(CallUiState.Ended(CallEndReason.PEER_REJECTED))
            CallStatus.CANCELED -> finish(CallUiState.Ended(CallEndReason.PEER_CANCELED))
            CallStatus.ENDED -> finish(CallUiState.Ended(CallEndReason.PEER_HUNG_UP))
            CallStatus.TIMEOUT -> finish(CallUiState.Ended(CallEndReason.TIMEOUT))
        }
    }

    private fun onAccepted(id: String) {
        if (accepted || ended || closing) {
            return
        }
        callId = id
        if (permissionGranted) {
            connectToRoom(id)
        } else {
            pendingConnect = true
            _state.value = CallUiState.Connecting
        }
    }

    fun accept() {
        val id = callId ?: return
        if (role != ROLE_CALLEE || accepted || ended || closing) {
            return
        }
        _state.value = CallUiState.Connecting
        acceptJob = viewModelScope.launch {
            try {
                repository.accept(id)
                if (ended || closing) {
                    // 接听请求已生效但本地已挂断时，兜底结束避免服务端 ACTIVE 残留。
                    endIfActive(id)
                    return@launch
                }
                coordinator.clearIncoming(id)
                connectToRoom(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!ended && !closing) {
                    _state.value = CallUiState.Failed(e.message)
                }
            }
        }
    }

    fun decline() {
        hangUp()
    }

    fun hangUp() {
        if (ended || closing) {
            return
        }
        closing = true
        val id = callId
        acceptJob?.cancel()
        pollJob?.cancel()
        if (id == null) {
            startJob?.cancel()
            finish(CallUiState.Ended(CallEndReason.LOCAL_HANG_UP))
            return
        }
        viewModelScope.launch {
            hangupOnServer(id)
            finish(CallUiState.Ended(CallEndReason.LOCAL_HANG_UP))
        }
    }

    private suspend fun hangupOnServer(id: String) {
        val succeeded = try {
            when {
                accepted -> {
                    repository.end(id)
                    true
                }
                role == ROLE_CALLER -> {
                    repository.cancel(id)
                    true
                }
                else -> {
                    repository.reject(id)
                    true
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (!succeeded) {
            // 挂断与接听竞态（如对方刚接通）时查一次状态，仍 ACTIVE 则结束，避免 4 小时锁残留。
            endIfActive(id)
        }
    }

    private suspend fun endIfActive(id: String) {
        try {
            val call = repository.getCall(id)
            if (call.status == CallStatus.ACTIVE) {
                repository.end(id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 对端或超时任务会收敛。
        }
    }

    private suspend fun endCallQuietly(id: String) {
        try {
            repository.end(id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 状态冲突或网络失败时交由超时任务兜底。
        }
    }

    fun toggleMic() {
        val current = room.value ?: return
        if (ended || closing) {
            return
        }
        viewModelScope.launch {
            val nextMuted = !_muted.value
            try {
                current.localParticipant.setMicrophoneEnabled(!nextMuted)
                _muted.value = nextMuted
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 设备切换失败保持原状态。
            }
        }
    }

    fun toggleCamera() {
        val current = room.value ?: return
        if (ended || closing) {
            return
        }
        viewModelScope.launch {
            val enable = !_cameraEnabled.value
            try {
                current.localParticipant.setCameraEnabled(enable)
                _cameraEnabled.value = enable
                if (enable) {
                    _localVideo.value = current.localParticipant
                        .getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
                } else {
                    _localVideo.value = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 设备切换失败保持原状态。
            }
        }
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _volume.value = clamped
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
        if (max <= 0) {
            return
        }
        val level = (clamped * max).roundToInt().coerceIn(0, max)
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, level, 0)
        } catch (_: SecurityException) {
            // 缺少音频设置权限时仅保留 UI 状态。
        }
    }

    private fun syncInitialVolume() {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
        if (max <= 0) {
            return
        }
        val current = audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
        _volume.value = (current.toFloat() / max).coerceIn(0f, 1f)
    }

    private fun connectToRoom(id: String) {
        if (accepted || ended || closing) {
            return
        }
        accepted = true
        pollJob?.cancel()
        _state.value = CallUiState.Connecting
        connectJob?.cancel()
        connectJob = viewModelScope.launch {
            var newRoom: Room? = null
            try {
                val token = repository.token(id)
                if (ended || closing) {
                    return@launch
                }
                val url = token.url ?: throw IllegalStateException()
                val jwt = token.token ?: throw IllegalStateException()
                val createdRoom = LiveKit.create(appContext).apply {
                    // 1v1 通话使用 720p@30 采集，并将高层码率从 SDK 默认的 1.7 Mbps 提升到 2.5 Mbps，
                    // 弱网/移动网络下仍由 simulcast 低层兜底。
                    videoTrackCaptureDefaults = LocalVideoTrackOptions(
                        captureParams = VideoPreset169.H720.capture,
                    )
                    videoTrackPublishDefaults = VideoTrackPublishDefaults(
                        videoEncoding = VideoEncoding(
                            maxBitrate = VIDEO_MAX_BITRATE,
                            maxFps = VIDEO_MAX_FPS,
                        ),
                    )
                }
                newRoom = createdRoom
                _room.value = createdRoom
                roomJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    createdRoom.events.events.collect { event -> onRoomEvent(event) }
                }
                createdRoom.connect(url, jwt)
                if (ended || closing) {
                    return@launch
                }
                createdRoom.localParticipant.setMicrophoneEnabled(true)
                createdRoom.localParticipant.setCameraEnabled(true)
                if (ended || closing) {
                    return@launch
                }
                _localVideo.value = createdRoom.localParticipant
                    .getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
                _state.value = CallUiState.Active(id)
            } catch (e: CancellationException) {
                if (newRoom != null && _room.value === newRoom) {
                    releaseRoom()
                }
                throw e
            } catch (e: Exception) {
                if (newRoom != null && _room.value === newRoom) {
                    releaseRoom()
                }
                if (!ended && !closing) {
                    // 已接通（accepted=true）后建连失败必须结束服务端通话，避免 ACTIVE 与长 TTL 锁残留。
                    endCallQuietly(id)
                    if (!ended && !closing) {
                        _state.value = CallUiState.Failed(e.message)
                    }
                }
            }
        }
    }

    private fun onRoomEvent(event: RoomEvent) {
        if (ended || closing) {
            return
        }
        when (event) {
            is RoomEvent.TrackSubscribed -> {
                val remoteTrack = event.track
                if (remoteTrack is VideoTrack) {
                    _remoteVideo.value = remoteTrack
                }
            }
            is RoomEvent.TrackUnsubscribed -> {
                if (event.track is VideoTrack) {
                    _remoteVideo.value = null
                }
            }
            is RoomEvent.TrackPublished -> {
                val localTrack = event.publication.track
                if (event.participant is LocalParticipant && localTrack is VideoTrack) {
                    _localVideo.value = localTrack
                }
            }
            is RoomEvent.TrackUnpublished -> {
                if (event.participant is LocalParticipant) {
                    _localVideo.value = null
                }
            }
            is RoomEvent.Reconnecting -> _reconnecting.value = true
            is RoomEvent.Reconnected -> _reconnecting.value = false
            is RoomEvent.ParticipantDisconnected -> endByRemote()
            is RoomEvent.Disconnected -> endByRemote()
            else -> Unit
        }
    }

    private fun endByRemote() {
        if (ended || closing || endingRemote) {
            return
        }
        endingRemote = true
        releaseRoom()
        val id = callId
        viewModelScope.launch {
            if (id != null && accepted) {
                endCallQuietly(id)
            }
            finish(CallUiState.Ended(CallEndReason.PEER_HUNG_UP))
        }
    }

    private fun finish(target: CallUiState) {
        if (ended) {
            return
        }
        ended = true
        closing = true
        pollJob?.cancel()
        startJob?.cancel()
        acceptJob?.cancel()
        connectJob?.cancel()
        callId?.let { coordinator.clearIncoming(it) }
        _state.value = target
        releaseRoom()
    }

    private fun releaseRoom() {
        roomJob?.cancel()
        roomJob = null
        val current = _room.value
        _room.value = null
        if (current != null) {
            try {
                current.release()
            } catch (_: Exception) {
                // 房间已断开时忽略释放异常。
            }
        }
        _localVideo.value = null
        _remoteVideo.value = null
        _reconnecting.value = false
    }

    override fun onCleared() {
        signalJob?.cancel()
        pollJob?.cancel()
        startJob?.cancel()
        acceptJob?.cancel()
        connectJob?.cancel()
        releaseRoom()
        super.onCleared()
    }

    companion object {
        const val ROLE_CALLER = "caller"
        const val ROLE_CALLEE = "callee"
        private const val RING_POLL_INTERVAL_MILLIS = 2_000L
        private const val VIDEO_MAX_BITRATE = 2_500_000
        private const val VIDEO_MAX_FPS = 30

        fun factory(
            application: Application,
            container: AppContainer,
            role: String,
            initialCallId: String?,
            conversationId: String?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CallViewModel(
                    application = application,
                    role = role,
                    initialCallId = initialCallId,
                    conversationId = conversationId,
                    repository = container.callRepository,
                    coordinator = container.callCoordinator,
                )
            }
        }
    }
}
