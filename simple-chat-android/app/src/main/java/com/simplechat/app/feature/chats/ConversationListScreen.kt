package com.simplechat.app.feature.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.CircleIconButton
import com.simplechat.app.ui.components.DarkTopBar
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed

@Composable
fun ConversationListRoute(
    container: AppContainer,
    onOpenChat: (String, String, Boolean) -> Unit,
) {
    val viewModel: ConversationListViewModel = viewModel(
        factory = ConversationListViewModel.factory(container)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
    }
    ConversationListScreen(
        state = state,
        onRetry = viewModel::refresh,
        onOpenChat = onOpenChat,
    )
}

@Composable
fun ConversationListScreen(
    state: ConversationListUiState,
    onRetry: () -> Unit,
    onOpenChat: (String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkTopBar(
            title = stringResource(R.string.home_title),
            leading = {
                CircleIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search),
                    onClick = {},
                )
            },
            trailing = {
                UserAvatar(imageRes = AvatarCatalog.self, size = 44.dp)
            },
        )
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (state) {
                        ConversationListUiState.Loading -> CenterMessage {
                            CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
                        }

                        is ConversationListUiState.Error -> CenterMessage {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = state.message,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                )
                                TextButton(onClick = onRetry) {
                                    Text(text = stringResource(R.string.retry), color = Teal)
                                }
                            }
                        }

                        is ConversationListUiState.Ready -> {
                            if (state.items.isEmpty()) {
                                EmptyConversations()
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(state.items, key = { it.id }) { item ->
                                        ConversationRow(item = item, onClick = { onOpenChat(item.id, item.title, item.isGroup) })
                                    }
                                    item { Spacer(Modifier.height(12.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(item: ConversationItemUi, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Box {
            UserAvatar(imageRes = item.avatarRes, size = 46.dp, online = item.online)
            if (item.unread > 0) {
                UnreadBadge(
                    unread = item.unread,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = item.timeLabel,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(
                text = previewText(item.preview),
                color = TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun UnreadBadge(unread: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .background(UnreadRed, shape)
            .border(1.5.dp, Color.White, shape)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (unread > 99) "99+" else unread.toString(),
            color = Color.White,
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun previewText(preview: ConversationPreview): String = when (preview) {
    is ConversationPreview.Text -> preview.value
    ConversationPreview.Photo -> stringResource(R.string.photo_message)
    ConversationPreview.Voice -> stringResource(R.string.voice_message)
    ConversationPreview.Unknown -> stringResource(R.string.message_fallback)
}

@Composable
private fun CenterMessage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun EmptyConversations() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 48.dp),
    ) {
        Text(
            text = stringResource(R.string.no_conversations),
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.no_conversations_hint),
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
