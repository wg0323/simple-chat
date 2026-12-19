package com.simplechat.app.feature.moments

import android.net.Uri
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
import com.simplechat.app.data.media.MediaRepository
import com.simplechat.app.data.media.PreparedImage
import com.simplechat.app.data.media.VideoMetadataReader
import com.simplechat.app.data.media.VideoValidationError
import com.simplechat.app.data.media.VideoValidator
import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.MomentMediaRequest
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
import java.io.File
import java.util.UUID

sealed interface PublishMediaUi {
    val localId: String
    val uploaded: Boolean
    val uploading: Boolean
    val progress: Int
    val failed: Boolean
}

data class PublishImageUi(
    override val localId: String,
    val uri: Uri,
    val preparedFile: File? = null,
    val fileId: String? = null,
    override val uploading: Boolean = false,
    override val progress: Int = 0,
    override val failed: Boolean = false,
) : PublishMediaUi {
    override val uploaded: Boolean get() = fileId != null
}

data class PublishVideoUi(
    override val localId: String,
    val file: File,
    val posterFile: File,
    val durationMs: Int,
    val width: Int,
    val height: Int,
    val videoFileId: String? = null,
    val posterFileId: String? = null,
    override val uploading: Boolean = false,
    override val progress: Int = 0,
    override val failed: Boolean = false,
) : PublishMediaUi {
    override val uploaded: Boolean get() = videoFileId != null && posterFileId != null
}

data class PublishUiState(
    val text: String = "",
    val media: List<PublishMediaUi> = emptyList(),
    val preparing: Boolean = false,
    val publishing: Boolean = false,
    val errorMessage: String? = null,
    val published: Boolean = false,
)

class PublishMomentViewModel(
    private val mediaRepository: MediaRepository,
    private val momentRepository: MomentRepository,
    private val videoMetadataReader: VideoMetadataReader,
) : ViewModel() {

    private val _state = MutableStateFlow(PublishUiState())
    val state: StateFlow<PublishUiState> = _state.asStateFlow()

    private val _uiMessages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<Int> = _uiMessages.asSharedFlow()

    private var publishKey: String? = null
    private var publishJob: Job? = null

    fun updateText(value: String) {
        if (_state.value.publishing) {
            return
        }
        val limited = limitCodePoints(value, MOMENT_TEXT_MAX_CODE_POINTS)
        if (limited == _state.value.text) {
            return
        }
        publishKey = null
        _state.update { it.copy(text = limited, errorMessage = null) }
    }

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) {
            return
        }
        val current = _state.value
        if (current.publishing || current.preparing) {
            return
        }
        if (current.media.any { it is PublishVideoUi }) {
            _uiMessages.tryEmit(R.string.moments_media_exclusive)
            return
        }
        val remaining = MAX_MOMENT_PHOTOS - current.media.size
        if (remaining <= 0) {
            _uiMessages.tryEmit(R.string.moments_max_photos)
            return
        }
        if (uris.size > remaining) {
            _uiMessages.tryEmit(R.string.moments_max_photos)
        }
        val added = uris.take(remaining).map { uri ->
            PublishImageUi(localId = "img-" + UUID.randomUUID(), uri = uri)
        }
        if (added.isEmpty()) {
            return
        }
        publishKey = null
        _state.update { it.copy(media = it.media + added, errorMessage = null) }
    }

    fun addVideo(uri: Uri) {
        val current = _state.value
        if (current.publishing || current.preparing) {
            return
        }
        if (current.media.isNotEmpty()) {
            _uiMessages.tryEmit(R.string.moments_media_exclusive)
            return
        }
        _state.update { it.copy(preparing = true, errorMessage = null) }
        viewModelScope.launch {
            var errorRes: Int? = null
            try {
                val result = prepareVideo(uri)
                val draft = result.first
                if (draft != null) {
                    publishKey = null
                    _state.update { it.copy(media = listOf(draft)) }
                } else {
                    errorRes = result.second
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorRes = R.string.moments_video_unreadable
            } finally {
                _state.update { it.copy(preparing = false) }
            }
            errorRes?.let { _uiMessages.tryEmit(it) }
        }
    }

    fun removeMedia(localId: String) {
        val current = _state.value
        if (current.publishing || current.preparing) {
            return
        }
        val target = current.media.firstOrNull { it.localId == localId } ?: return
        cleanupMediaFiles(target)
        publishKey = null
        _state.update { state ->
            state.copy(
                media = state.media.filterNot { it.localId == localId },
                errorMessage = null,
            )
        }
    }

    fun publish() {
        val current = _state.value
        if (current.publishing || current.preparing) {
            return
        }
        if (current.text.isBlank() && current.media.isEmpty()) {
            return
        }
        val key = publishKey ?: ("moment-" + UUID.randomUUID()).also { publishKey = it }
        _state.update { state ->
            state.copy(
                publishing = true,
                errorMessage = null,
                media = state.media.map { it.withStatus(uploading = false, failed = false) },
            )
        }
        publishJob = viewModelScope.launch {
            try {
                while (true) {
                    val item = _state.value.media.firstOrNull { !it.uploaded } ?: break
                    when (item) {
                        is PublishImageUi -> uploadImage(item)
                        is PublishVideoUi -> uploadVideo(item)
                    }
                }
                val media = _state.value.media.map { item ->
                    when (item) {
                        is PublishImageUi -> MomentMediaRequest(
                            fileId = item.fileId ?: throw ApiException("图片上传失败"),
                            type = "image",
                        )

                        is PublishVideoUi -> MomentMediaRequest(
                            fileId = item.videoFileId ?: throw ApiException("视频上传失败"),
                            type = "video",
                            posterFileId = item.posterFileId ?: throw ApiException("视频封面上传失败"),
                        )
                    }
                }
                momentRepository.createMoment(
                    content = _state.value.text,
                    media = media,
                    idempotencyKey = key,
                )
                _state.value.media.forEach { cleanupMediaFiles(it) }
                publishKey = null
                _state.update {
                    it.copy(
                        publishing = false,
                        published = true,
                        errorMessage = null,
                        media = emptyList(),
                    )
                }
            } catch (e: CancellationException) {
                _state.update { state ->
                    state.copy(
                        publishing = false,
                        media = state.media.map {
                            if (it.uploading) it.withStatus(uploading = false) else it
                        },
                    )
                }
                throw e
            } catch (e: Exception) {
                _state.update { state ->
                    state.copy(
                        publishing = false,
                        errorMessage = e.toUserMessage("发布失败"),
                        media = state.media.map { item ->
                            if (item.uploaded) {
                                item.withStatus(uploading = false, failed = false)
                            } else {
                                item.withStatus(uploading = false, failed = true)
                            }
                        },
                    )
                }
            }
        }
    }

    private suspend fun uploadImage(item: PublishImageUi) {
        updateMedia(item.localId) { it.withStatus(uploading = true, failed = false, progress = 0) }
        val prepared = item.preparedFile
            ?.let { PreparedImage(file = it, width = 0, height = 0) }
            ?: mediaRepository.prepareImage(item.uri)
            ?: throw ApiException("图片处理失败")
        if (item.preparedFile == null) {
            updateMedia(item.localId) { media ->
                if (media is PublishImageUi) media.copy(preparedFile = prepared.file) else media
            }
        }
        val uploaded = mediaRepository.uploadImage(prepared)
        val fileId = uploaded.id ?: throw ApiException("图片上传失败")
        updateMedia(item.localId) { media ->
            if (media is PublishImageUi) {
                media.copy(
                    fileId = fileId,
                    uploading = false,
                    failed = false,
                    progress = 100,
                )
            } else {
                media
            }
        }
    }

    private suspend fun uploadVideo(item: PublishVideoUi) {
        updateMedia(item.localId) { it.withStatus(uploading = true, failed = false, progress = 0) }
        if (item.posterFileId == null) {
            val poster = mediaRepository.uploadImage(
                PreparedImage(file = item.posterFile, width = item.width, height = item.height),
            )
            val posterFileId = poster.id ?: throw ApiException("视频封面上传失败")
            updateMedia(item.localId) { media ->
                if (media is PublishVideoUi) media.copy(posterFileId = posterFileId) else media
            }
        }
        if (item.videoFileId == null) {
            val uploaded = mediaRepository.uploadVideo(item.file) { percent ->
                updateMedia(item.localId) { media ->
                    if (media is PublishVideoUi && media.videoFileId == null) {
                        media.copy(progress = percent)
                    } else {
                        media
                    }
                }
            }
            val videoFileId = uploaded.id ?: throw ApiException("视频上传失败")
            updateMedia(item.localId) { media ->
                if (media is PublishVideoUi) {
                    media.copy(
                        videoFileId = videoFileId,
                        uploading = false,
                        failed = false,
                        progress = 100,
                    )
                } else {
                    media
                }
            }
        }
    }

    private suspend fun prepareVideo(uri: Uri): Pair<PublishVideoUi?, Int?> {
        val probe = videoMetadataReader.probe(uri)
            ?: return null to R.string.moments_video_unreadable
        val error = VideoValidator.validate(
            mimeType = probe.mimeType,
            fileName = probe.fileName,
            sizeBytes = probe.sizeBytes,
            durationMs = probe.durationMs,
        )
        if (error != null) {
            return null to videoErrorMessage(error)
        }
        val file = videoMetadataReader.copyToCache(uri)
        if (file == null) {
            val message = if (probe.sizeBytes > VideoValidator.MAX_SIZE_BYTES) {
                R.string.moments_video_too_large
            } else {
                R.string.moments_video_unreadable
            }
            return null to message
        }
        val poster = videoMetadataReader.extractPoster(file)
        if (poster == null) {
            file.delete()
            return null to R.string.moments_video_unreadable
        }
        val draft = PublishVideoUi(
            localId = "vid-" + UUID.randomUUID(),
            file = file,
            posterFile = poster,
            durationMs = (probe.durationMs ?: 0L).toInt().coerceAtLeast(0),
            width = probe.width,
            height = probe.height,
        )
        return draft to null
    }

    @StringRes
    private fun videoErrorMessage(error: VideoValidationError): Int = when (error) {
        VideoValidationError.NotMp4 -> R.string.moments_video_not_mp4
        VideoValidationError.TooLong -> R.string.moments_video_too_long
        VideoValidationError.TooLarge -> R.string.moments_video_too_large
        VideoValidationError.Unreadable -> R.string.moments_video_unreadable
    }

    private fun updateMedia(localId: String, transform: (PublishMediaUi) -> PublishMediaUi) {
        _state.update { state ->
            state.copy(
                media = state.media.map { item ->
                    if (item.localId == localId) transform(item) else item
                },
            )
        }
    }

    private fun PublishMediaUi.withStatus(
        uploading: Boolean = this.uploading,
        failed: Boolean = this.failed,
        progress: Int = this.progress,
    ): PublishMediaUi = when (this) {
        is PublishImageUi -> copy(uploading = uploading, failed = failed, progress = progress)
        is PublishVideoUi -> copy(uploading = uploading, failed = failed, progress = progress)
    }

    private fun cleanupMediaFiles(media: PublishMediaUi) {
        when (media) {
            is PublishImageUi -> media.preparedFile?.delete()
            is PublishVideoUi -> {
                media.file.delete()
                media.posterFile.delete()
            }
        }
    }

    override fun onCleared() {
        publishJob?.cancel()
        _state.value.media.forEach { cleanupMediaFiles(it) }
        super.onCleared()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PublishMomentViewModel(
                    mediaRepository = container.mediaRepository,
                    momentRepository = container.momentRepository,
                    videoMetadataReader = container.videoMetadataReader,
                )
            }
        }
    }
}
