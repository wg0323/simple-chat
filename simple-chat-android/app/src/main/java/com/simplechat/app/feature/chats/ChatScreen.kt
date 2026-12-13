package com.simplechat.app.feature.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.BubbleIn
import com.simplechat.app.ui.theme.DatePill
import com.simplechat.app.ui.theme.NavBorder
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ChatRoute(
    container: AppContainer,
    conversationId: String,
    title: String,
    isGroup: Boolean,
    onBack: () -> Unit,
) {
    val viewModel: ChatViewModel = viewModel(
        factory = ChatViewModel.factory(container, conversationId, title, isGroup)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChatScreen(
        title = title,
        isGroup = isGroup,
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSend = viewModel::send,
        onLoadOlder = viewModel::loadOlder,
    )
}

@Composable
fun ChatScreen(
    title: String,
    isGroup: Boolean,
    state: ChatUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSend: (String) -> Unit,
    onLoadOlder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = false)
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
                    onLoadOlder = onLoadOlder,
                    modifier = Modifier.weight(1f),
                )
                ChatInputBar(onSend = onSend)
            }
        }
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
    onLoadOlder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var lastMessageId by remember { mutableStateOf<String?>(null) }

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
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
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
        itemsIndexed(state.messages, key = { _, message -> message.id }) { index, message ->
            val previousDate = state.messages.getOrNull(index - 1)?.timestamp?.toLocalDate()
            val messageDate = message.timestamp?.toLocalDate()
            Column {
                if (messageDate != null && messageDate != previousDate) {
                    DateSeparator(messageDate)
                }
                MessageBubble(message = message, title = title, isGroup = isGroup)
            }
        }
    }
}

@Composable
private fun DateSeparator(date: LocalDate) {
    val label = when (date) {
        LocalDate.now() -> stringResource(R.string.today)
        LocalDate.now().minusDays(1) -> stringResource(R.string.yesterday)
        else -> date.format(MONTH_DAY)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(color = DatePill, shape = RoundedCornerShape(6.dp)) {
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessageUi, title: String, isGroup: Boolean) {
    if (message.system) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                color = SurfaceGray,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.padding(vertical = 6.dp),
            ) {
                Text(
                    text = message.text,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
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
        Column(horizontalAlignment = Alignment.End) {
            Surface(
                color = bubbleColor,
                shape = bubbleShape,
                modifier = Modifier.widthIn(max = 260.dp),
            ) {
                Text(
                    text = message.text,
                    color = textColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
            MessageMeta(message)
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
                Spacer(Modifier.width(12.dp))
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
            Spacer(Modifier.width(62.dp))
        }
        Column(
            modifier = Modifier
                .padding(start = 22.dp)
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
private fun MessageMeta(message: ChatMessageUi) {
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

        message.showTime -> Text(
            text = message.timeLabel,
            color = TextSecondary,
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

@Composable
private fun ChatInputBar(onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val canSend = text.isNotBlank()
    val inputStyle = TextStyle(color = TextPrimary, fontSize = 12.sp, lineHeight = 16.sp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.AttachFile,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = inputStyle,
            cursorBrush = SolidColor(Teal),
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .background(SurfaceGray, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.isBlank()) {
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
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = Icons.Outlined.PhotoCamera,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(10.dp))
        if (canSend) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Teal, CircleShape)
                    .clickable {
                        onSend(text)
                        text = ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private val MONTH_DAY = DateTimeFormatter.ofPattern("MM/dd")
