package com.simplechat.app.feature.moments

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simplechat.app.R
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.theme.Divider
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TealDark
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary

@Composable
fun PublishMomentRoute(
    onBack: () -> Unit,
    onPublish: (PublishDraft) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val media = remember { mutableStateListOf<MomentMediaUi>() }
    var counter by remember { mutableIntStateOf(0) }

    PublishMomentScreen(
        text = text,
        media = media,
        onTextChange = { text = limitCodePoints(it, MOMENT_TEXT_MAX_CODE_POINTS) },
        onAddPhoto = {
            val hasVideo = media.any { it is MomentMediaUi.Video }
            if (!hasVideo && media.size < MAX_MOMENT_PHOTOS) {
                val scenes = MockPhotoScene.entries
                val scene = scenes[counter % scenes.size]
                counter += 1
                media.add(MomentMediaUi.Photo(id = "draft-photo-$counter", scene = scene))
            }
        },
        onAddVideo = {
            if (media.isEmpty()) {
                media.add(
                    MomentMediaUi.Video(
                        id = "draft-video",
                        scene = MockPhotoScene.Night,
                        durationSeconds = 12,
                    ),
                )
            }
        },
        onRemoveMedia = { mediaId -> media.removeAll { it.id == mediaId } },
        onPublish = { onPublish(PublishDraft(text = text, media = media.toList())) },
        onBack = onBack,
    )
}

@Composable
fun PublishMomentScreen(
    text: String,
    media: List<MomentMediaUi>,
    onTextChange: (String) -> Unit,
    onAddPhoto: () -> Unit,
    onAddVideo: () -> Unit,
    onRemoveMedia: (String) -> Unit,
    onPublish: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = false)
    val canPublish = text.isNotBlank() || media.isNotEmpty()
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
                .padding(horizontal = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = TextPrimary,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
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
                            if (text.isEmpty()) {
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
                    codePointLength(text),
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
                media = media,
                onAddPhoto = onAddPhoto,
                onAddVideo = onAddVideo,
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
}

@Composable
private fun PublishMediaPicker(
    media: List<MomentMediaUi>,
    onAddPhoto: () -> Unit,
    onAddVideo: () -> Unit,
    onRemoveMedia: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasVideo = media.any { it is MomentMediaUi.Video }
    val photos = media.filterIsInstance<MomentMediaUi.Photo>()
    val canAddPhoto = !hasVideo && photos.size < MAX_MOMENT_PHOTOS
    val cells = buildList {
        media.forEach { add(MediaCell.Uploaded(it)) }
        if (!hasVideo && photos.size < MAX_MOMENT_PHOTOS) {
            add(MediaCell.AddImage)
            add(MediaCell.AddVideo(enabled = photos.isEmpty()))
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
                        is MediaCell.Uploaded -> UploadedMediaCell(
                            media = cell.media,
                            onRemove = onRemoveMedia,
                            modifier = Modifier.weight(1f),
                        )

                        MediaCell.AddImage -> PublishAddCell(
                            icon = Icons.Outlined.Image,
                            label = stringResource(R.string.moments_add_image),
                            enabled = canAddPhoto,
                            onClick = onAddPhoto,
                            modifier = Modifier.weight(1f),
                        )

                        is MediaCell.AddVideo -> PublishAddCell(
                            icon = Icons.Outlined.Videocam,
                            label = stringResource(R.string.moments_add_video),
                            enabled = cell.enabled,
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
private fun UploadedMediaCell(
    media: MomentMediaUi,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scene = when (media) {
        is MomentMediaUi.Photo -> media.scene
        is MomentMediaUi.Video -> media.scene
    }
    val video = media as? MomentMediaUi.Video
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp)),
    ) {
        MockPhotoArt(
            scene = scene,
            showIcon = video == null,
            iconSize = 18.dp,
            modifier = Modifier.fillMaxSize(),
        )
        if (video != null) {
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
                text = formatVideoTime(video.durationSeconds),
                color = Color.White,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onRemove(media.id) },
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
    data class Uploaded(val media: MomentMediaUi) : MediaCell
    data object AddImage : MediaCell
    data class AddVideo(val enabled: Boolean) : MediaCell
}

private const val MEDIA_COLUMNS = 3
