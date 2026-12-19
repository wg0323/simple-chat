package com.simplechat.app.feature.chats

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.ChatRepository
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.ConversationStore
import com.simplechat.app.data.LocalMessageStore
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.data.SyncManager
import com.simplechat.app.data.toUserMessage
import com.simplechat.app.data.media.MediaRepository
import com.simplechat.app.data.media.RecordedVoice
import com.simplechat.app.data.media.VoicePlayer
import com.simplechat.app.data.media.VoiceRecorder
import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.data.model.MediaDto
import com.simplechat.app.data.model.MessageContent
import com.simplechat.app.data.model.MessageContentParser
import com.simplechat.app.data.model.MessageDto
import com.simplechat.app.data.model.MessageImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID

enum class MessageStatus { Sent, Sending, Failed }

sealed interface ChatContentUi {
    data class Text(val text: String) : ChatContentUi
    data class Images(val images: List<ChatImageUi>, val text: String?) : ChatContentUi
    data class Voice(val fileId: String?, val localFile: File?, val durationMs: Int) : ChatContentUi
    data class System(val text: String) : ChatContentUi
    data object Unsupported : ChatContentUi
}

data class ChatImageUi(
    val fileId: String? = null,
    val localFile: File? = null,
    val localUri: Uri? = null,
    val width: Int = 0,
    val height: Int = 0,
)

data class ChatMessageUi(
    val id: String,
    val seq: String?,
    val content: ChatContentUi,
    val mine: Boolean,
    val showTime: Boolean,
    val showHeader: Boolean = false,
    val system: Boolean,
    val status: MessageStatus,
    val senderName: String? = null,
    val clientMsgId: String? = null,
    val timestamp: LocalDateTime? = null,
)

sealed interface ChatUiState {
    data object Loading : ChatUiState
    data class Error(val message: String) : ChatUiState
    data class Ready(
        val messages: List<ChatMessageUi>,
        val loadingOlder: Boolean = false,
    ) : ChatUiState
}

sealed interface RecordingUiState {
    data object Idle : RecordingUiState
    data class Recording(val elapsedMs: Long, val cancelArmed: Boolean) : RecordingUiState
}

class ChatViewModel(
    private val conversationId: String,
    private val isGroup: Boolean,
    private val myUserId: String,
    private val repository: ChatRepository,
    private val mediaRepository: MediaRepository,
    private val voiceRecorder: VoiceRecorder,
    private val voicePlayer: VoicePlayer,
    private val socket: ChatSocket,
    private val syncManager: SyncManager,
    private val messageStore: LocalMessageStore,
    private val conversationStore: ConversationStore,
    private val mediaUrl: (String) -> String,
) : ViewModel() {

    private val _state = MutableStateFlow<ChatUiState>(ChatUiState.Loading)
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private val _recording = MutableStateFlow<RecordingUiState>(RecordingUiState.Idle)
    val recording: StateFlow<RecordingUiState> = _recording.asStateFlow()

    val playingVoiceId: StateFlow<String?> = voicePlayer.playingId

    private val _uiMessages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<Int> = _uiMessages.asSharedFlow()

    private var memberNames: Map<String, String> = emptyMap()
    private var recordTicker: Job? = null

    init {
        viewModelScope.launch { conversationStore.markRead(conversationId) }
        load()
        viewModelScope.launch {
            socket.events.collect { event ->
                if (event is SocketEvent.MessageNew && event.conversationId == conversationId) {
                    onIncoming(event.message)
                }
            }
        }
        viewModelScope.launch {
            syncManager.synced.collect { batch ->
                if (batch.conversationId == conversationId) {
                    applySynced(batch.messages)
                }
            }
        }
    }

    fun retry() {
        _state.value = ChatUiState.Loading
        load()
    }

    fun loadOlder() {
        val current = _state.value as? ChatUiState.Ready ?: return
        if (current.loadingOlder) {
            return
        }
        val firstSeq = current.messages.firstOrNull { !it.system }?.seq?.toLongOrNull() ?: return
        if (firstSeq <= 1L) {
            return
        }
        _state.value = current.copy(loadingOlder = true)
        viewModelScope.launch {
            try {
                val older = repository.messages(conversationId, beforeSeq = firstSeq.toString())
                messageStore.merge(conversationId, older)
                val ready = _state.value as? ChatUiState.Ready ?: return@launch
                val merged = older.map { it.toUi() } + ready.messages
                _state.value = ready.copy(messages = groupTimes(merged), loadingOlder = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val ready = _state.value as? ChatUiState.Ready ?: return@launch
                _state.value = ready.copy(loadingOlder = false)
            }
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return
        }
        val current = _state.value as? ChatUiState.Ready ?: return
        val clientMsgId = "c-" + UUID.randomUUID()
        val now = LocalDateTime.now()
        val temp = ChatMessageUi(
            id = "tmp-" + UUID.randomUUID(),
            seq = null,
            content = ChatContentUi.Text(trimmed),
            mine = true,
            showTime = true,
            system = false,
            status = MessageStatus.Sending,
            clientMsgId = clientMsgId,
            timestamp = now,
        )
        _state.value = current.copy(messages = groupTimes(current.messages + temp))
        viewModelScope.launch {
            try {
                val sent = repository.sendText(conversationId, trimmed, clientMsgId)
                messageStore.merge(conversationId, listOf(sent))
                mergeMessage(sent.toUi(showTime = true), clientMsgId)
                sent.seq?.toLongOrNull()?.let { markRead(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markFailed(temp.id)
            }
        }
    }

    fun sendImages(uris: List<Uri>, text: String?) {
        if (uris.isEmpty()) {
            return
        }
        val current = _state.value as? ChatUiState.Ready ?: return
        val selected = uris.take(MAX_IMAGES)
        val caption = text?.trim()?.takeIf { it.isNotBlank() }
        val clientMsgId = "c-" + UUID.randomUUID()
        val tempId = "tmp-" + UUID.randomUUID()
        val now = LocalDateTime.now()
        val items = selected.map { ChatImageUi(localUri = it) }.toMutableList()
        val temp = ChatMessageUi(
            id = tempId,
            seq = null,
            content = ChatContentUi.Images(items.toList(), caption),
            mine = true,
            showTime = true,
            system = false,
            status = MessageStatus.Sending,
            clientMsgId = clientMsgId,
            timestamp = now,
        )
        _state.value = current.copy(messages = groupTimes(current.messages + temp))
        viewModelScope.launch {
            try {
                val uploaded = ArrayList<MessageImage>(selected.size)
                selected.forEachIndexed { index, uri ->
                    val prepared = mediaRepository.prepareImage(uri)
                        ?: throw ApiException("图片读取失败")
                    items[index] = items[index].copy(
                        localFile = prepared.file,
                        width = prepared.width,
                        height = prepared.height,
                    )
                    updateTempContent(tempId, ChatContentUi.Images(items.toList(), caption))
                    val media = mediaRepository.uploadImage(prepared)
                    val fileId = media.requireFileId()
                    uploaded += MessageImage(fileId = fileId, width = prepared.width, height = prepared.height)
                    items[index] = items[index].copy(fileId = fileId)
                    updateTempContent(tempId, ChatContentUi.Images(items.toList(), caption))
                }
                val sent = repository.sendImages(conversationId, uploaded, caption, clientMsgId)
                messageStore.merge(conversationId, listOf(sent))
                mergeMessage(sent.toUi(showTime = true), clientMsgId)
                sent.seq?.toLongOrNull()?.let { markRead(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markFailed(tempId)
            }
        }
    }

    fun startRecording(): Boolean {
        if (_recording.value is RecordingUiState.Recording) {
            return false
        }
        if (!voiceRecorder.start()) {
            _uiMessages.tryEmit(R.string.record_failed)
            return false
        }
        _recording.value = RecordingUiState.Recording(elapsedMs = 0L, cancelArmed = false)
        recordTicker?.cancel()
        recordTicker = viewModelScope.launch {
            while (isActive) {
                delay(RECORD_TICK_MS)
                val current = _recording.value as? RecordingUiState.Recording ?: break
                val next = current.elapsedMs + RECORD_TICK_MS
                if (next >= VoiceRecorder.MAX_DURATION_MS) {
                    stopRecording(cancel = false)
                    break
                }
                _recording.value = current.copy(elapsedMs = next)
            }
        }
        return true
    }

    fun updateRecordCancel(armed: Boolean) {
        val current = _recording.value as? RecordingUiState.Recording ?: return
        _recording.value = current.copy(cancelArmed = armed)
    }

    fun stopRecording(cancel: Boolean) {
        recordTicker?.cancel()
        recordTicker = null
        val active = _recording.value is RecordingUiState.Recording
        _recording.value = RecordingUiState.Idle
        if (!active) {
            if (cancel) {
                voiceRecorder.cancel()
            }
            return
        }
        if (cancel) {
            voiceRecorder.cancel()
            return
        }
        val recorded = voiceRecorder.stop()
        if (recorded == null) {
            _uiMessages.tryEmit(R.string.record_failed)
            return
        }
        if (recorded.durationMs < MIN_RECORD_MS) {
            recorded.file.delete()
            _uiMessages.tryEmit(R.string.recording_too_short)
            return
        }
        sendRecordedVoice(recorded)
    }

    fun toggleVoice(messageId: String, fileId: String?) {
        if (fileId.isNullOrBlank()) {
            return
        }
        viewModelScope.launch {
            voicePlayer.toggle(messageId, mediaUrl(fileId))
        }
    }

    private fun sendRecordedVoice(recorded: RecordedVoice) {
        val current = _state.value as? ChatUiState.Ready ?: return
        val clientMsgId = "c-" + UUID.randomUUID()
        val tempId = "tmp-" + UUID.randomUUID()
        val now = LocalDateTime.now()
        val temp = ChatMessageUi(
            id = tempId,
            seq = null,
            content = ChatContentUi.Voice(
                fileId = null,
                localFile = recorded.file,
                durationMs = recorded.durationMs.toInt(),
            ),
            mine = true,
            showTime = true,
            system = false,
            status = MessageStatus.Sending,
            clientMsgId = clientMsgId,
            timestamp = now,
        )
        _state.value = current.copy(messages = groupTimes(current.messages + temp))
        viewModelScope.launch {
            try {
                val media = mediaRepository.uploadVoice(recorded.file)
                val fileId = media.requireFileId()
                val sent = repository.sendVoice(
                    conversationId = conversationId,
                    fileId = fileId,
                    durationMs = recorded.durationMs.toInt(),
                    clientMsgId = clientMsgId,
                )
                messageStore.merge(conversationId, listOf(sent))
                mergeMessage(sent.toUi(showTime = true), clientMsgId)
                sent.seq?.toLongOrNull()?.let { markRead(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markFailed(tempId)
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                if (isGroup) {
                    loadMemberNames()
                }
                val history = repository.messages(conversationId)
                messageStore.mergeHistory(conversationId, history)
                val messages = messageStore.messages(conversationId).map { it.toUi() }
                _state.value = ChatUiState.Ready(groupTimes(messages))
                messages.mapNotNull { it.seq?.toLongOrNull() }.maxOrNull()?.let { markRead(it) }
                val historyMaxSeq = history.mapNotNull { it.seq?.toLongOrNull() }.maxOrNull()
                val syncedSeq = messageStore.syncedSeq(conversationId)
                if (historyMaxSeq != null && syncedSeq != null && syncedSeq < historyMaxSeq) {
                    viewModelScope.launch {
                        syncManager.syncConversation(conversationId)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ChatUiState.Error(e.toUserMessage("加载消息失败"))
            }
        }
    }

    private fun onIncoming(message: MessageDto) {
        messageStore.merge(conversationId, listOf(message))
        val current = _state.value as? ChatUiState.Ready ?: return
        val id = message.id ?: return
        if (current.messages.any { it.id == id }) {
            return
        }
        val ui = message.toUi(showTime = true)
        mergeMessage(ui, message.clientMsgId)
        message.seq?.toLongOrNull()?.let { markRead(it) }
    }

    private fun applySynced(messages: List<MessageDto>) {
        if (messages.isEmpty()) {
            return
        }
        val state = _state.value as? ChatUiState.Ready ?: return
        val incoming = messages.map { it.toUi(showTime = true) }
        val incomingIds = incoming.map { it.id }.toSet()
        val incomingClientIds = messages.mapNotNull { it.clientMsgId }.toSet()
        var merged = state.messages
        if (incomingClientIds.isNotEmpty()) {
            merged = merged.filterNot { it.id.startsWith("tmp-") && it.clientMsgId in incomingClientIds }
        }
        merged = merged.filterNot { it.id in incomingIds } + incoming
        val sorted = merged
            .distinctBy { it.id }
            .sortedWith(compareBy<ChatMessageUi> { it.seq?.toLongOrNull() ?: Long.MAX_VALUE })
        _state.value = state.copy(messages = groupTimes(sorted))
        messages.mapNotNull { it.seq?.toLongOrNull() }.maxOrNull()?.let { markRead(it) }
    }

    private fun markRead(seq: Long) {
        viewModelScope.launch {
            conversationStore.markRead(conversationId, seq.toString())
            try {
                repository.markRead(conversationId, seq)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 已读上报失败不影响消息展示。
            }
        }
    }

    private fun updateTempContent(tempId: String, content: ChatContentUi) {
        _state.update { state ->
            if (state is ChatUiState.Ready) {
                state.copy(messages = state.messages.map {
                    if (it.id == tempId) it.copy(content = content) else it
                })
            } else {
                state
            }
        }
    }

    private fun mergeMessage(incoming: ChatMessageUi, clientMsgId: String?) {
        _state.update { state ->
            if (state !is ChatUiState.Ready) {
                return@update state
            }
            var messages = state.messages
            if (clientMsgId != null) {
                val tempIds = messages
                    .filter { it.id.startsWith("tmp-") && it.clientMsgId == clientMsgId }
                    .map { it.id }
                    .toSet()
                if (tempIds.isNotEmpty()) {
                    messages = messages.filterNot { it.id in tempIds }
                }
            }
            messages = if (messages.any { it.id == incoming.id }) {
                messages.map { if (it.id == incoming.id) incoming else it }
            } else {
                messages + incoming
            }
            state.copy(messages = groupTimes(messages.distinctBy { it.id }))
        }
    }

    private fun markFailed(tempId: String) {
        _state.update { state ->
            if (state is ChatUiState.Ready) {
                state.copy(messages = state.messages.map {
                    if (it.id == tempId) it.copy(status = MessageStatus.Failed) else it
                })
            } else {
                state
            }
        }
    }

    private fun groupTimes(messages: List<ChatMessageUi>): List<ChatMessageUi> {
        val unique = messages.distinctBy { it.id }
        return unique.mapIndexed { index, message ->
            val next = unique.getOrNull(index + 1)
            val previous = unique.getOrNull(index - 1)
            val gapFromPrevious = if (previous?.timestamp != null && message.timestamp != null) {
                Duration.between(previous.timestamp, message.timestamp).toMinutes()
            } else {
                0L
            }
            val showTime = ChatTimeFormat.shouldShowMarker(message.timestamp, next?.timestamp)
            val showHeader = previous == null || senderKey(previous) != senderKey(message) ||
                gapFromPrevious >= ChatTimeFormat.MARKER_GAP_MINUTES
            message.copy(showTime = showTime, showHeader = showHeader)
        }
    }

    private fun senderKey(message: ChatMessageUi): String = when {
        message.system -> "system"
        message.mine -> "me"
        else -> "peer"
    }

    private suspend fun loadMemberNames() {
        try {
            memberNames = repository.friends().associate { friend ->
                friend.userId.orEmpty() to displayName(friend)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 好友列表拉取失败时退回“成员”，不影响消息展示。
        }
    }

    private fun displayName(friend: FriendDto): String =
        friend.remark?.takeIf { it.isNotBlank() }
            ?: friend.nickname?.takeIf { it.isNotBlank() }
            ?: friend.username.orEmpty()

    private fun MessageDto.toUi(showTime: Boolean = false): ChatMessageUi {
        val parsed = MessageContentParser.parse(type, content)
        val system = parsed is MessageContent.System
        val uiContent = when (parsed) {
            is MessageContent.Text -> ChatContentUi.Text(parsed.text)
            is MessageContent.Images -> ChatContentUi.Images(
                images = parsed.images.map { ChatImageUi(fileId = it.fileId, width = it.width, height = it.height) },
                text = parsed.text,
            )
            is MessageContent.Voice -> ChatContentUi.Voice(
                fileId = parsed.fileId,
                localFile = null,
                durationMs = parsed.durationMs,
            )
            is MessageContent.System -> ChatContentUi.System(parsed.text)
            MessageContent.Unknown -> ChatContentUi.Unsupported
        }
        return ChatMessageUi(
            id = id.orEmpty(),
            seq = seq,
            content = uiContent,
            mine = senderId == myUserId,
            showTime = showTime || system,
            system = system,
            status = MessageStatus.Sent,
            senderName = if (isGroup && !system && senderId != myUserId) {
                memberNames[senderId]
            } else {
                null
            },
            timestamp = parseTime(createTime),
        )
    }

    private fun parseTime(raw: String?): LocalDateTime? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return try {
            LocalDateTime.parse(raw, FULL_TIME)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun MediaDto.requireFileId(): String =
        id ?: throw ApiException("上传响应缺少文件 ID")

    override fun onCleared() {
        recordTicker?.cancel()
        voiceRecorder.cancel()
        voicePlayer.stop()
        super.onCleared()
    }

    companion object {
        private const val MAX_IMAGES = 9
        private const val MIN_RECORD_MS = 600L
        private const val RECORD_TICK_MS = 100L
        private val FULL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        fun factory(
            container: AppContainer,
            conversationId: String,
            isGroup: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ChatViewModel(
                    conversationId = conversationId,
                    isGroup = isGroup,
                    myUserId = container.sessionStore.current?.userId.orEmpty(),
                    repository = container.chatRepository,
                    mediaRepository = container.mediaRepository,
                    voiceRecorder = container.voiceRecorder,
                    voicePlayer = container.voicePlayer,
                    socket = container.chatSocket,
                    syncManager = container.syncManager,
                    messageStore = container.localMessageStore,
                    conversationStore = container.conversationStore,
                    mediaUrl = container::mediaUrl,
                )
            }
        }
    }
}
