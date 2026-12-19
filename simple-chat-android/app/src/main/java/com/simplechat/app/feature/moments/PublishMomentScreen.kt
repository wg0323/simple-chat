package com.simplechat.app.feature.moments

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.media.TakePictureWithGrant
import com.simplechat.app.data.media.TakeVideoWithGrant
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.theme.Divider
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TealDark
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed
import java.io.File
import java.util.UUID

@Composable
fun PublishMomentRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onPublished: () -> Unit,
) {
    val viewModel: PublishMomentViewModel = viewModel(factory = PublishMomentViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingPhotoUri by rememberSaveable { mutableStateOf("") }
    var pendingVideoUri by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { res ->
            Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(state.published) {
        if (state.published) {
            onPublished()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_MOMENT_PHOTOS),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addImages(uris)
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.addVideo(uri)
        }
    }
    val takePhoto = rememberLauncherForActivityResult(TakePictureWithGrant()) { saved ->
        val uri = pendingPhotoUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
        pendingPhotoUri = ""
        if (saved && uri != null) {
            viewModel.addImages(listOf(uri))
        }
    }
    val takeVideo = rememberLauncherForActivityResult(TakeVideoWithGrant()) { saved ->
        val uri = pendingVideoUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
        pendingVideoUri = ""
        if (saved && uri != null) {
            viewModel.addVideo(uri)
        }
    }

    val openPhotoGallery = {
        photoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }
    val openVideoGallery = {
        videoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
        )
    }
    val openCameraPhoto = {
        try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(dir, "camera_" + UUID.randomUUID() + ".jpg")
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            pendingPhotoUri = uri.toString()
            takePhoto.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(context, R.string.camera_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val openCameraVideo = {
        try {
            val dir = File(context.cacheDir, "videos").apply { mkdirs() }
            val file = File(dir, "capture_" + UUID.randomUUID() + ".mp4")
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            pendingVideoUri = uri.toString()
            takeVideo.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(context, R.string.camera_failed, Toast.LENGTH_SHORT).show()
        }
    }

    PublishMomentScreen(
        state = state,
        onBack = onBack,
        onTextChange = viewModel::updateText,
        onPickPhotos = openPhotoGallery,
        onTakePhoto = openCameraPhoto,
        onPickVideo = openVideoGallery,
        onRecordVideo = openCameraVideo,
        onRemoveMedia = viewModel::removeMedia,
        onPublish = viewModel::publish,
    )
}

@Composable
fun PublishMomentScreen(
    state: PublishUiState,
    onBack: () -> Unit,
    onTextChange: (String) -> Unit,
    onPickPhotos: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onRecordVideo: () -> Unit,
    onRemoveMedia: (String) -> Unit,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = false)
    var sourceDialog by remember { mutableStateOf<MediaSourceTarget?>(null) }
    val canEdit = !state.publishing && !state.preparing
    val canPublish = canEdit && (state.text.isNotBlank() || state.media.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !state.publishing, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = if (state.publishing) TextSecondary else TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = stringResource(R.string.moments_publish_title),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            )
            TextButton(onClick = onPublish, enabled = canPublish) {
                Text(
                    text = stringResource(R.string.moments_publish),
                    color = if (canPublish) TealDark else TextSecondary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
        if (state.preparing || state.publishing) {
            PublishStatusBanner(state = state)
        }
        val errorMessage = state.errorMessage
        if (errorMessage != null && !state.publishing) {
            Surface(
                color = SurfaceGray,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.moments_publish_failed_detail, errorMessage),
                    color = UnreadRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
            ) {
                BasicTextField(
                    value = state.text,
                    onValueChange = onTextChange,
                    enabled = !state.publishing,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                    ),
                    cursorBrush = SolidColor(Teal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    decorationBox = { innerTextField ->
                        Box {
                            if (state.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.moments_thoughts_hint),
                                    color = TextSecondary,
                                    fontSize = 16.sp,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }
            Text(
                text = stringResource(
                    R.string.moments_text_counter,
                    codePointLength(state.text),
                    MOMENT_TEXT_MAX_CODE_POINTS,
                ),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 4.dp),
            )
            HorizontalDivider(
                color = LightDivider,
                thickness = 1.dp,
                modifier = Modifier.padding(top = 10.dp),
            )
            PublishMediaPicker(
                media = state.media,
                canEdit = canEdit,
                onAddImage = { sourceDialog = MediaSourceTarget.Image },
                onAddVideo = { sourceDialog = MediaSourceTarget.Video },
                onRemoveMedia = onRemoveMedia,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                text = stringResource(R.string.moments_media_hint),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }

    sourceDialog?.let { target ->
        AlertDialog(
            onDismissRequest = { sourceDialog = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = stringResource(
                        if (target == MediaSourceTarget.Image) {
                            R.string.moments_add_image
                        } else {
                            R.string.moments_add_video
                        },
                    ),
                    color = TextPrimary,
                )
            },
            text = {
                Column {
                    SourceOption(
                        text = stringResource(
                            if (target == MediaSourceTarget.Image) {
                                R.string.moments_pick_photo
                            } else {
                                R.string.moments_pick_video
                            },
                        ),
                        onClick = {
                            sourceDialog = null
                            if (target == MediaSourceTarget.Image) onPickPhotos() else onPickVideo()
                        },
                    )
                    SourceOption(
                        text = stringResource(
                            if (target == MediaSourceTarget.Image) {
                                R.string.moments_take_photo
                            } else {
                                R.string.moments_record_video
                            },
                        ),
                        onClick = {
                            sourceDialog = null
                            if (target == MediaSourceTarget.Image) onTakePhoto() else onRecordVideo()
                        },
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { sourceDialog = null }) {
                    Text(text = stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun PublishStatusBanner(
    state: PublishUiState,
    modifier: Modifier = Modifier,
) {
    val total = state.media.size
    val uploaded = state.media.count { it.uploaded }
    val uploading = state.media.firstOrNull { it.uploading }
    val label = when {
        state.preparing -> stringResource(R.string.moments_preparing_video)
        uploading != null && total > 0 -> stringResource(
            R.string.moments_uploading_progress,
            (uploaded + 1).coerceAtMost(total),
            total,
        )

        state.publishing -> stringResource(R.string.moments_publishing)
        else -> ""
    }
    Surface(
        color = SurfaceGray,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 12.sp,
            )
            val progress = uploading?.progress
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    color = Teal,
                    trackColor = Divider,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    color = Teal,
                    trackColor = Divider,
                )
            }
        }
    }
}

@Composable
private fun SourceOption(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = TextPrimary,
        fontSize = 15.sp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    )
}

@Composable
private fun PublishMediaPicker(
    media: List<PublishMediaUi>,
    canEdit: Boolean,
    onAddImage: () -> Unit,
    onAddVideo: () -> Unit,
    onRemoveMedia: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasVideo = media.any { it is PublishVideoUi }
    val photos = media.filterIsInstance<PublishImageUi>()
    val cells = buildList {
        media.forEach { add(MediaCell.Uploaded(it)) }
        if (!hasVideo && photos.size < MAX_MOMENT_PHOTOS) {
            add(MediaCell.AddImage)
            add(MediaCell.AddVideo(enabled = media.isEmpty()))
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        cells.chunked(MEDIA_COLUMNS).forEach { rowCells ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowCells.forEach { cell ->
                    when (cell) {
                        is MediaCell.Uploaded -> DraftMediaCell(
                            media = cell.media,
                            enabled = canEdit,
                            onRemove = onRemoveMedia,
                            modifier = Modifier.weight(1f),
                        )

                        MediaCell.AddImage -> PublishAddCell(
                            icon = Icons.Outlined.Image,
                            label = stringResource(R.string.moments_add_image),
                            enabled = canEdit,
                            onClick = onAddImage,
                            modifier = Modifier.weight(1f),
                        )

                        is MediaCell.AddVideo -> PublishAddCell(
                            icon = Icons.Outlined.Videocam,
                            label = stringResource(R.string.moments_add_video),
                            enabled = canEdit && cell.enabled,
                            onClick = onAddVideo,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(MEDIA_COLUMNS - rowCells.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DraftMediaCell(
    media: PublishMediaUi,
    enabled: Boolean,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceGray),
    ) {
        val model: Any? = when (media) {
            is PublishImageUi -> media.uri
            is PublishVideoUi -> media.posterFile
        }
        AsyncImage(
            model = model,
            contentDescription = stringResource(R.string.image_preview),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (media is PublishVideoUi) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.2f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.moments_play_video),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = formatVideoTime(media.durationMs / 1000),
                color = Color.White,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        if (media.uploading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                if (media is PublishVideoUi) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${media.progress}%",
                            color = Color.White,
                            fontSize = 11.sp,
                        )
                        LinearProgressIndicator(
                            progress = { media.progress / 100f },
                            modifier = Modifier
                                .width(48.dp)
                                .padding(top = 4.dp),
                            color = Teal,
                            trackColor = Color.White.copy(alpha = 0.3f),
                        )
                    }
                } else {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        if (media.failed) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .background(UnreadRed, RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = stringResource(R.string.failed),
                    color = Color.White,
                    fontSize = 9.sp,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(enabled = enabled) { onRemove(media.localId) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.moments_remove_media),
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun PublishAddCell(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceGray)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) TextSecondary else Divider,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = label,
                color = if (enabled) TextSecondary else Divider,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private sealed interface MediaCell {
    data class Uploaded(val media: PublishMediaUi) : MediaCell
    data object AddImage : MediaCell
    data class AddVideo(val enabled: Boolean) : MediaCell
}

private enum class MediaSourceTarget { Image, Video }

private const val MEDIA_COLUMNS = 3
