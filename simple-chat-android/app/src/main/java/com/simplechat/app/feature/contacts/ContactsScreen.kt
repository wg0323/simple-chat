package com.simplechat.app.feature.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.CircleIconButton
import com.simplechat.app.ui.components.DarkTopBar
import com.simplechat.app.ui.components.SheetHandle
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary

@Composable
fun ContactsRoute(container: AppContainer) {
    val viewModel: ContactsViewModel = viewModel(factory = ContactsViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    ContactsScreen(state = state, onRetry = viewModel::retry)
}

@Composable
fun ContactsScreen(
    state: ContactsUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkTopBar(
            title = stringResource(R.string.contacts_title),
            leading = {
                CircleIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search),
                    onClick = {},
                )
            },
            trailing = {
                CircleIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.add),
                    onClick = {},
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
                Box(modifier = Modifier.weight(1f)) {
                    when (state) {
                        ContactsUiState.Loading -> Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
                        }

                        is ContactsUiState.Error -> Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = state.message, color = TextSecondary, fontSize = 12.sp)
                                TextButton(onClick = onRetry) {
                                    Text(text = stringResource(R.string.retry), color = Teal)
                                }
                            }
                        }

                        is ContactsUiState.Ready -> {
                            val grouped = remember(state.friends) {
                                state.friends
                                    .sortedBy { displayName(it).lowercase() }
                                    .groupBy { displayName(it).firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
                                    .toSortedMap()
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                item(key = "my-contact") {
                                    Text(
                                        text = stringResource(R.string.my_contact),
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 8.dp),
                                    )
                                }
                                if (state.friends.isEmpty()) {
                                    item {
                                        Text(
                                            text = stringResource(R.string.no_friends),
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                        )
                                    }
                                } else {
                                    grouped.forEach { (letter, friends) ->
                                        item(key = "section-$letter") {
                                            Text(
                                                text = letter,
                                                color = TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 6.dp),
                                            )
                                        }
                                        items(
                                            friends,
                                            key = { it.userId ?: it.username ?: it.hashCode().toString() },
                                        ) { friend ->
                                            FriendRow(friend)
                                        }
                                    }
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
private fun FriendRow(friend: FriendDto) {
    val name = displayName(friend)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 24.dp),
    ) {
        UserAvatar(
            imageRes = AvatarCatalog.forTitle(name, isGroup = false),
            size = 52.dp,
        )
        Column(
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
        ) {
            Text(
                text = name,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val signature = friend.signature?.takeIf { it.isNotBlank() }
            if (signature != null) {
                Text(
                    text = signature,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

private fun displayName(friend: FriendDto): String =
    friend.remark?.takeIf { it.isNotBlank() }
        ?: friend.nickname?.takeIf { it.isNotBlank() }
        ?: friend.username.orEmpty()
