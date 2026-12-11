package com.simplechat.app.feature.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.ChatRepository
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.data.model.MessageDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID

enum class MessageStatus { Sent, Sending, Failed }

data class ChatMessageUi(
    val id: String,
    val seq: String?,
    val text: String,
    val mine: Boolean,
    val timeLabel: String,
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

class ChatViewModel(
    private val conversationId: String,
    private val isGroup: Boolean,
    private val myUserId: String,
    private val repository: ChatRepository,
    private val socket: ChatSocket,
) : ViewModel() {

    private val _state = MutableStateFlow<ChatUiState>(ChatUiState.Loading)
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var memberNames: Map<String, String> = emptyMap()

    init {
        load()
        viewModelScope.launch {
            socket.events.collect { event ->
                if (event is SocketEvent.MessageNew && event.conversationId == conversationId) {
                    onIncoming(event.message)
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
        val temp = ChatMessageUi(
            id = "tmp-" + UUID.randomUUID(),
            seq = null,
            text = trimmed,
            mine = true,
            timeLabel = LocalDateTime.now().format(TIME_LABEL),
            showTime = true,
            system = false,
            status = MessageStatus.Sending,
            clientMsgId = clientMsgId,
        )
        _state.value = current.copy(messages = groupTimes(current.messages + temp))
        viewModelScope.launch {
            try {
                val sent = repository.sendText(conversationId, trimmed, clientMsgId)
                mergeMessage(sent.toUi(showTime = true), clientMsgId)
                sent.seq?.toLongOrNull()?.let { markRead(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markFailed(temp.id)
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                if (isGroup) {
                    loadMemberNames()
                }
                val messages = repository.messages(conversationId).map { it.toUi() }
                _state.value = ChatUiState.Ready(groupTimes(messages))
                (messages.lastOrNull { !it.system }?.seq)?.toLongOrNull()?.let { markRead(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ChatUiState.Error(e.message ?: "Failed to load messages")
            }
        }
    }

    private fun onIncoming(message: MessageDto) {
        val current = _state.value as? ChatUiState.Ready ?: return
        val id = message.id ?: return
        if (current.messages.any { it.id == id }) {
            return
        }
        val ui = message.toUi(showTime = true)
        mergeMessage(ui, message.clientMsgId)
        message.seq?.toLongOrNull()?.let { markRead(it) }
    }

    private fun markRead(seq: Long) {
        viewModelScope.launch {
            try {
                repository.markRead(conversationId, seq)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 已读上报失败不影响消息展示。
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
            val sameSender = next != null && senderKey(next) == senderKey(message)
            val gapToNext = if (next?.timestamp != null && message.timestamp != null) {
                Duration.between(message.timestamp, next.timestamp).toMinutes()
            } else {
                0L
            }
            val gapFromPrevious = if (previous?.timestamp != null && message.timestamp != null) {
                Duration.between(previous.timestamp, message.timestamp).toMinutes()
            } else {
                0L
            }
            val showTime = next == null || !sameSender || gapToNext >= TIME_GROUP_MINUTES
            val showHeader = previous == null || senderKey(previous) != senderKey(message) ||
                gapFromPrevious >= TIME_GROUP_MINUTES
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
            // 好友列表拉取失败时退回 “Member”，不影响消息展示。
        }
    }

    private fun displayName(friend: FriendDto): String =
        friend.remark?.takeIf { it.isNotBlank() }
            ?: friend.nickname?.takeIf { it.isNotBlank() }
            ?: friend.username.orEmpty()

    private fun MessageDto.toUi(showTime: Boolean = false): ChatMessageUi {
        val system = type == 4
        val textContent = when (type) {
            1, 4 -> extractText(content)
            else -> null
        }
        return ChatMessageUi(
            id = id.orEmpty(),
            seq = seq,
            text = textContent ?: if (type == 2) "[Photo]" else if (type == 3) "[Voice]" else "",
            mine = senderId == myUserId,
            timeLabel = formatTime(createTime),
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

    private fun extractText(raw: String?): String? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return try {
            JSONObject(raw).optString("text").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatTime(raw: String?): String {
        val parsed = parseTime(raw) ?: return ""
        return parsed.format(TIME_LABEL)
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

    companion object {
        private const val TIME_GROUP_MINUTES = 3L
        private val FULL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        private val TIME_LABEL = DateTimeFormatter.ofPattern("HH:mm")

        fun factory(
            container: AppContainer,
            conversationId: String,
            conversationTitle: String,
            isGroup: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ChatViewModel(
                    conversationId = conversationId,
                    isGroup = isGroup,
                    myUserId = container.sessionStore.current?.userId.orEmpty(),
                    repository = container.chatRepository,
                    socket = container.chatSocket,
                )
            }
        }
    }
}
