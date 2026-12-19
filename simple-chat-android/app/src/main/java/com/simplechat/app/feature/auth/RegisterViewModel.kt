package com.simplechat.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.AuthRepository
import com.simplechat.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val username: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nickname: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
)

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun onConfirmPasswordChange(value: String) =
        _state.update { it.copy(confirmPassword = value, error = null) }

    fun onNicknameChange(value: String) = _state.update { it.copy(nickname = value, error = null) }

    fun submit(requiredMessage: String, mismatchMessage: String) {
        val current = _state.value
        if (current.username.isBlank() || current.password.isBlank() ||
            current.confirmPassword.isBlank() || current.nickname.isBlank()
        ) {
            _state.update { it.copy(error = requiredMessage) }
            return
        }
        if (current.password != current.confirmPassword) {
            _state.update { it.copy(error = mismatchMessage) }
            return
        }
        if (current.loading) {
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                authRepository.register(current.username, current.password, current.nickname)
                _state.update { it.copy(loading = false, success = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserMessage("注册失败")) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { RegisterViewModel(container.authRepository) }
        }
    }
}
