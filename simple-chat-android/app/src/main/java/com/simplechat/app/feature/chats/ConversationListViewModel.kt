package com.simplechat.app.feature.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.ChatRepository
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.ConversationStore
import com.simplechat.app.data.ConversationTitleCache
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.data.SocketState
import com.simplechat.app.data.toUserMessage
import com.simplechat.app.data.model.ConversationDto
import com.simplechat.app.data.model.MessageContent
import com.simplechat.app.data.model.MessageContentParser
import com.simplechat.app.data.model.MessageDto
import com.simplechat.app.ui.components.AvatarCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

sealed interface ConversationPreview {
    data class Text(val value: String) : ConversationPreview
    data object Photo : ConversationPreview
    data object Voice : ConversationPreview
    data object Unknown : ConversationPreview
}

data class ConversationItemUi(
    val id: String,
    val title: String,
    val preview: ConversationPreview,
    val timeLabel: String,
    val unread: Int,
    val avatarRes: Int,
    val online: Boolean,
    val isGroup: Boolean = false,
)

sealed interface ConversationListUiState {
    data object Loading : ConversationListUiState
    data class Error(val message: String) : ConversationListUiState
    data class Ready(
        val items: List<ConversationItemUi>,
        val socketConnected: Boolean,
    ) : ConversationListUiState
}

class ConversationListViewModel(
    private val repository: ChatRepository,
    private val socket: ChatSocket,
    private val conversationCache: ConversationTitleCache,
    private val conversationStore: ConversationStore,
) : ViewModel() {

    private val _state = MutableStateFlow<ConversationListUiState>(ConversationListUiState.Loading)
    val state: StateFlow<ConversationListUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var socketConnected = false
    private var initialLoadDone = false

    init {
        viewModelScope.launch {
            conversationStore.conversations.collect { conversations ->
                when {
                    conversations.isNotEmpty() -> render(conversations)
                    _state.value is ConversationListUiState.Ready -> render(emptyList())
                }
            }
        }
        refresh()
        viewModelScope.launch {
            socket.events.collect { event ->
                if (event is SocketEvent.MessageNew ||
                    event is SocketEvent.ConversationChanged ||
                    event is SocketEvent.Ready
                ) {
                    refreshSilently()
                }
            }
        }
        viewModelScope.launch {
            socket.state.collect { newState ->
                socketConnected = newState is SocketState.Connected
                val current = _state.value
                if (current is ConversationListUiState.Ready) {
                    _state.value = current.copy(socketConnected = socketConnected)
                }
            }
        }
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            load(showLoading = _state.value !is ConversationListUiState.Ready)
        }
    }

    fun onResume() {
        if (initialLoadDone && _state.value is ConversationListUiState.Ready) {
            refreshSilently()
        }
    }

    private fun refreshSilently() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(showLoading = false) }
    }

    private suspend fun load(showLoading: Boolean) {
        if (showLoading) {
            _state.value = ConversationListUiState.Loading
        }
        conversationStore.load()
        val cached = conversationStore.conversations.value
        if (cached.isNotEmpty() && (showLoading || _state.value is ConversationListUiState.Loading)) {
            render(cached)
        }
        try {
            val conversations = repository.conversations()
            conversationStore.replace(conversations)
            render(conversationStore.conversations.value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_state.value !is ConversationListUiState.Ready) {
                _state.value = ConversationListUiState.Error(e.toUserMessage("加载会话失败"))
            }
        }
        initialLoadDone = true
    }

    private fun render(conversations: List<ConversationDto>) {
        conversationCache.update(conversations)
        _state.value = ConversationListUiState.Ready(
            items = conversations.map { it.toUi() },
            socketConnected = socketConnected,
        )
    }

    private fun ConversationDto.toUi(): ConversationItemUi {
        val isGroup = type == 2
        return ConversationItemUi(
            id = id.orEmpty(),
            title = title?.takeIf { it.isNotBlank() } ?: "简易聊天",
            preview = previewOf(lastMessage),
            timeLabel = relativeTime(lastMessageTime),
            unread = unread,
            avatarRes = AvatarCatalog.forTitle(title, isGroup),
            online = !isGroup,
            isGroup = isGroup,
        )
    }

    private fun previewOf(message: MessageDto?): ConversationPreview {
        if (message == null) {
            return ConversationPreview.Unknown
        }
        return when (message.type) {
            1, 4 -> ConversationPreview.Text(extractText(message.content).orEmpty())
            2 -> {
                val content = MessageContentParser.parse(message.type, message.content)
                val caption = (content as? MessageContent.Images)?.text
                if (caption.isNullOrBlank()) {
                    ConversationPreview.Photo
                } else {
                    ConversationPreview.Text(caption)
                }
            }
            3 -> ConversationPreview.Voice
            else -> ConversationPreview.Unknown
        }
    }

    private fun extractText(content: String?): String? {
        if (content.isNullOrBlank()) {
            return null
        }
        return try {
            JSONObject(content).optString("text").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun relativeTime(raw: String?): String {
        if (raw.isNullOrBlank()) {
            return ""
        }
        val time = try {
            LocalDateTime.parse(raw, TIME_FORMAT)
        } catch (_: DateTimeParseException) {
            return ""
        }
        val minutes = Duration.between(time, LocalDateTime.now()).toMinutes().coerceAtLeast(0)
        return when {
            minutes < 60 -> "${minutes.coerceAtLeast(1)}分钟"
            minutes < 24 * 60 -> "${minutes / 60}小时"
            minutes < 48 * 60 -> "1天"
            else -> time.format(MONTH_DAY_FORMAT)
        }
    }

    companion object {
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        private val MONTH_DAY_FORMAT = DateTimeFormatter.ofPattern("MM/dd")

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ConversationListViewModel(
                    repository = container.chatRepository,
                    socket = container.chatSocket,
                    conversationCache = container.conversationCache,
                    conversationStore = container.conversationStore,
                )
            }
        }
    }
}
