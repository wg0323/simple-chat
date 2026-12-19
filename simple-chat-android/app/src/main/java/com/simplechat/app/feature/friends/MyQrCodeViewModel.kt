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

sealed interface MyQrCodeUiState {
    data object Loading : MyQrCodeUiState
    data class Error(val message: String) : MyQrCodeUiState
    data class Ready(
        val content: String,
        val expiresAt: String? = null,
        val resetting: Boolean = false,
    ) : MyQrCodeUiState
}

class MyQrCodeViewModel(private val repository: FriendRepository) : ViewModel() {

    private val _state = MutableStateFlow<MyQrCodeUiState>(MyQrCodeUiState.Loading)
    val state: StateFlow<MyQrCodeUiState> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun reset() {
        val current = _state.value as? MyQrCodeUiState.Ready ?: return
        if (current.resetting) {
            return
        }
        _state.value = current.copy(resetting = true)
        viewModelScope.launch {
            try {
                repository.resetQrCode()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = current
                _message.value = e.toUserMessage(RESET_FAILED_MESSAGE)
                return@launch
            }
            _message.value = RESET_SUCCESS_MESSAGE
            load()
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun load() {
        viewModelScope.launch {
            _state.value = MyQrCodeUiState.Loading
            try {
                val code = repository.myQrCode()
                val content = code.content
                if (content.isNullOrBlank()) {
                    _state.value = MyQrCodeUiState.Error(LOAD_FAILED_MESSAGE)
                } else {
                    _state.value = MyQrCodeUiState.Ready(content, code.expiresAt)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = MyQrCodeUiState.Error(e.toUserMessage(LOAD_FAILED_MESSAGE))
            }
        }
    }

    companion object {
        private const val RESET_SUCCESS_MESSAGE = "二维码已重置"
        private const val RESET_FAILED_MESSAGE = "重置失败，请重试"
        private const val LOAD_FAILED_MESSAGE = "二维码加载失败"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { MyQrCodeViewModel(container.friendRepository) }
        }
    }
}
