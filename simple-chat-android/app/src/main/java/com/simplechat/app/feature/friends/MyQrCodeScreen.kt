package com.simplechat.app.feature.friends

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.DarkBackHeader
import com.simplechat.app.ui.components.QrCodeImage
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary
import com.simplechat.app.ui.theme.UnreadRed

@Composable
fun MyQrCodeRoute(container: AppContainer, onBack: () -> Unit) {
    val viewModel: MyQrCodeViewModel = viewModel(factory = MyQrCodeViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session by container.sessionStore.session.collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.message.collect { text ->
            if (text != null) {
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                viewModel.clearMessage()
            }
        }
    }
    MyQrCodeScreen(
        state = state,
        displayName = session?.nickname?.takeIf { it.isNotBlank() } ?: session?.username.orEmpty(),
        username = session?.username.orEmpty(),
        onBack = onBack,
        onRetry = viewModel::retry,
        onReset = viewModel::reset,
    )
}

@Composable
fun MyQrCodeScreen(
    state: MyQrCodeUiState,
    displayName: String,
    username: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    var showResetConfirm by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkBackHeader(title = stringResource(R.string.friend_qr_title), onBack = onBack)
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
            ) {
                UserAvatar(imageRes = AvatarCatalog.self, size = 64.dp)
                Text(
                    text = displayName,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp),
                )
                if (username.isNotBlank()) {
                    Text(
                        text = "@$username",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.height(24.dp))
                when (state) {
                    MyQrCodeUiState.Loading -> Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                    ) {
                        CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
                    }

                    is MyQrCodeUiState.Error -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                    ) {
                        Text(text = state.message, color = TextSecondary, fontSize = 13.sp)
                        TextButton(onClick = onRetry) {
                            Text(text = stringResource(R.string.retry), color = Teal)
                        }
                    }

                    is MyQrCodeUiState.Ready -> {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, LightDivider),
                            shadowElevation = 2.dp,
                        ) {
                            QrCodeImage(
                                content = state.content,
                                contentDescription = stringResource(R.string.friend_qr_desc),
                                modifier = Modifier
                                    .padding(16.dp)
                                    .size(240.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.friend_qr_hint),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 18.dp),
                        )
                        val expiry = formatExpiry(state.expiresAt)
                        if (expiry.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.friend_qr_valid_until, expiry),
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.friend_qr_expire_note),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            enabled = !state.resetting,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, Teal),
                            modifier = Modifier
                                .padding(top = 20.dp)
                                .height(44.dp),
                        ) {
                            if (state.resetting) {
                                CircularProgressIndicator(
                                    color = Teal,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.friend_qr_reset),
                                    color = Teal,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(text = stringResource(R.string.friend_qr_reset_confirm_title)) },
            text = { Text(text = stringResource(R.string.friend_qr_reset_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onReset()
                    },
                ) {
                    Text(text = stringResource(R.string.friend_qr_reset), color = UnreadRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(text = stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }
}

private fun formatExpiry(raw: String?): String {
    if (raw.isNullOrBlank()) {
        return ""
    }
    return raw.take(16).replace('T', ' ')
}
