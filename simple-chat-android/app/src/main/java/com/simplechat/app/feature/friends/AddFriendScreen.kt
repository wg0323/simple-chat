package com.simplechat.app.feature.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.model.UserDto
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.DarkBackHeader
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.IconCircle
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary

@Composable
fun AddFriendRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenQrScan: () -> Unit,
    onOpenMyQr: () -> Unit,
    onOpenNewFriends: () -> Unit,
) {
    val viewModel: AddFriendViewModel = viewModel(factory = AddFriendViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    AddFriendScreen(
        state = state,
        onBack = onBack,
        onSearch = viewModel::search,
        onOpenUser = onOpenUser,
        onOpenQrScan = onOpenQrScan,
        onOpenMyQr = onOpenMyQr,
        onOpenNewFriends = onOpenNewFriends,
    )
}

@Composable
fun AddFriendScreen(
    state: AddFriendUiState,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenQrScan: () -> Unit,
    onOpenMyQr: () -> Unit,
    onOpenNewFriends: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    var query by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkBackHeader(title = stringResource(R.string.friend_add_title), onBack = onBack)
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
            ) {
                SearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = {
                        if (state != AddFriendUiState.Loading) {
                            onSearch(query)
                        }
                    },
                )
                when (val current = state) {
                    AddFriendUiState.Idle -> Unit
                    AddFriendUiState.Loading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Teal, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }

                    is AddFriendUiState.Error -> Text(
                        text = current.message,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )

                    is AddFriendUiState.Ready -> {
                        if (current.users.isEmpty()) {
                            Text(
                                text = stringResource(R.string.friend_search_empty),
                                color = TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        } else {
                            current.users.forEach { user ->
                                val userId = user.id
                                if (userId != null) {
                                    SearchResultRow(user = user, onClick = { onOpenUser(userId) })
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = LightDivider, modifier = Modifier.padding(top = 8.dp))
                AddFriendEntryRow(
                    icon = Icons.Outlined.QrCodeScanner,
                    title = stringResource(R.string.friend_scan),
                    onClick = onOpenQrScan,
                )
                AddFriendEntryRow(
                    icon = Icons.Outlined.QrCode2,
                    title = stringResource(R.string.friend_my_qr),
                    onClick = onOpenMyQr,
                )
                AddFriendEntryRow(
                    icon = Icons.Outlined.PersonAdd,
                    title = stringResource(R.string.friend_new),
                    onClick = onOpenNewFriends,
                )
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .background(SurfaceGray, RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.friend_search_hint),
                        color = TextSecondary,
                        fontSize = 14.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(Teal),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        TextButton(onClick = onSearch) {
            Text(
                text = stringResource(R.string.friend_search_action),
                color = Teal,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    user: UserDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = user.nickname?.takeIf { it.isNotBlank() } ?: user.username.orEmpty()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
            val username = user.username?.takeIf { it.isNotBlank() }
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
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun AddFriendEntryRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(IconCircle, CircleShape),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Teal,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}
