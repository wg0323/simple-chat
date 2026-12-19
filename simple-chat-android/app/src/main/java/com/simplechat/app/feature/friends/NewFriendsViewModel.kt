package com.simplechat.app.feature.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.FriendRepository
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.data.toUserMessage
import com.simplechat.app.data.model.FriendRequestDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface NewFriendsUiState {
    data object Loading : NewFriendsUiState
    data class Error(val message: String) : NewFriendsUiState
    data class Ready(
        val type: String,
        val requests: List<FriendRequestDto>,
        val processingId: String? = null,
    ) : NewFriendsUiState
}

class NewFriendsViewModel(
    private val repository: FriendRepository,
    private val chatSocket: ChatSocket,
) : ViewModel() {

    private val _state = MutableStateFlow<NewFriendsUiState>(NewFriendsUiState.Loading)
    val state: StateFlow<NewFriendsUiState> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var currentType = TYPE_INCOMING

    init {
        load()
        viewModelScope.launch {
            chatSocket.events.collect { event ->
                if (event is SocketEvent.FriendRequest) {
                    load(keepContent = true)
                }
            }
        }
    }

    fun switchType(type: String) {
        if (type == currentType) {
            return
        }
        currentType = type
        load()
    }

    fun retry() = load()

    fun accept(requestId: String) = handle(requestId, ACCEPT_SUCCESS_MESSAGE) {
        repository.accept(requestId)
    }

    fun reject(requestId: String) = handle(requestId, REJECT_SUCCESS_MESSAGE) {
        repository.reject(requestId)
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun handle(requestId: String, successMessage: String, action: suspend () -> Unit) {
        val current = _state.value as? NewFriendsUiState.Ready ?: return
        if (current.processingId != null) {
            return
        }
        _state.value = current.copy(processingId = requestId)
        viewModelScope.launch {
            try {
                action()
                _message.value = successMessage
                load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (currentType == current.type) {
                    _state.value = current
                }
                _message.value = e.toUserMessage(ACTION_FAILED_MESSAGE)
            }
        }
    }

    private fun load(keepContent: Boolean = false) {
        val previous = _state.value as? NewFriendsUiState.Ready
        if (!keepContent) {
            _state.value = NewFriendsUiState.Loading
        }
        val type = currentType
        viewModelScope.launch {
            try {
                val requests = repository.requests(type)
                if (currentType == type) {
                    _state.value = NewFriendsUiState.Ready(type, requests)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (currentType == type && (!keepContent || previous == null)) {
                    _state.value = NewFriendsUiState.Error(e.toUserMessage(LOAD_FAILED_MESSAGE))
                }
            }
        }
    }

    companion object {
        const val TYPE_INCOMING = "incoming"
        const val TYPE_OUTGOING = "outgoing"
        private const val ACCEPT_SUCCESS_MESSAGE = "已添加为好友"
        private const val REJECT_SUCCESS_MESSAGE = "已拒绝好友申请"
        private const val ACTION_FAILED_MESSAGE = "操作失败，请重试"
        private const val LOAD_FAILED_MESSAGE = "加载失败，请重试"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { NewFriendsViewModel(container.friendRepository, container.chatSocket) }
        }
    }
}
