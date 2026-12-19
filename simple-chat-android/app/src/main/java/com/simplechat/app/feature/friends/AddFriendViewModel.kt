package com.simplechat.app.feature.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.FriendRepository
import com.simplechat.app.data.toUserMessage
import com.simplechat.app.data.model.UserDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AddFriendUiState {
    data object Idle : AddFriendUiState
    data object Loading : AddFriendUiState
    data class Ready(val users: List<UserDto>) : AddFriendUiState
    data class Error(val message: String) : AddFriendUiState
}

class AddFriendViewModel(private val repository: FriendRepository) : ViewModel() {

    private val _state = MutableStateFlow<AddFriendUiState>(AddFriendUiState.Idle)
    val state: StateFlow<AddFriendUiState> = _state.asStateFlow()

    fun search(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            _state.value = AddFriendUiState.Error(EMPTY_KEYWORD_MESSAGE)
            return
        }
        viewModelScope.launch {
            _state.value = AddFriendUiState.Loading
            try {
                _state.value = AddFriendUiState.Ready(repository.searchUsers(trimmed))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = AddFriendUiState.Error(e.toUserMessage(SEARCH_FAILED_MESSAGE))
            }
        }
    }

    companion object {
        private const val EMPTY_KEYWORD_MESSAGE = "请输入用户名或手机号"
        private const val SEARCH_FAILED_MESSAGE = "搜索失败，请重试"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { AddFriendViewModel(container.friendRepository) }
        }
    }
}
