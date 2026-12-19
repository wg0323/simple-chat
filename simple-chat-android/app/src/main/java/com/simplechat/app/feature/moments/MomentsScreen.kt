package com.simplechat.app.feature.moments

import android.widget.Toast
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.CircleIconButton
import com.simplechat.app.ui.components.DarkBackHeader
import com.simplechat.app.ui.components.DarkTopBar
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TealDark
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed
import okhttp3.OkHttpClient
import java.time.LocalDateTime

@Composable
fun MomentsRoute(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val viewModel: MomentsViewModel = viewModel(
        key = "moments-feed",
        factory = MomentsViewModel.factory(container, MomentsScope.Feed),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val commentsState by viewModel.comments.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.refresh()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { res ->
            Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
        }
    }
    MomentsScreen(
        state = state,
        commentsState = commentsState,
        mediaUrl = container::mediaUrl,
        httpClient = container.httpClient,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onToggleLike = viewModel::toggleLike,
        onDeleteMoment = viewModel::deleteMoment,
        onOpenComments = viewModel::openComments,
        onCloseComments = viewModel::closeComments,
        onRetryComments = viewModel::retryComments,
        onSendComment = viewModel::sendComment,
        onDeleteComment = viewModel::deleteComment,
        modifier = modifier,
    )
}

@Composable
fun MyMomentsRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenPublish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: MomentsViewModel = viewModel(
        key = "moments-mine",
        factory = MomentsViewModel.factory(container, MomentsScope.Mine),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val commentsState by viewModel.comments.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.refresh()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { res ->
            Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
        }
    }
    MyMomentsScreen(
        state = state,
        commentsState = commentsState,
        mediaUrl = container::mediaUrl,
        httpClient = container.httpClient,
        onBack = onBack,
        onOpenPublish = onOpenPublish,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onToggleLike = viewModel::toggleLike,
        onDeleteMoment = viewModel::deleteMoment,
        onOpenComments = viewModel::openComments,
        onCloseComments = viewModel::closeComments,
        onRetryComments = viewModel::retryComments,
        onSendComment = viewModel::sendComment,
        onDeleteComment = viewModel::deleteComment,
        modifier = modifier,
    )
}

@Composable
fun MomentsScreen(
    state: MomentsUiState,
    commentsState: CommentsUiState,
    mediaUrl: (String) -> String,
    httpClient: OkHttpClient,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleLike: (String) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onRetryComments: () -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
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
                MomentsBody(
                    state = state,
                    commentsState = commentsState,
                    mediaUrl = mediaUrl,
                    httpClient = httpClient,
                    emptyTitle = stringResource(R.string.moments_empty),
                    emptyHint = stringResource(R.string.moments_empty_hint),
                    onRefresh = onRefresh,
                    onRetry = onRetry,
                    onLoadMore = onLoadMore,
                    onToggleLike = onToggleLike,
                    onDeleteMoment = onDeleteMoment,
                    onOpenComments = onOpenComments,
                    onCloseComments = onCloseComments,
                    onRetryComments = onRetryComments,
                    onSendComment = onSendComment,
                    onDeleteComment = onDeleteComment,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun MyMomentsScreen(
    state: MomentsUiState,
    commentsState: CommentsUiState,
    mediaUrl: (String) -> String,
    httpClient: OkHttpClient,
    onBack: () -> Unit,
    onOpenPublish: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleLike: (String) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onRetryComments: () -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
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
                MomentsBody(
                    state = state,
                    commentsState = commentsState,
                    mediaUrl = mediaUrl,
                    httpClient = httpClient,
                    emptyTitle = stringResource(R.string.my_moments_empty),
                    emptyHint = stringResource(R.string.my_moments_empty_hint),
                    onRefresh = onRefresh,
                    onRetry = onRetry,
                    onLoadMore = onLoadMore,
                    onToggleLike = onToggleLike,
                    onDeleteMoment = onDeleteMoment,
                    onOpenComments = onOpenComments,
                    onCloseComments = onCloseComments,
                    onRetryComments = onRetryComments,
                    onSendComment = onSendComment,
                    onDeleteComment = onDeleteComment,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MomentsBody(
    state: MomentsUiState,
    commentsState: CommentsUiState,
    mediaUrl: (String) -> String,
    httpClient: OkHttpClient,
    emptyTitle: String,
    emptyHint: String,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleLike: (String) -> Unit,
    onDeleteMoment: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onRetryComments: () -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf<MediaPreview?>(null) }
    var pendingDeleteMoment by remember { mutableStateOf<MomentUi?>(null) }
    var pendingDeleteCommentId by remember { mutableStateOf<String?>(null) }
    val items = (state as? MomentsUiState.Ready)?.items.orEmpty()
    val openComments = commentsState as? CommentsUiState.Open
    val commentMoment = openComments?.let { open -> items.firstOrNull { it.id == open.momentId } }
    val listState = rememberLazyListState()
    val topItemId = (state as? MomentsUiState.Ready)?.items?.firstOrNull()?.id
    LaunchedEffect(topItemId) {
        if (topItemId != null) {
            listState.scrollToItem(0)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (state) {
            MomentsUiState.Loading -> CenteredBox {
                CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
            }

            is MomentsUiState.Error -> CenteredBox {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.message.ifBlank { stringResource(R.string.moments_load_failed) },
                        color = TextSecondary,
                        fontSize = 13.sp,
                    )
                    TextButton(onClick = onRetry) {
                        Text(text = stringResource(R.string.retry), color = Teal)
                    }
                }
            }

            is MomentsUiState.Ready -> PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    if (state.items.isEmpty()) {
                        item(key = "empty") {
                            EmptyMoments(
                                title = emptyTitle,
                                hint = emptyHint,
                                modifier = Modifier.fillParentMaxSize(),
                            )
                        }
                    } else {
                        items(
                            items = state.items,
                            key = { it.id },
                        ) { moment ->
                            MomentCard(
                                moment = moment,
                                mediaUrl = mediaUrl,
                                onToggleLike = { onToggleLike(moment.id) },
                                onOpenComments = { onOpenComments(moment.id) },
                                onRequestDeleteMoment = { pendingDeleteMoment = moment },
                                onRequestDeleteComment = { commentId ->
                                    pendingDeleteCommentId = commentId
                                },
                                onPreviewPhoto = { index, photos ->
                                    preview = MediaPreview.Photos(photos = photos, index = index)
                                },
                                onPreviewVideo = { video ->
                                    preview = MediaPreview.Video(video = video)
                                },
                            )
                        }
                        item(key = "footer") {
                            MomentsFooter(state = state, onLoadMore = onLoadMore)
                        }
                    }
                }
            }
        }
    }

    if (openComments != null && commentMoment != null) {
        MomentCommentsSheet(
            moment = commentMoment,
            state = openComments,
            onDismiss = onCloseComments,
            onSend = onSendComment,
            onRetry = onRetryComments,
            onRequestDeleteComment = { commentId ->
                pendingDeleteCommentId = commentId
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

    pendingDeleteCommentId?.let { commentId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCommentId = null },
            containerColor = Color.White,
            title = { Text(text = stringResource(R.string.moments_delete_comment_title), color = TextPrimary) },
            text = { Text(text = stringResource(R.string.moments_delete_comment_message), color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteCommentId = null
                        onDeleteComment(commentId)
                    },
                ) {
                    Text(text = stringResource(R.string.moments_delete), color = UnreadRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCommentId = null }) {
                    Text(text = stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }

    when (val current = preview) {
        is MediaPreview.Photos -> FullScreenPhotoViewer(
            photos = current.photos,
            initialIndex = current.index,
            mediaUrl = mediaUrl,
            onDismiss = { preview = null },
        )

        is MediaPreview.Video -> MomentVideoPlayer(
            url = mediaUrl(current.video.fileId),
            httpClient = httpClient,
            onDismiss = { preview = null },
        )

        null -> Unit
    }
}

@Composable
private fun MomentsFooter(
    state: MomentsUiState.Ready,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.loadMoreError != null -> TextButton(onClick = onLoadMore) {
                Text(
                    text = stringResource(R.string.moments_load_more_failed),
                    color = Teal,
                    fontSize = 13.sp,
                )
            }

            state.loadingMore -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    color = Teal,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.loading),
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
            }

            state.hasMore -> {
                LaunchedEffect(state.nextCursor, state.loadingMore) {
                    if (!state.loadingMore) {
                        onLoadMore()
                    }
                }
                Text(
                    text = stringResource(R.string.loading),
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
            }

            else -> Text(
                text = stringResource(R.string.moments_no_more),
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        content()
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
    mediaUrl: (String) -> String,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onRequestDeleteMoment: () -> Unit,
    onRequestDeleteComment: (String) -> Unit,
    onPreviewPhoto: (Int, List<MomentMediaUi.Photo>) -> Unit,
    onPreviewVideo: (MomentMediaUi.Video) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 14.dp),
        ) {
            UserAvatar(
                imageRes = if (moment.mine) {
                    AvatarCatalog.self
                } else {
                    AvatarCatalog.forTitle(moment.authorName, isGroup = false)
                },
                size = 42.dp,
            )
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
                    text = momentTimeText(moment.createdAt),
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
                .padding(start = 64.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
        ) {
            if (moment.text.isNotBlank()) {
                ExpandableMomentText(text = moment.text)
            }
            if (moment.media.isNotEmpty()) {
                MomentMediaGrid(
                    media = moment.media,
                    mediaUrl = mediaUrl,
                    onPreviewPhoto = onPreviewPhoto,
                    onPreviewVideo = onPreviewVideo,
                )
            }
            MomentActionRow(
                moment = moment,
                onToggleLike = onToggleLike,
                onOpenComments = onOpenComments,
            )
            if (moment.comments.isNotEmpty()) {
                MomentCommentPreview(
                    moment = moment,
                    onOpenComments = onOpenComments,
                    onRequestDeleteComment = onRequestDeleteComment,
                )
            }
        }
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
    }
}

@Composable
private fun momentTimeText(createdAt: LocalDateTime?): String {
    val now = remember(createdAt) { LocalDateTime.now() }
    return when (val label = classifyMomentTime(createdAt, now)) {
        null -> ""
        MomentTimeLabel.JustNow -> stringResource(R.string.moments_time_just_now)
        is MomentTimeLabel.MinutesAgo -> stringResource(R.string.moments_time_minutes_ago, label.minutes)
        is MomentTimeLabel.HoursAgo -> stringResource(R.string.moments_time_hours_ago, label.hours)
        is MomentTimeLabel.Yesterday -> stringResource(R.string.moments_time_yesterday, label.time)
        is MomentTimeLabel.Date -> label.text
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
                    if (expanded) R.string.moments_collapse_text else R.string.moments_full_text,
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
    mediaUrl: (String) -> String,
    onPreviewPhoto: (Int, List<MomentMediaUi.Photo>) -> Unit,
    onPreviewVideo: (MomentMediaUi.Video) -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = media.singleOrNull() as? MomentMediaUi.Video
    if (video != null) {
        Box(
            modifier = modifier
                .padding(top = 8.dp)
                .width(220.dp)
                .aspectRatio(videoRatio(video))
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black)
                .clickable { onPreviewVideo(video) },
        ) {
            if (video.posterFileId != null) {
                AsyncImage(
                    model = mediaUrl(video.posterFileId),
                    contentDescription = stringResource(R.string.moments_play_video),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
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
                text = formatVideoTime(video.durationMs / 1000),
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
        AsyncImage(
            model = mediaUrl(photo.fileId),
            contentDescription = stringResource(R.string.image_preview),
            contentScale = ContentScale.Crop,
            modifier = modifier
                .padding(top = 8.dp)
                .width(190.dp)
                .aspectRatio(singlePhotoRatio(photo))
                .clip(RoundedCornerShape(8.dp))
                .clickable { onPreviewPhoto(0, photos) },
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
                    AsyncImage(
                        model = mediaUrl(photo.fileId),
                        contentDescription = stringResource(R.string.image_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPreviewPhoto(index, photos) },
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
                text = if (moment.commentCount > 0) {
                    moment.commentCount.toString()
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
    moment: MomentUi,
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
            moment.comments.takeLast(MOMENT_COMMENT_PREVIEW_COUNT).forEach { comment ->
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
            if (moment.commentCount > moment.comments.size) {
                Text(
                    text = stringResource(R.string.moments_view_all_comments, moment.commentCount),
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
                append(comment.authorName)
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
    photos: List<MomentMediaUi.Photo>,
    initialIndex: Int,
    mediaUrl: (String) -> String,
    onDismiss: () -> Unit,
) {
    if (photos.isEmpty()) {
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
            initialPage = initialIndex.coerceIn(0, photos.lastIndex),
        ) { photos.size }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                AsyncImage(
                    model = mediaUrl(photos[page].fileId),
                    contentDescription = stringResource(R.string.image_preview),
                    contentScale = ContentScale.Fit,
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
            if (photos.size > 1) {
                Text(
                    text = stringResource(
                        R.string.moments_page_indicator,
                        pagerState.currentPage + 1,
                        photos.size,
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

private fun singlePhotoRatio(photo: MomentMediaUi.Photo): Float {
    if (photo.width <= 0 || photo.height <= 0) {
        return DEFAULT_SINGLE_PHOTO_RATIO
    }
    return (photo.width.toFloat() / photo.height.toFloat()).coerceIn(0.8f, 1.6f)
}

private fun videoRatio(video: MomentMediaUi.Video): Float {
    if (video.width <= 0 || video.height <= 0) {
        return DEFAULT_VIDEO_RATIO
    }
    return (video.width.toFloat() / video.height.toFloat()).coerceIn(0.8f, 1.8f)
}

private sealed interface MediaPreview {
    data class Photos(val photos: List<MomentMediaUi.Photo>, val index: Int) : MediaPreview
    data class Video(val video: MomentMediaUi.Video) : MediaPreview
}

private const val MOMENT_COLLAPSED_LINES = 6
private const val DEFAULT_SINGLE_PHOTO_RATIO = 4f / 3f
private const val DEFAULT_VIDEO_RATIO = 16f / 9f
