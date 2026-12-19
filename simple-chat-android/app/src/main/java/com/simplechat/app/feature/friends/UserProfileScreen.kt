package com.simplechat.app.feature.friends

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.components.UserAvatar
import com.simplechat.app.ui.theme.Ink
import com.simplechat.app.ui.theme.SurfaceGray
import com.simplechat.app.ui.theme.Teal
import com.simplechat.app.ui.theme.TextPrimary
import com.simplechat.app.ui.theme.TextSecondary

@Composable
fun UserProfileRoute(
    container: AppContainer,
    userId: String,
    initialRelation: String?,
    pendingRequestId: String?,
    onBack: () -> Unit,
) {
    val viewModel: UserProfileViewModel = viewModel(
        key = "user-profile-$userId",
        factory = UserProfileViewModel.factory(container, userId, initialRelation, pendingRequestId),
    )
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
    UserProfileScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSubmit = viewModel::submit,
    )
}

@Composable
fun UserProfileScreen(
    state: UserProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        DarkBackHeader(title = stringResource(R.string.friend_profile_title), onBack = onBack)
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (state) {
                UserProfileUiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Teal, strokeWidth = 2.dp)
                }

                is UserProfileUiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = state.message, color = TextSecondary, fontSize = 13.sp)
                        TextButton(onClick = onRetry) {
                            Text(text = stringResource(R.string.retry), color = Teal)
                        }
                    }
                }

                is UserProfileUiState.Ready -> ProfileContent(state = state, onSubmit = onSubmit)
            }
        }
    }
}

@Composable
private fun ProfileContent(
    state: UserProfileUiState.Ready,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = state.nickname.takeIf { it.isNotBlank() } ?: state.username
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        UserAvatar(
            imageRes = AvatarCatalog.forTitle(name, isGroup = false),
            size = 96.dp,
        )
        Text(
            text = name,
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 14.dp),
        )
        if (state.username.isNotBlank()) {
            Text(
                text = "@" + state.username,
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (state.signature.isNotBlank()) {
            Text(
                text = state.signature,
                color = TextPrimary.copy(alpha = 0.8f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        Spacer(Modifier.height(32.dp))
        when (state.relation) {
            FriendRelationUi.NONE -> ActionButton(
                text = stringResource(R.string.friend_profile_add),
                enabled = !state.submitting,
                loading = state.submitting,
                onClick = onSubmit,
            )

            FriendRelationUi.REQUESTED -> ActionLabel(
                text = stringResource(R.string.friend_profile_requested),
            )

            FriendRelationUi.INCOMING -> ActionButton(
                text = stringResource(R.string.friend_profile_accept),
                enabled = !state.submitting,
                loading = state.submitting,
                onClick = onSubmit,
            )

            FriendRelationUi.FRIEND -> ActionLabel(
                text = stringResource(R.string.friend_profile_friend),
            )

            FriendRelationUi.SELF -> ActionLabel(
                text = stringResource(R.string.friend_profile_self),
            )
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Teal,
            contentColor = Color.White,
            disabledContainerColor = SurfaceGray,
            disabledContentColor = TextSecondary,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ActionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(SurfaceGray, RoundedCornerShape(24.dp)),
    ) {
        Text(
            text = text,
            color = TextSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
