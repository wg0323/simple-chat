package com.simplechat.app.feature.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.FriendRepository
import com.simplechat.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FriendRelationUi {
    NONE,
    REQUESTED,
    INCOMING,
    FRIEND,
    SELF,
}

sealed interface UserProfileUiState {
    data object Loading : UserProfileUiState
    data class Error(val message: String) : UserProfileUiState
    data class Ready(
        val userId: String,
        val nickname: String,
        val username: String,
        val signature: String,
        val relation: FriendRelationUi,
        val pendingRequestId: String? = null,
        val submitting: Boolean = false,
    ) : UserProfileUiState
}

class UserProfileViewModel(
    private val userId: String,
    private val initialRelation: String?,
    initialRequestId: String?,
    private val repository: FriendRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UserProfileUiState>(UserProfileUiState.Loading)
    val state: StateFlow<UserProfileUiState> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val initialPendingRequestId: String? = initialRequestId?.takeIf { it.isNotBlank() }

    init {
        load()
    }

    fun retry() = load()

    fun submit() {
        val current = _state.value as? UserProfileUiState.Ready ?: return
        if (current.submitting) {
            return
        }
        when (current.relation) {
            FriendRelationUi.NONE -> sendRequest(current)
            FriendRelationUi.INCOMING -> acceptRequest(current)
            else -> Unit
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun sendRequest(current: UserProfileUiState.Ready) {
        _state.value = current.copy(submitting = true)
        viewModelScope.launch {
            try {
                repository.sendRequest(userId, null)
                _state.value = current.copy(
                    relation = FriendRelationUi.REQUESTED,
                    submitting = false,
                )
                _message.value = ADD_SUCCESS_MESSAGE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = current.copy(submitting = false)
                _message.value = e.toUserMessage(ACTION_FAILED_MESSAGE)
            }
        }
    }

    private fun acceptRequest(current: UserProfileUiState.Ready) {
        val requestId = current.pendingRequestId ?: initialPendingRequestId ?: return
        _state.value = current.copy(submitting = true)
        viewModelScope.launch {
            try {
                repository.accept(requestId)
                _state.value = current.copy(
                    relation = FriendRelationUi.FRIEND,
                    submitting = false,
                )
                _message.value = ACCEPT_SUCCESS_MESSAGE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = current.copy(submitting = false)
                _message.value = e.toUserMessage(ACTION_FAILED_MESSAGE)
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.value = UserProfileUiState.Loading
            try {
                val user = repository.userProfile(userId)
                val relation = user.relation?.takeIf { it.isNotBlank() } ?: initialRelation
                val requestId = user.pendingRequestId?.takeIf { it.isNotBlank() } ?: initialPendingRequestId
                _state.value = UserProfileUiState.Ready(
                    userId = userId,
                    nickname = user.nickname.orEmpty(),
                    username = user.username.orEmpty(),
                    signature = user.signature.orEmpty(),
                    relation = parseRelation(relation),
                    pendingRequestId = requestId,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UserProfileUiState.Error(e.toUserMessage(LOAD_FAILED_MESSAGE))
            }
        }
    }

    private fun parseRelation(value: String?): FriendRelationUi = when (value?.uppercase()) {
        "SELF" -> FriendRelationUi.SELF
        "FRIEND" -> FriendRelationUi.FRIEND
        "REQUESTED" -> FriendRelationUi.REQUESTED
        "INCOMING" -> FriendRelationUi.INCOMING
        else -> FriendRelationUi.NONE
    }

    companion object {
        private const val ADD_SUCCESS_MESSAGE = "好友申请已发送"
        private const val ACCEPT_SUCCESS_MESSAGE = "已添加为好友"
        private const val ACTION_FAILED_MESSAGE = "操作失败，请重试"
        private const val LOAD_FAILED_MESSAGE = "加载用户资料失败"

        fun factory(
            container: AppContainer,
            userId: String,
            initialRelation: String?,
            initialRequestId: String?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                UserProfileViewModel(
                    userId = userId,
                    initialRelation = initialRelation,
                    initialRequestId = initialRequestId,
                    repository = container.friendRepository,
                )
            }
        }
    }
}
