package com.simplechat.app.feature.friends

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.model.FriendRequestDto
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.DarkBackHeader
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary

@Composable
fun NewFriendsRoute(container: AppContainer, onBack: () -> Unit) {
    val viewModel: NewFriendsViewModel = viewModel(factory = NewFriendsViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.message.collect { text ->
            if (text != null) {
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                viewModel.clearMessage()
            }
        }
    }
    NewFriendsScreen(
        state = state,
        onBack = onBack,
        onSwitchType = viewModel::switchType,
        onRetry = viewModel::retry,
        onAccept = viewModel::accept,
        onReject = viewModel::reject,
    )
}

@Composable
fun NewFriendsScreen(
    state: NewFriendsUiState,
    onBack: () -> Unit,
    onSwitchType: (String) -> Unit,
    onRetry: () -> Unit,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    var selectedType by rememberSaveable { mutableStateOf(NewFriendsViewModel.TYPE_INCOMING) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkBackHeader(title = stringResource(R.string.friend_new_title), onBack = onBack)
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    FriendsTab(
                        label = stringResource(R.string.friend_new_incoming),
                        selected = selectedType == NewFriendsViewModel.TYPE_INCOMING,
                        onClick = {
                            selectedType = NewFriendsViewModel.TYPE_INCOMING
                            onSwitchType(NewFriendsViewModel.TYPE_INCOMING)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    FriendsTab(
                        label = stringResource(R.string.friend_new_outgoing),
                        selected = selectedType == NewFriendsViewModel.TYPE_OUTGOING,
                        onClick = {
                            selectedType = NewFriendsViewModel.TYPE_OUTGOING
                            onSwitchType(NewFriendsViewModel.TYPE_OUTGOING)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider(color = LightDivider)
                when (state) {
                    NewFriendsUiState.Loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
                    }

                    is NewFriendsUiState.Error -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text(text = state.message, color = TextSecondary, fontSize = 13.sp)
                        TextButton(onClick = onRetry) {
                            Text(text = stringResource(R.string.retry), color = Teal)
                        }
                    }

                    is NewFriendsUiState.Ready -> {
                        if (state.requests.isEmpty()) {
                            Text(
                                text = stringResource(
                                    if (selectedType == NewFriendsViewModel.TYPE_INCOMING) {
                                        R.string.friend_new_empty_incoming
                                    } else {
                                        R.string.friend_new_empty_outgoing
                                    }
                                ),
                                color = TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(
                                    items = state.requests,
                                    key = { request ->
                                        request.id ?: "${request.fromUser?.id}:${request.toUser?.id}:" +
                                            "${request.status}:${request.createTime}"
                                    },
                                ) { request ->
                                    RequestRow(
                                        request = request,
                                        isIncoming = state.type == NewFriendsViewModel.TYPE_INCOMING,
                                        processingId = state.processingId,
                                        onAccept = onAccept,
                                        onReject = onReject,
                                    )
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
private fun FriendsTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = label,
            color = if (selected) TextPrimary else TextSecondary,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .height(2.dp)
                .width(28.dp)
                .background(if (selected) Teal else Color.Transparent),
        )
    }
}

@Composable
private fun RequestRow(
    request: FriendRequestDto,
    isIncoming: Boolean,
    processingId: String?,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val user = if (isIncoming) request.fromUser else request.toUser
    val name = user?.nickname?.takeIf { it.isNotBlank() } ?: user?.username.orEmpty()
    val username = user?.username?.takeIf { it.isNotBlank() }
    val statusText = requestStatusText(request.status, isIncoming)
    val processing = processingId != null && processingId == request.id
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            UserAvatar(
                imageRes = AvatarCatalog.forTitle(name, isGroup = false),
                size = 48.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = name,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (username != null) {
                    Text(
                        text = "@$username",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val message = request.applyMessage?.takeIf { it.isNotBlank() }
                if (message != null) {
                    Text(
                        text = message,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (statusText != null) {
                    Text(
                        text = statusText,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            val requestId = request.id
            if (isIncoming && request.status == 0 && requestId != null) {
                if (processing) {
                    CircularProgressIndicator(
                        color = Teal,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onReject(requestId) },
                            shape = RoundedCornerShape(17.dp),
                            border = BorderStroke(1.dp, LightDivider),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.friend_new_reject),
                                color = TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        Button(
                            onClick = { onAccept(requestId) },
                            shape = RoundedCornerShape(17.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Teal,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.friend_new_accept),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = LightDivider, modifier = Modifier.padding(start = 76.dp))
    }
}

@Composable
private fun requestStatusText(status: Int, isIncoming: Boolean): String? = when {
    isIncoming && status == 0 -> stringResource(R.string.friend_new_status_incoming_pending)
    isIncoming && status == 1 -> stringResource(R.string.friend_new_status_accepted)
    isIncoming && status == 2 -> stringResource(R.string.friend_new_status_rejected)
    !isIncoming && status == 0 -> stringResource(R.string.friend_new_status_pending)
    !isIncoming && status == 1 -> stringResource(R.string.friend_new_status_accepted)
    !isIncoming && status == 2 -> stringResource(R.string.friend_new_status_rejected)
    else -> null
}
