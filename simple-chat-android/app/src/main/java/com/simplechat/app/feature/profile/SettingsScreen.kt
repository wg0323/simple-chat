package com.simplechat.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.data.Session
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.DarkTopBar
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.IconCircle
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(
    container: AppContainer,
    onOpenMyMoments: () -> Unit,
    onOpenMyQr: () -> Unit,
) {
    val session by container.sessionStore.session.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var showLogoutDialog by remember { mutableStateOf(false) }

    SettingsScreen(
        session = session,
        onLogoutClick = { showLogoutDialog = true },
        onOpenMyMoments = onOpenMyMoments,
        onOpenMyQr = onOpenMyQr,
    )

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(text = stringResource(R.string.logout_confirm_title)) },
            text = { Text(text = stringResource(R.string.logout_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        scope.launch { container.authRepository.logout() }
                    },
                ) {
                    Text(text = stringResource(R.string.logout), color = UnreadRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
fun SettingsScreen(
    session: Session?,
    onLogoutClick: () -> Unit,
    onOpenMyMoments: () -> Unit,
    onOpenMyQr: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkTopBar(title = stringResource(R.string.settings_title))
        Surface(
            color = SurfaceGray,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White),
                ) {
                    ProfileHeader(session = session, onOpenMyQr = onOpenMyQr)
                    SettingRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = stringResource(R.string.my_moments_title),
                        description = stringResource(R.string.settings_moments_desc),
                        onClick = onOpenMyMoments,
                    )
                    HorizontalDivider(color = LightDivider, thickness = 1.dp)
                    SettingRow(
                        icon = Icons.Outlined.Person,
                        title = stringResource(R.string.settings_account),
                        description = stringResource(R.string.settings_account_desc),
                        onClick = {},
                    )
                    SettingRow(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = stringResource(R.string.settings_chat),
                        description = stringResource(R.string.settings_chat_desc),
                        onClick = {},
                    )
                    SettingRow(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.notifications),
                        description = stringResource(R.string.settings_notifications_desc),
                        onClick = {},
                    )
                    SettingRow(
                        icon = Icons.Outlined.HelpOutline,
                        title = stringResource(R.string.settings_help),
                        description = stringResource(R.string.settings_help_desc),
                        onClick = {},
                    )
                    SettingRow(
                        icon = Icons.Outlined.Storage,
                        title = stringResource(R.string.settings_storage),
                        description = stringResource(R.string.settings_storage_desc),
                        onClick = {},
                    )
                    SettingRow(
                        icon = Icons.Outlined.PersonAdd,
                        title = stringResource(R.string.settings_invite),
                        description = null,
                        onClick = {},
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .height(56.dp)
                        .clickable(onClick = onLogoutClick),
                ) {
                    Text(
                        text = stringResource(R.string.logout),
                        color = TextPrimary,
                        fontSize = 16.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ProfileHeader(session: Session?, onOpenMyQr: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        UserAvatar(imageRes = AvatarCatalog.self, size = 60.dp)
        Column(
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
        ) {
            Text(
                text = session?.nickname?.takeIf { it.isNotBlank() } ?: session?.username.orEmpty(),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "@" + session?.username.orEmpty(),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        IconButton(onClick = onOpenMyQr) {
            Icon(
                imageVector = Icons.Outlined.QrCode2,
                contentDescription = stringResource(R.string.friend_my_qr),
                tint = TextPrimary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    description: String?,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(IconCircle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = TextSecondary,
                    fontSize = 12.sp,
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
