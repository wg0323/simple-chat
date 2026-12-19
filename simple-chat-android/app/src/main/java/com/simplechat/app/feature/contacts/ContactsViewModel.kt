package com.simplechat.app.feature.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.ChatRepository
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ContactsUiState {
    data object Loading : ContactsUiState
    data class Error(val message: String) : ContactsUiState
    data class Ready(val friends: List<FriendDto>) : ContactsUiState
}

class ContactsViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _state = MutableStateFlow<ContactsUiState>(ContactsUiState.Loading)
    val state: StateFlow<ContactsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            _state.value = ContactsUiState.Loading
            try {
                _state.value = ContactsUiState.Ready(repository.friends())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ContactsUiState.Error(e.toUserMessage("加载联系人失败"))
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { ContactsViewModel(container.chatRepository) }
        }
    }
}
