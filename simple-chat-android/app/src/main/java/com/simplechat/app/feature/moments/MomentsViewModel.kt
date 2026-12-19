package com.simplechat.app.feature.moments

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.MomentRepository
import com.simplechat.app.data.toUserMessage
import com.simplechat.app.data.model.MomentPageDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MomentsScope { Feed, Mine }

sealed interface MomentsUiState {
    data object Loading : MomentsUiState
    data class Error(val message: String) : MomentsUiState
    data class Ready(
        val items: List<MomentUi>,
        val hasMore: Boolean,
        val nextCursor: String?,
        val refreshing: Boolean = false,
        val loadingMore: Boolean = false,
        val loadMoreError: String? = null,
    ) : MomentsUiState
}

sealed interface CommentsUiState {
    data object Closed : CommentsUiState
    data class Open(
        val momentId: String,
        val comments: List<MomentCommentUi> = emptyList(),
        val loading: Boolean = true,
        val sending: Boolean = false,
        val error: String? = null,
    ) : CommentsUiState
}

class MomentsViewModel(
    private val scope: MomentsScope,
    private val repository: MomentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<MomentsUiState>(MomentsUiState.Loading)
    val state: StateFlow<MomentsUiState> = _state.asStateFlow()

    private val _comments = MutableStateFlow<CommentsUiState>(CommentsUiState.Closed)
    val comments: StateFlow<CommentsUiState> = _comments.asStateFlow()

    private val _uiMessages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<Int> = _uiMessages.asSharedFlow()

    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var commentsJob: Job? = null
    private val likeInFlight = mutableSetOf<String>()

    fun refresh() {
        if (refreshJob?.isActive == true) {
            return
        }
        refreshJob = viewModelScope.launch { loadFirstPage() }
    }

    fun retry() {
        refresh()
    }

    fun loadMore() {
        val current = _state.value as? MomentsUiState.Ready ?: return
        if (current.loadingMore || !current.hasMore || current.nextCursor == null) {
            return
        }
        if (loadMoreJob?.isActive == true || refreshJob?.isActive == true) {
            return
        }
        val cursor = current.nextCursor
        _state.value = current.copy(loadingMore = true, loadMoreError = null)
        loadMoreJob = viewModelScope.launch {
            try {
                val page = fetchPage(cursor)
                val latest = _state.value as? MomentsUiState.Ready ?: return@launch
                val existingIds = latest.items.mapTo(HashSet()) { it.id }
                val appended = page.items.orEmpty()
                    .map { it.toUi() }
                    .filterNot { it.id in existingIds }
                _state.value = latest.copy(
                    items = latest.items + appended,
                    hasMore = page.hasMore,
                    nextCursor = page.nextCursor,
                    loadingMore = false,
                    loadMoreError = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val latest = _state.value as? MomentsUiState.Ready ?: return@launch
                _state.value = latest.copy(
                    loadingMore = false,
                    loadMoreError = e.toUserMessage("加载更多失败"),
                )
            }
        }
    }

    fun toggleLike(momentId: String) {
        val current = _state.value as? MomentsUiState.Ready ?: return
        val target = current.items.firstOrNull { it.id == momentId } ?: return
        if (!likeInFlight.add(momentId)) {
            return
        }
        val optimistic = target.copy(
            liked = !target.liked,
            likeCount = (target.likeCount + if (target.liked) -1 else 1).coerceAtLeast(0),
        )
        updateItem(momentId) { optimistic }
        viewModelScope.launch {
            try {
                val result = if (optimistic.liked) {
                    repository.like(momentId)
                } else {
                    repository.unlike(momentId)
                }
                updateItem(momentId) { item ->
                    item.copy(liked = result.liked, likeCount = result.likeCount)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateItem(momentId) { target }
                _uiMessages.tryEmit(R.string.moments_action_failed)
            } finally {
                likeInFlight.remove(momentId)
            }
        }
    }

    fun deleteMoment(momentId: String) {
        viewModelScope.launch {
            try {
                repository.deleteMoment(momentId)
                _state.update { state ->
                    if (state is MomentsUiState.Ready) {
                        state.copy(items = state.items.filterNot { it.id == momentId })
                    } else {
                        state
                    }
                }
                val open = _comments.value as? CommentsUiState.Open
                if (open?.momentId == momentId) {
                    commentsJob?.cancel()
                    _comments.value = CommentsUiState.Closed
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiMessages.tryEmit(R.string.moments_action_failed)
            }
        }
    }

    fun openComments(momentId: String) {
        val ready = _state.value as? MomentsUiState.Ready ?: return
        val moment = ready.items.firstOrNull { it.id == momentId } ?: return
        commentsJob?.cancel()
        _comments.value = CommentsUiState.Open(
            momentId = momentId,
            comments = moment.comments,
            loading = true,
        )
        commentsJob = viewModelScope.launch {
            try {
                val comments = repository.comments(momentId).map { it.toUi() }
                val open = _comments.value as? CommentsUiState.Open
                if (open?.momentId == momentId) {
                    _comments.value = open.copy(comments = comments, loading = false, error = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val open = _comments.value as? CommentsUiState.Open
                if (open?.momentId == momentId) {
                    _comments.value = open.copy(loading = false, error = e.toUserMessage("评论加载失败"))
                }
            }
        }
    }

    fun closeComments() {
        commentsJob?.cancel()
        _comments.value = CommentsUiState.Closed
    }

    fun retryComments() {
        val open = _comments.value as? CommentsUiState.Open ?: return
        if (open.loading) {
            return
        }
        openComments(open.momentId)
    }

    fun sendComment(content: String) {
        val open = _comments.value as? CommentsUiState.Open ?: return
        val trimmed = content.trim()
        if (trimmed.isEmpty() || open.sending) {
            return
        }
        val momentId = open.momentId
        _comments.value = open.copy(sending = true, error = null)
        viewModelScope.launch {
            try {
                val comment = repository.addComment(momentId, trimmed).toUi()
                val latest = _comments.value as? CommentsUiState.Open
                if (latest?.momentId == momentId) {
                    val comments = if (latest.comments.any { it.id == comment.id }) {
                        latest.comments
                    } else {
                        latest.comments + comment
                    }
                    _comments.value = latest.copy(comments = comments, sending = false)
                }
                updateItem(momentId) { item ->
                    val preview = if (item.comments.any { it.id == comment.id }) {
                        item.comments
                    } else {
                        (item.comments + comment).takeLast(MOMENT_COMMENT_PREVIEW_COUNT)
                    }
                    item.copy(commentCount = item.commentCount + 1, comments = preview)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val latest = _comments.value as? CommentsUiState.Open
                if (latest?.momentId == momentId) {
                    _comments.value = latest.copy(sending = false)
                }
                _uiMessages.tryEmit(R.string.moments_action_failed)
            }
        }
    }

    fun deleteComment(commentId: String) {
        val open = _comments.value as? CommentsUiState.Open ?: return
        val momentId = open.momentId
        viewModelScope.launch {
            try {
                repository.deleteComment(commentId)
                val latest = _comments.value as? CommentsUiState.Open
                if (latest?.momentId == momentId) {
                    _comments.value = latest.copy(
                        comments = latest.comments.filterNot { it.id == commentId },
                    )
                }
                updateItem(momentId) { item ->
                    item.copy(
                        commentCount = (item.commentCount - 1).coerceAtLeast(0),
                        comments = item.comments.filterNot { it.id == commentId },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiMessages.tryEmit(R.string.moments_action_failed)
            }
        }
    }

    private suspend fun loadFirstPage() {
        val previous = _state.value
        if (previous is MomentsUiState.Ready) {
            loadMoreJob?.cancel()
            _state.value = previous.copy(refreshing = true, loadingMore = false, loadMoreError = null)
        } else {
            _state.value = MomentsUiState.Loading
        }
        try {
            val page = fetchPage(null)
            _state.value = MomentsUiState.Ready(
                items = page.items.orEmpty().map { it.toUi() },
                hasMore = page.hasMore,
                nextCursor = page.nextCursor,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val current = _state.value
            if (current is MomentsUiState.Ready) {
                _state.value = current.copy(refreshing = false)
                _uiMessages.tryEmit(R.string.moments_load_failed)
            } else {
                _state.value = MomentsUiState.Error(e.toUserMessage("加载失败"))
            }
        }
    }

    private suspend fun fetchPage(beforeId: String?): MomentPageDto =
        if (scope == MomentsScope.Mine) {
            repository.mine(beforeId)
        } else {
            repository.feed(beforeId)
        }

    private fun updateItem(momentId: String, transform: (MomentUi) -> MomentUi) {
        _state.update { state ->
            if (state is MomentsUiState.Ready) {
                state.copy(
                    items = state.items.map { item ->
                        if (item.id == momentId) transform(item) else item
                    },
                )
            } else {
                state
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, scope: MomentsScope): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    MomentsViewModel(scope = scope, repository = container.momentRepository)
                }
            }
    }
}
