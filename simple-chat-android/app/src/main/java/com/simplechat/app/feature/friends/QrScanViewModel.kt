package com.simplechat.app.feature.friends

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.data.FriendQrCode
import com.simplechat.app.data.FriendRepository
import com.simplechat.app.data.toUserMessage
import com.simplechat.app.data.model.FriendQrProfileDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

sealed interface QrScanUiState {
    data object Scanning : QrScanUiState
    data object Resolving : QrScanUiState
    data class Resolved(val profile: FriendQrProfileDto) : QrScanUiState
}

class QrScanViewModel(private val repository: FriendRepository) : ViewModel() {

    private val _state = MutableStateFlow<QrScanUiState>(QrScanUiState.Scanning)
    val state: StateFlow<QrScanUiState> = _state.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val resolving = AtomicBoolean(false)
    private var lastRaw: String? = null
    private var lastRawAt = 0L

    fun onRawScanned(raw: String) {
        val now = SystemClock.elapsedRealtime()
        if (raw == lastRaw && now - lastRawAt < RAW_COOLDOWN_MILLIS) {
            return
        }
        lastRaw = raw
        lastRawAt = now
        val token = FriendQrCode.extractToken(raw)
        if (token == null) {
            _message.value = INVALID_QR_MESSAGE
            return
        }
        if (_state.value !is QrScanUiState.Scanning || !resolving.compareAndSet(false, true)) {
            return
        }
        _state.value = QrScanUiState.Resolving
        viewModelScope.launch {
            try {
                _state.value = QrScanUiState.Resolved(repository.resolveQr(token))
            } catch (e: CancellationException) {
                resolving.set(false)
                _state.value = QrScanUiState.Scanning
                throw e
            } catch (e: Exception) {
                _state.value = QrScanUiState.Scanning
                _message.value = e.toUserMessage(RESOLVE_FAILED_MESSAGE)
                resolving.set(false)
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    companion object {
        private const val RAW_COOLDOWN_MILLIS = 2500L
        private const val INVALID_QR_MESSAGE = "不是有效的简易聊天好友二维码"
        private const val RESOLVE_FAILED_MESSAGE = "二维码解析失败，请重试"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { QrScanViewModel(container.friendRepository) }
        }
    }
}
