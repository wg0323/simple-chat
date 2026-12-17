package com.simplechat.app.feature.chats

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.media.TakePictureWithGrant
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.BubbleIn
import com.simplechat.app.ui.theme.Divider
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.NavBorder
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun ChatRoute(
    container: AppContainer,
    conversationId: String,
    title: String,
    isGroup: Boolean,
    onBack: () -> Unit,
) {
    val viewModel: ChatViewModel = viewModel(
        factory = ChatViewModel.factory(container, conversationId, isGroup)
    )
    DisposableEffect(container, conversationId) {
        container.activeConversation.value = conversationId
        container.conversationCache.put(conversationId, title, isGroup)
        container.messageNotifier.cancel(conversationId)
        onDispose {
            if (container.activeConversation.value == conversationId) {
                container.activeConversation.value = null
            }
        }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val playingVoiceId by viewModel.playingVoiceId.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { messageRes ->
            Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
        }
    }
    ChatScreen(
        title = title,
        isGroup = isGroup,
        state = state,
        recording = recording,
        playingVoiceId = playingVoiceId,
        mediaUrl = container::mediaUrl,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSend = viewModel::send,
        onSendImages = viewModel::sendImages,
        onLoadOlder = viewModel::loadOlder,
        onRecordStart = viewModel::startRecording,
        onRecordStop = viewModel::stopRecording,
        onRecordCancelArmed = viewModel::updateRecordCancel,
        onPlayVoice = viewModel::toggleVoice,
    )
}

@Composable
fun ChatScreen(
    title: String,
    isGroup: Boolean,
    state: ChatUiState,
    recording: RecordingUiState,
    playingVoiceId: String?,
    mediaUrl: (String) -> String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSend: (String) -> Unit,
    onSendImages: (List<Uri>, String?) -> Unit,
    onLoadOlder: () -> Unit,
    onRecordStart: () -> Boolean,
    onRecordStop: (Boolean) -> Unit,
    onRecordCancelArmed: (Boolean) -> Unit,
    onPlayVoice: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = false)
    var previewModel by remember { mutableStateOf<Any?>(null) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding(),
    ) {
        ChatHeader(title = title, onBack = onBack)
        HorizontalDivider(color = NavBorder, thickness = 1.dp)
        when (state) {
            ChatUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
            }

            is ChatUiState.Error -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = state.message, color = TextSecondary, fontSize = 12.sp)
                    TextButton(onClick = onRetry) {
                        Text(text = stringResource(R.string.retry), color = Teal)
                    }
                }
            }

            is ChatUiState.Ready -> {
                MessageList(
                    title = title,
                    isGroup = isGroup,
                    state = state,
                    playingVoiceId = playingVoiceId,
                    mediaUrl = mediaUrl,
                    onLoadOlder = onLoadOlder,
                    onPreviewImage = { previewModel = it },
                    onPlayVoice = onPlayVoice,
                    modifier = Modifier.weight(1f),
                )
                ChatInputBar(
                    recording = recording,
                    onSend = onSend,
                    onSendImages = onSendImages,
                    onRecordStart = onRecordStart,
                    onRecordStop = onRecordStop,
                    onRecordCancelArmed = onRecordCancelArmed,
                )
            }
        }
    }
    previewModel?.let { model ->
        ImagePreviewDialog(model = model, onDismiss = { previewModel = null })
    }
}

@Composable
private fun ChatHeader(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .statusBarsPadding()
            .height(80.dp)
            .padding(horizontal = 24.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back),
            tint = TextPrimary,
            modifier = Modifier
                .size(24.dp)
                .clickable(onClick = onBack),
        )
        UserAvatar(
            imageRes = AvatarCatalog.forTitle(title, isGroup = false),
            size = 44.dp,
            online = true,
            modifier = Modifier.padding(start = 12.dp),
        )
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.active_now),
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun MessageList(
    title: String,
    isGroup: Boolean,
    state: ChatUiState.Ready,
    playingVoiceId: String?,
    mediaUrl: (String) -> String,
    onLoadOlder: () -> Unit,
    onPreviewImage: (Any) -> Unit,
    onPlayVoice: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var lastMessageId by remember { mutableStateOf<String?>(null) }
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            delay(60_000L)
            value = LocalDateTime.now()
        }
    }

    LaunchedEffect(state.messages.lastOrNull()?.id) {
        val newest = state.messages.lastOrNull() ?: return@LaunchedEffect
        if (newest.id != lastMessageId) {
            if (lastMessageId == null) {
                listState.scrollToItem(state.messages.lastIndex)
            } else {
                listState.animateScrollToItem(state.messages.lastIndex)
            }
            lastMessageId = newest.id
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.isScrollInProgress }
            .collect { (index, scrolling) ->
                if (index == 0 && scrolling) {
                    onLoadOlder()
                }
            }
    }

    if (state.messages.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.no_messages), color = TextSecondary, fontSize = 12.sp)
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (state.loadingOlder) {
            item(key = "loading-older") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Teal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
            }
        }
        itemsIndexed(
            items = state.messages,
            key = { _, message -> message.id },
            contentType = { _, message -> message.content::class.simpleName ?: "unknown" },
        ) { _, message ->
            MessageBubble(
                message = message,
                now = now,
                title = title,
                isGroup = isGroup,
                mediaUrl = mediaUrl,
                playing = playingVoiceId == message.id,
                onPreviewImage = onPreviewImage,
                onPlayVoice = onPlayVoice,
            )
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessageUi,
    now: LocalDateTime,
    title: String,
    isGroup: Boolean,
    mediaUrl: (String) -> String,
    playing: Boolean,
    onPreviewImage: (Any) -> Unit,
    onPlayVoice: (String, String?) -> Unit,
) {
    if (message.system) {
        SystemBubble(text = (message.content as? ChatContentUi.System)?.text.orEmpty())
        return
    }

    val bubbleColor = if (message.mine) Teal else BubbleIn
    val textColor = if (message.mine) Color.White else TextPrimary
    val bubbleShape = if (message.mine) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 0.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    } else {
        RoundedCornerShape(topStart = 0.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    }
    val bubble: @Composable () -> Unit = {
        Column(horizontalAlignment = if (message.mine) Alignment.End else Alignment.Start) {
            when (val content = message.content) {
                is ChatContentUi.Text -> TextBubble(
                    text = content.text,
                    bubbleColor = bubbleColor,
                    textColor = textColor,
                    shape = bubbleShape,
                )

                is ChatContentUi.Images -> ImageMessage(
                    content = content,
                    mine = message.mine,
                    bubbleShape = bubbleShape,
                    textColor = textColor,
                    mediaUrl = mediaUrl,
                    onPreviewImage = onPreviewImage,
                )

                is ChatContentUi.Voice -> VoiceBubble(
                    messageId = message.id,
                    content = content,
                    mine = message.mine,
                    shape = bubbleShape,
                    playing = playing,
                    onPlayVoice = onPlayVoice,
                )

                is ChatContentUi.System -> SystemBubble(text = content.text)

                ChatContentUi.Unsupported -> TextBubble(
                    text = stringResource(R.string.message_fallback),
                    bubbleColor = bubbleColor,
                    textColor = textColor,
                    shape = bubbleShape,
                )
            }
            MessageMeta(message, now)
        }
    }

    if (message.mine) {
        if (isGroup) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.you),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    bubble()
                }
                Spacer(Modifier.width(8.dp))
                UserAvatar(imageRes = AvatarCatalog.self, size = 40.dp)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                bubble()
            }
        }
        return
    }

    val peerName = message.senderName ?: if (isGroup) {
        stringResource(R.string.member)
    } else {
        title
    }
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        if (message.showHeader) {
            UserAvatar(
                imageRes = AvatarCatalog.forTitle(peerName, isGroup = false),
                size = 40.dp,
            )
        } else {
            Spacer(Modifier.width(40.dp))
        }
        Column(
            modifier = Modifier
                .padding(start = 8.dp)
                .fillMaxWidth(),
        ) {
            if (message.showHeader && peerName.isNotBlank()) {
                Text(
                    text = peerName,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            bubble()
        }
    }
}

@Composable
private fun SystemBubble(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = SurfaceGray,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.padding(vertical = 6.dp),
        ) {
            Text(
                text = text,
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun TextBubble(
    text: String,
    bubbleColor: Color,
    textColor: Color,
    shape: RoundedCornerShape,
) {
    Surface(
        color = bubbleColor,
        shape = shape,
        modifier = Modifier.widthIn(max = 260.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun ImageMessage(
    content: ChatContentUi.Images,
    mine: Boolean,
    bubbleShape: RoundedCornerShape,
    textColor: Color,
    mediaUrl: (String) -> String,
    onPreviewImage: (Any) -> Unit,
) {
    if (!content.text.isNullOrBlank()) {
        TextBubble(
            text = content.text,
            bubbleColor = if (mine) Teal else BubbleIn,
            textColor = textColor,
            shape = bubbleShape,
        )
        Spacer(Modifier.height(4.dp))
    }
    Surface(
        color = if (mine) Teal.copy(alpha = 0.12f) else BubbleIn,
        shape = RoundedCornerShape(16.dp),
    ) {
        ImageGrid(
            images = content.images,
            mediaUrl = mediaUrl,
            onPreviewImage = onPreviewImage,
            modifier = Modifier.padding(4.dp),
        )
    }
}

@Composable
private fun ImageGrid(
    images: List<ChatImageUi>,
    mediaUrl: (String) -> String,
    onPreviewImage: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (images.isEmpty()) {
        return
    }
    if (images.size == 1) {
        val image = images.first()
        val ratio = image.aspectRatio()
        val maxWidth = 220.dp
        val maxHeight = 280.dp
        val width = (maxHeight * ratio).coerceAtMost(maxWidth)
        val height = (width / ratio).coerceAtMost(maxHeight)
        GridImage(
            image = image,
            mediaUrl = mediaUrl,
            onPreviewImage = onPreviewImage,
            modifier = modifier.size(width, height),
        )
        return
    }
    val twoColumns = images.size == 2 || images.size == 4
    val columns = if (twoColumns) 2 else 3
    val cell = if (twoColumns) 104.dp else 68.dp
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        images.chunked(columns).forEach { rowImages ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                rowImages.forEach { image ->
                    GridImage(
                        image = image,
                        mediaUrl = mediaUrl,
                        onPreviewImage = onPreviewImage,
                        modifier = Modifier.size(cell),
                    )
                }
            }
        }
    }
}

@Composable
private fun GridImage(
    image: ChatImageUi,
    mediaUrl: (String) -> String,
    onPreviewImage: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    val model = image.model(mediaUrl)
    val imageModifier = modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable(enabled = model != null) {
            model?.let(onPreviewImage)
        }
    if (model == null) {
        ImagePlaceholder(modifier = imageModifier)
        return
    }
    SubcomposeAsyncImage(
        model = model,
        contentDescription = stringResource(R.string.image_message),
        contentScale = ContentScale.Crop,
        modifier = imageModifier,
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
            is AsyncImagePainter.State.Error -> ImagePlaceholder(modifier = Modifier.fillMaxSize(), error = true)
            else -> ImagePlaceholder(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ImagePlaceholder(modifier: Modifier = Modifier, error: Boolean = false) {
    Box(
        modifier = modifier
            .background(SurfaceGray)
            .fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (error) Icons.Outlined.BrokenImage else Icons.Outlined.Image,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun VoiceBubble(
    messageId: String,
    content: ChatContentUi.Voice,
    mine: Boolean,
    shape: RoundedCornerShape,
    playing: Boolean,
    onPlayVoice: (String, String?) -> Unit,
) {
    val textColor = if (mine) Color.White else TextPrimary
    val seconds = voiceDurationSeconds(content.durationMs)
    val bubbleWidth = (VOICE_MIN_WIDTH_DP +
        seconds.coerceAtMost(VOICE_MAX_SCALE_SECONDS) * VOICE_WIDTH_PER_SECOND_DP)
        .coerceAtMost(VOICE_MAX_WIDTH_DP)
        .dp
    Surface(
        color = if (mine) Teal else BubbleIn,
        shape = shape,
        modifier = Modifier
            .width(bubbleWidth)
            .clickable(enabled = content.fileId != null) {
                onPlayVoice(messageId, content.fileId)
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (mine) {
                VoiceDurationLabel(seconds = seconds, color = textColor)
                VoiceWaveIcon(color = textColor, playing = playing, mirrored = true)
            } else {
                VoiceWaveIcon(color = textColor, playing = playing, mirrored = false)
                VoiceDurationLabel(seconds = seconds, color = textColor)
            }
        }
    }
}

@Composable
private fun VoiceDurationLabel(seconds: Int, color: Color) {
    Text(
        text = "$seconds''",
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun VoiceWaveIcon(color: Color, playing: Boolean, mirrored: Boolean) {
    val alpha = if (playing) {
        val transition = rememberInfiniteTransition(label = "voice-wave-playing")
        val pulse by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 450), RepeatMode.Reverse),
            label = "voice-wave-alpha",
        )
        pulse
    } else {
        0.75f
    }
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val centerY = size.height / 2f
        val baseX = if (mirrored) size.width - 4.dp.toPx() else 4.dp.toPx()
        val startAngle = if (mirrored) 130f else -50f
        val radii = floatArrayOf(4.dp.toPx(), 7.5.dp.toPx(), 11.dp.toPx())
        radii.forEach { radius ->
            drawArc(
                color = color.copy(alpha = alpha),
                startAngle = startAngle,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(baseX - radius, centerY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = stroke,
            )
        }
    }
}

@Composable
private fun MessageMeta(message: ChatMessageUi, now: LocalDateTime) {
    val timestamp = message.timestamp
    when {
        message.status == MessageStatus.Failed -> Text(
            text = stringResource(R.string.failed),
            color = UnreadRed,
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 3.dp),
        )

        message.status == MessageStatus.Sending -> Text(
            text = stringResource(R.string.sending),
            color = TextSecondary,
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 3.dp),
        )

        message.showTime && timestamp != null -> Text(
            text = ChatTimeFormat.format(timestamp, now),
            color = TextSecondary,
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

@Composable
private fun ChatInputBar(
    recording: RecordingUiState,
    onSend: (String) -> Unit,
    onSendImages: (List<Uri>, String?) -> Unit,
    onRecordStart: () -> Boolean,
    onRecordStop: (Boolean) -> Unit,
    onRecordCancelArmed: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var mode by rememberSaveable { mutableStateOf(InputMode.Text) }
    var panel by rememberSaveable { mutableStateOf(InputPanel.None) }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val hideKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        Unit
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (!granted) {
            Toast.makeText(context, R.string.voice_permission_denied, Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onSendImages(uris, input.text.takeIf { it.isNotBlank() })
            input = TextFieldValue("")
            panel = InputPanel.None
            mode = InputMode.Text
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        TakePictureWithGrant()
    ) { saved ->
        val uri = cameraUri
        cameraUri = null
        if (saved && uri != null) {
            onSendImages(listOf(uri), input.text.takeIf { it.isNotBlank() })
            input = TextFieldValue("")
            panel = InputPanel.None
            mode = InputMode.Text
        }
    }

    val openGallery = {
        panel = InputPanel.None
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
    val openCamera = {
        panel = InputPanel.None
        try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(dir, "camera_" + UUID.randomUUID() + ".jpg")
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            cameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(context, R.string.camera_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val insertEmoji: (String) -> Unit = { emoji ->
        val start = input.selection.min
        val end = input.selection.max
        val text = input.text.replaceRange(start, end, emoji)
        input = TextFieldValue(text = text, selection = TextRange(start + emoji.length))
    }
    val toggleMode: () -> Unit = {
        if (mode == InputMode.Voice) {
            mode = InputMode.Text
        } else {
            mode = InputMode.Voice
            panel = InputPanel.None
            hideKeyboard()
        }
    }
    val toggleEmoji: () -> Unit = {
        mode = InputMode.Text
        val next = if (panel == InputPanel.Emoji) InputPanel.None else InputPanel.Emoji
        panel = next
        if (next != InputPanel.None) {
            hideKeyboard()
        }
    }
    val togglePlus: () -> Unit = {
        mode = InputMode.Text
        val next = if (panel == InputPanel.Plus) InputPanel.None else InputPanel.Plus
        panel = next
        if (next != InputPanel.None) {
            hideKeyboard()
        }
    }
    val sendText: () -> Unit = {
        onSend(input.text)
        input = TextFieldValue("")
        panel = InputPanel.None
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceGray)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
        if (recording is RecordingUiState.Recording) {
            RecordingOverlay(recording)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            ModeToggleButton(
                voiceMode = mode == InputMode.Voice,
                onClick = toggleMode,
            )
            Spacer(Modifier.width(4.dp))
            if (mode == InputMode.Voice) {
                HoldToTalkButton(
                    active = recording is RecordingUiState.Recording,
                    micGranted = micGranted,
                    onRequestPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onRecordStart = onRecordStart,
                    onRecordStop = onRecordStop,
                    onRecordCancelArmed = onRecordCancelArmed,
                    modifier = Modifier.weight(1f),
                )
            } else {
                MessageInputField(
                    value = input,
                    onValueChange = { input = it },
                    onFocused = { panel = InputPanel.None },
                    onSend = sendText,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.width(4.dp))
            InputBarIconButton(
                icon = Icons.Outlined.EmojiEmotions,
                contentDescription = stringResource(R.string.emoji),
                active = panel == InputPanel.Emoji,
                onClick = toggleEmoji,
            )
            Spacer(Modifier.width(4.dp))
            InputBarIconButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.more),
                active = panel == InputPanel.Plus,
                onClick = togglePlus,
            )
        }
        AnimatedVisibility(visible = panel == InputPanel.Emoji) {
            EmojiPanel(onEmoji = insertEmoji)
        }
        AnimatedVisibility(visible = panel == InputPanel.Plus) {
            AttachmentPanel(onGallery = openGallery, onCamera = openCamera)
        }
    }
}

@Composable
private fun ModeToggleButton(voiceMode: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(1.2.dp, TextPrimary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (voiceMode) Icons.Outlined.Keyboard else Icons.Outlined.GraphicEq,
                contentDescription = stringResource(
                    if (voiceMode) R.string.input_text else R.string.input_voice
                ),
                tint = TextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MessageInputField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onFocused: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputStyle = TextStyle(color = TextPrimary, fontSize = 14.sp, lineHeight = 18.sp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(42.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .border(1.dp, Divider, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = inputStyle,
            cursorBrush = SolidColor(Teal),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { if (it.isFocused) onFocused() },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.message_hint),
                            color = TextSecondary,
                            style = inputStyle,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (value.text.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(Teal, CircleShape)
                    .clickable(onClick = onSend),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.send),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun InputBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Teal else TextPrimary,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun HoldToTalkButton(
    active: Boolean,
    micGranted: Boolean,
    onRequestPermission: () -> Unit,
    onRecordStart: () -> Boolean,
    onRecordStop: (Boolean) -> Unit,
    onRecordCancelArmed: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .border(1.dp, Divider, RoundedCornerShape(10.dp))
            .pointerInput(micGranted) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!micGranted) {
                        onRequestPermission()
                        return@awaitEachGesture
                    }
                    if (!onRecordStart()) {
                        return@awaitEachGesture
                    }
                    var cancelArmed = false
                    var totalDy = 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        totalDy += change.position.y - change.previousPosition.y
                        val armed = totalDy < -CANCEL_DRAG_PX
                        if (armed != cancelArmed) {
                            cancelArmed = armed
                            onRecordCancelArmed(armed)
                        }
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                    }
                    onRecordStop(cancelArmed)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.hold_to_talk),
            color = if (active) Teal else TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun EmojiPanel(onEmoji: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceGray),
    ) {
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
        LazyVerticalGrid(
            columns = GridCells.Fixed(EMOJI_COLUMNS),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            items(EMOJIS.size, key = { it }) { index ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clickable { onEmoji(EMOJIS[index]) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = EMOJIS[index], fontSize = 22.sp)
                }
            }
        }
    }
}

@Composable
private fun AttachmentPanel(onGallery: () -> Unit, onCamera: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceGray),
    ) {
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            AttachmentTile(
                icon = Icons.Outlined.PhotoLibrary,
                label = stringResource(R.string.attach_gallery),
                onClick = onGallery,
            )
            AttachmentTile(
                icon = Icons.Outlined.PhotoCamera,
                label = stringResource(R.string.attach_camera),
                onClick = onCamera,
            )
        }
    }
}

@Composable
private fun AttachmentTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color.White, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun RecordingOverlay(recording: RecordingUiState.Recording) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(UnreadRed, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (recording.cancelArmed) R.string.voice_release_cancel else R.string.voice_recording
                ),
                color = if (recording.cancelArmed) UnreadRed else TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatElapsed(recording.elapsedMs),
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun ImagePreviewDialog(model: Any, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = stringResource(R.string.image_preview),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                    is AsyncImagePainter.State.Error -> Icon(
                        imageVector = Icons.Outlined.BrokenImage,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )

                    else -> CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                }
            }
        }
    }
}

private fun ChatImageUi.model(mediaUrl: (String) -> String): Any? =
    localFile ?: localUri ?: fileId?.let(mediaUrl)

private fun ChatImageUi.aspectRatio(): Float {
    if (width <= 0 || height <= 0) {
        return DEFAULT_ASPECT_RATIO
    }
    return (width.toFloat() / height.toFloat()).coerceIn(0.4f, 3f)
}

private fun voiceDurationSeconds(durationMs: Int): Int =
    (durationMs / 1000f).roundToInt().coerceAtLeast(1)

private fun formatElapsed(elapsedMs: Long): String {
    val totalSeconds = (elapsedMs / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

private const val DEFAULT_ASPECT_RATIO = 4f / 3f
private const val MAX_IMAGES = 9
private const val EMOJI_COLUMNS = 8
private const val CANCEL_DRAG_PX = 80f
private const val VOICE_MIN_WIDTH_DP = 68f
private const val VOICE_WIDTH_PER_SECOND_DP = 2.4f
private const val VOICE_MAX_WIDTH_DP = 200f
private const val VOICE_MAX_SCALE_SECONDS = 60

private enum class InputMode { Text, Voice }

private enum class InputPanel { None, Emoji, Plus }

private val EMOJIS = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
    "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰",
    "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜",
    "🤪", "🤨", "🧐", "🤓", "😎", "🥳", "😏", "😒",
    "😞", "😔", "😟", "😕", "🙁", "😣", "😖", "😫",
    "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬",
    "👍", "👎", "👏", "🙏", "💪", "👌", "✌️", "🤞",
    "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
    "🎉", "🎊", "🔥", "✨", "⭐", "🌹", "☀️", "🌙",
)
