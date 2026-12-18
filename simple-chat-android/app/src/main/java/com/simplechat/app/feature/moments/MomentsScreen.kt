package com.simplechat.app.feature.moments

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simplechat.app.R
import com.simplechat.app.ui.components.CircleIconButton
import com.simplechat.app.ui.components.DarkBackHeader
import com.simplechat.app.ui.components.DarkTopBar
import com.simplechat.app.ui.components.SheetHandle
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TealDark
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed
import kotlinx.coroutines.delay

@Composable
fun MomentsRoute(
    store: MomentsDemoStore,
    modifier: Modifier = Modifier,
) {
    val moments by store.moments.collectAsStateWithLifecycle()
    MomentsScreen(
        moments = moments,
        onToggleLike = store::toggleLike,
        onDeleteMoment = store::deleteMoment,
        onAddComment = store::addComment,
        onDeleteComment = store::deleteComment,
        modifier = modifier,
    )
}

@Composable
fun MomentsScreen(
    moments: List<MomentUi>,
    onToggleLike: (String) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkTopBar(title = stringResource(R.string.moments_title))
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                SheetHandle()
                MomentsList(
                    moments = moments,
                    emptyTitle = stringResource(R.string.moments_empty),
                    emptyHint = stringResource(R.string.moments_empty_hint),
                    onToggleLike = onToggleLike,
                    onDeleteMoment = onDeleteMoment,
                    onAddComment = onAddComment,
                    onDeleteComment = onDeleteComment,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun MyMomentsRoute(
    store: MomentsDemoStore,
    onBack: () -> Unit,
    onOpenPublish: () -> Unit,
) {
    val moments by store.moments.collectAsStateWithLifecycle()
    MyMomentsScreen(
        moments = moments.filter { it.mine },
        onBack = onBack,
        onOpenPublish = onOpenPublish,
        onToggleLike = store::toggleLike,
        onDeleteMoment = store::deleteMoment,
        onAddComment = store::addComment,
        onDeleteComment = store::deleteComment,
    )
}

@Composable
fun MyMomentsScreen(
    moments: List<MomentUi>,
    onBack: () -> Unit,
    onOpenPublish: () -> Unit,
    onToggleLike: (String) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkBackHeader(
            title = stringResource(R.string.my_moments_title),
            onBack = onBack,
            trailing = {
                CircleIconButton(
                    icon = Icons.Outlined.PhotoCamera,
                    contentDescription = stringResource(R.string.moments_publish),
                    onClick = onOpenPublish,
                )
            },
        )
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                SheetHandle()
                MomentsList(
                    moments = moments,
                    emptyTitle = stringResource(R.string.my_moments_empty),
                    emptyHint = stringResource(R.string.my_moments_empty_hint),
                    onToggleLike = onToggleLike,
                    onDeleteMoment = onDeleteMoment,
                    onAddComment = onAddComment,
                    onDeleteComment = onDeleteComment,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun MomentsList(
    moments: List<MomentUi>,
    emptyTitle: String,
    emptyHint: String,
    onToggleLike: (String) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf<MediaPreview?>(null) }
    var commentsMomentId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteMoment by remember { mutableStateOf<MomentUi?>(null) }
    var pendingDeleteComment by remember { mutableStateOf<PendingCommentDelete?>(null) }

    if (moments.isEmpty()) {
        EmptyMoments(title = emptyTitle, hint = emptyHint, modifier = modifier)
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(items = moments, key = { it.id }) { moment ->
                MomentCard(
                    moment = moment,
                    onToggleLike = { onToggleLike(moment.id) },
                    onOpenComments = { commentsMomentId = moment.id },
                    onRequestDeleteMoment = { pendingDeleteMoment = moment },
                    onRequestDeleteComment = { commentId ->
                        pendingDeleteComment = PendingCommentDelete(moment.id, commentId)
                    },
                    onPreviewMedia = { preview = it },
                )
            }
        }
    }

    val commentMoment = commentsMomentId?.let { id -> moments.firstOrNull { it.id == id } }
    if (commentMoment != null) {
        MomentCommentsSheet(
            moment = commentMoment,
            onDismiss = { commentsMomentId = null },
            onSend = { content -> onAddComment(commentMoment.id, content) },
            onRequestDeleteComment = { commentId ->
                pendingDeleteComment = PendingCommentDelete(commentMoment.id, commentId)
            },
        )
    }

    pendingDeleteMoment?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMoment = null },
            containerColor = Color.White,
            title = { Text(text = stringResource(R.string.moments_delete_moment_title), color = TextPrimary) },
            text = { Text(text = stringResource(R.string.moments_delete_moment_message), color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteMoment = null
                        onDeleteMoment(target.id)
                    },
                ) {
                    Text(text = stringResource(R.string.moments_delete), color = UnreadRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMoment = null }) {
                    Text(text = stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }

    pendingDeleteComment?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteComment = null },
            containerColor = Color.White,
            title = { Text(text = stringResource(R.string.moments_delete_comment_title), color = TextPrimary) },
            text = { Text(text = stringResource(R.string.moments_delete_comment_message), color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteComment = null
                        onDeleteComment(target.momentId, target.commentId)
                    },
                ) {
                    Text(text = stringResource(R.string.moments_delete), color = UnreadRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteComment = null }) {
                    Text(text = stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }

    when (val current = preview) {
        is MediaPreview.Photos -> FullScreenPhotoViewer(
            scenes = current.scenes,
            initialIndex = current.index,
            onDismiss = { preview = null },
        )

        is MediaPreview.Video -> FullScreenVideoPlayer(
            scene = current.scene,
            durationSeconds = current.durationSeconds,
            onDismiss = { preview = null },
        )

        null -> Unit
    }
}

@Composable
private fun EmptyMoments(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 48.dp),
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = hint,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun MomentCard(
    moment: MomentUi,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onRequestDeleteMoment: () -> Unit,
    onRequestDeleteComment: (String) -> Unit,
    onPreviewMedia: (MediaPreview) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp),
        ) {
            UserAvatar(imageRes = moment.authorAvatarRes, size = 42.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, top = 1.dp),
            ) {
                Text(
                    text = moment.authorName,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = moment.timeLabel,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (moment.mine) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { menuOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = stringResource(R.string.more),
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = Color.White,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.moments_delete),
                                    color = UnreadRed,
                                    fontSize = 14.sp,
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onRequestDeleteMoment()
                            },
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 68.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
        ) {
            if (moment.text.isNotBlank()) {
                ExpandableMomentText(text = moment.text)
            }
            if (moment.media.isNotEmpty()) {
                MomentMediaGrid(
                    media = moment.media,
                    onPreviewPhoto = { index ->
                        val scenes = moment.media
                            .filterIsInstance<MomentMediaUi.Photo>()
                            .map { it.scene }
                        onPreviewMedia(MediaPreview.Photos(scenes = scenes, index = index))
                    },
                    onPreviewVideo = { video ->
                        onPreviewMedia(MediaPreview.Video(scene = video.scene, durationSeconds = video.durationSeconds))
                    },
                )
            }
            MomentActionRow(
                moment = moment,
                onToggleLike = onToggleLike,
                onOpenComments = onOpenComments,
            )
            if (moment.comments.isNotEmpty()) {
                MomentCommentPreview(
                    comments = moment.comments,
                    onOpenComments = onOpenComments,
                    onRequestDeleteComment = onRequestDeleteComment,
                )
            }
        }
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
    }
}

@Composable
private fun ExpandableMomentText(
    text: String,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(text) { mutableStateOf(false) }
    var hasOverflow by remember(text) { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(
            text = text,
            color = TextPrimary,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            maxLines = if (expanded) Int.MAX_VALUE else MOMENT_COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result -> if (!expanded) hasOverflow = result.hasVisualOverflow },
        )
        if (hasOverflow || expanded) {
            Text(
                text = stringResource(
                    if (expanded) R.string.moments_collapse_text else R.string.moments_full_text
                ),
                color = TealDark,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun MomentMediaGrid(
    media: List<MomentMediaUi>,
    onPreviewPhoto: (Int) -> Unit,
    onPreviewVideo: (MomentMediaUi.Video) -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = media.singleOrNull() as? MomentMediaUi.Video
    if (video != null) {
        Box(
            modifier = modifier
                .padding(top = 8.dp)
                .width(220.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onPreviewVideo(video) },
        ) {
            MockPhotoArt(
                scene = video.scene,
                modifier = Modifier.fillMaxSize(),
                showIcon = false,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.2f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.moments_play_video),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = formatVideoTime(video.durationSeconds),
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        return
    }

    val photos = media.filterIsInstance<MomentMediaUi.Photo>()
    if (photos.isEmpty()) {
        return
    }
    if (photos.size == 1) {
        val photo = photos.first()
        MockPhotoArt(
            scene = photo.scene,
            modifier = modifier
                .padding(top = 8.dp)
                .width(190.dp)
                .aspectRatio(photo.scene.aspectRatio.coerceIn(0.8f, 1.6f))
                .clip(RoundedCornerShape(8.dp))
                .clickable { onPreviewPhoto(0) },
        )
        return
    }

    val columns = if (photos.size == 2 || photos.size == 4) 2 else 3
    Column(
        modifier = modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        photos.chunked(columns).forEachIndexed { rowIndex, rowPhotos ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowPhotos.forEachIndexed { columnIndex, photo ->
                    val index = rowIndex * columns + columnIndex
                    MockPhotoArt(
                        scene = photo.scene,
                        iconSize = 20.dp,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPreviewPhoto(index) },
                    )
                }
                repeat(columns - rowPhotos.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MomentActionRow(
    moment: MomentUi,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleLike)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = if (moment.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.moments_like),
                tint = if (moment.liked) UnreadRed else TextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (moment.likeCount > 0) {
                    moment.likeCount.toString()
                } else {
                    stringResource(R.string.moments_like)
                },
                color = if (moment.liked) UnreadRed else TextSecondary,
                fontSize = 13.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenComments)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = stringResource(R.string.moments_comment),
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (moment.comments.isNotEmpty()) {
                    moment.comments.size.toString()
                } else {
                    stringResource(R.string.moments_comment)
                },
                color = TextSecondary,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun MomentCommentPreview(
    comments: List<MomentCommentUi>,
    onOpenComments: () -> Unit,
    onRequestDeleteComment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = SurfaceGray,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            comments.takeLast(MOMENT_COMMENT_PREVIEW_COUNT).forEach { comment ->
                CommentPreviewLine(
                    comment = comment,
                    onClick = onOpenComments,
                    onLongClick = if (comment.mine) {
                        { onRequestDeleteComment(comment.id) }
                    } else {
                        null
                    },
                )
            }
            if (comments.size > MOMENT_COMMENT_PREVIEW_COUNT) {
                Text(
                    text = stringResource(R.string.moments_view_all_comments, comments.size),
                    color = Teal,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentPreviewLine(
    comment: MomentCommentUi,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = TealDark, fontWeight = FontWeight.Medium)) {
                append(comment.author)
            }
            append("：")
            append(comment.content)
        },
        color = TextPrimary,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 3.dp),
    )
}

@Composable
private fun FullScreenPhotoViewer(
    scenes: List<MockPhotoScene>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    if (scenes.isEmpty()) {
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val pagerState = rememberPagerState(
            initialPage = initialIndex.coerceIn(0, scenes.lastIndex),
        ) { scenes.size }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                MockPhotoArt(
                    scene = scenes[page],
                    iconSize = 44.dp,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp),
            ) {
                CircleIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.moments_close),
                    onClick = onDismiss,
                )
            }
            if (scenes.size > 1) {
                Text(
                    text = stringResource(
                        R.string.moments_page_indicator,
                        pagerState.currentPage + 1,
                        scenes.size,
                    ),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun FullScreenVideoPlayer(
    scene: MockPhotoScene,
    durationSeconds: Int,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val safeDuration = durationSeconds.coerceAtLeast(1)
        var playing by remember { mutableStateOf(false) }
        var positionSeconds by remember { mutableIntStateOf(0) }

        LaunchedEffect(playing) {
            while (playing && positionSeconds < safeDuration) {
                delay(1000)
                positionSeconds = (positionSeconds + 1).coerceAtMost(safeDuration)
                if (positionSeconds >= safeDuration) {
                    playing = false
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                ) {
                    MockPhotoArt(scene = scene, modifier = Modifier.fillMaxSize(), iconSize = 40.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                if (positionSeconds >= safeDuration) {
                                    positionSeconds = 0
                                }
                                playing = !playing
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (playing) R.string.moments_pause_video else R.string.moments_play_video
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = formatVideoTime(positionSeconds),
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                    LinearProgressIndicator(
                        progress = { positionSeconds.toFloat() / safeDuration },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        color = Teal,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                    Text(
                        text = formatVideoTime(safeDuration),
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp),
            ) {
                CircleIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.moments_close),
                    onClick = onDismiss,
                )
            }
        }
    }
}

private sealed interface MediaPreview {
    data class Photos(val scenes: List<MockPhotoScene>, val index: Int) : MediaPreview
    data class Video(val scene: MockPhotoScene, val durationSeconds: Int) : MediaPreview
}

private data class PendingCommentDelete(val momentId: String, val commentId: String)

private const val MOMENT_COLLAPSED_LINES = 6
private const val MOMENT_COMMENT_PREVIEW_COUNT = 3
