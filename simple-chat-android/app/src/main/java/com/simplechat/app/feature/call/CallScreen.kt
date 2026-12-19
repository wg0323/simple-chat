package com.simplechat.app.feature.call

import android.Manifest
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simplechat.app.AppContainer
import com.simplechat.app.R
import com.simplechat.app.ui.components.AvatarCatalog
import com.simplechat.app.ui.components.StatusBarAppearance
import com.simplechat.app.ui.theme.Teal
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay
import livekit.org.webrtc.SurfaceViewRenderer
import kotlin.math.roundToInt

private val REQUIRED_PERMISSIONS = arrayOf(
    Manifest.permission.CAMERA,
    Manifest.permission.RECORD_AUDIO,
)

private const val FINISH_DELAY_MILLIS = 900L

private val IncomingSubtitleColor = Color(0xFFDBE8E6)
private val AcceptGreen = Color(0xFF1CB536)
private val EndRed = Color(0xFFEA3736)
private val ControlBackground = Color(0x33FFFFFF)
private val VolumeTrackColor = Color(0xFFD2D6E1)
private val BackdropTop = Color(0xFF1C3B35)
private val BackdropBottom = Color(0xFF000E08)
private val RemoteBackTint = Color(0xFF000E08)

private val VolumePillHeight = 162.dp
private val VolumeTrackHeight = 96.dp
private val VolumeKnobSize = 12.dp

@Composable
fun CallRoute(
    container: AppContainer,
    application: Application,
    role: String,
    callId: String?,
    conversationId: String?,
    title: String,
    callerName: String,
    onFinished: () -> Unit,
) {
    val viewModel: CallViewModel = viewModel(
        factory = CallViewModel.factory(application, container, role, callId, conversationId)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val room by viewModel.room.collectAsStateWithLifecycle()
    val localVideo by viewModel.localVideo.collectAsStateWithLifecycle()
    val remoteVideo by viewModel.remoteVideo.collectAsStateWithLifecycle()
    val muted by viewModel.muted.collectAsStateWithLifecycle()
    val cameraEnabled by viewModel.cameraEnabled.collectAsStateWithLifecycle()
    val reconnecting by viewModel.reconnecting.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()

    var permissionGranted by rememberSaveable { mutableStateOf(false) }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        permissionRequested = true
        val granted = REQUIRED_PERMISSIONS.all { permission -> result[permission] == true }
        permissionGranted = granted
        if (granted) {
            viewModel.onPermissionGranted()
        }
    }
    LaunchedEffect(Unit) {
        if (role == CallViewModel.ROLE_CALLER) {
            permissionLauncher.launch(REQUIRED_PERMISSIONS)
        }
    }
    BackHandler {
        viewModel.hangUp()
    }
    val terminal = state is CallUiState.Ended || state is CallUiState.Failed
    LaunchedEffect(terminal) {
        if (terminal) {
            delay(FINISH_DELAY_MILLIS)
            onFinished()
        }
    }
    val displayName = if (role == CallViewModel.ROLE_CALLEE) {
        callerName.ifBlank { title }
    } else {
        title
    }
    CallScreen(
        state = state,
        role = role,
        displayName = displayName,
        room = room,
        localVideo = localVideo,
        remoteVideo = remoteVideo,
        muted = muted,
        cameraEnabled = cameraEnabled,
        reconnecting = reconnecting,
        volume = volume,
        permissionDenied = permissionRequested && !permissionGranted,
        onRequestPermission = { permissionLauncher.launch(REQUIRED_PERMISSIONS) },
        onAccept = {
            if (permissionGranted) {
                viewModel.accept()
            } else {
                permissionLauncher.launch(REQUIRED_PERMISSIONS)
            }
        },
        onDecline = viewModel::decline,
        onHangUp = viewModel::hangUp,
        onToggleMic = viewModel::toggleMic,
        onToggleCamera = viewModel::toggleCamera,
        onVolumeChange = viewModel::setVolume,
    )
}

@Composable
fun CallScreen(
    state: CallUiState,
    role: String,
    displayName: String,
    room: Room?,
    localVideo: VideoTrack?,
    remoteVideo: VideoTrack?,
    muted: Boolean,
    cameraEnabled: Boolean,
    reconnecting: Boolean,
    volume: Float,
    permissionDenied: Boolean,
    onRequestPermission: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onHangUp: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarAppearance(useLightIcons = true)
    val isActive = state is CallUiState.Active
    val isIncoming = state is CallUiState.Incoming
    val isTerminal = state is CallUiState.Ended || state is CallUiState.Failed
    val showRemote = isActive && room != null && remoteVideo != null
    var showVolumePanel by rememberSaveable { mutableStateOf(true) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val screenHeight = maxHeight
        val displayNameAvatar = AvatarCatalog.forTitle(displayName, isGroup = false)

        if (showRemote && room != null && remoteVideo != null) {
            key(room, remoteVideo) {
                VideoTrackSurface(
                    track = remoteVideo,
                    room = room,
                    mirror = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            CallBackdrop(avatarRes = displayNameAvatar)
        }

        if (isActive) {
            BottomScrim(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(190.dp),
            )
        }

        if (!showRemote) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = screenHeight * 0.26f)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(displayNameAvatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(126.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = displayName,
                    color = Color.White,
                    fontSize = 25.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isTerminal) terminalText(state) else statusText(state, role),
                    color = IncomingSubtitleColor,
                    fontSize = 18.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (isActive) {
            val backTint = if (showRemote) RemoteBackTint else Color.White
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 14.dp, top = 6.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onHangUp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = backTint,
                    modifier = Modifier.size(24.dp),
                )
            }

            LocalPreview(
                room = room,
                localVideo = localVideo,
                cameraEnabled = cameraEnabled,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 16.dp, end = 24.dp)
                    .size(width = 86.dp, height = 98.dp),
            )

            if (showVolumePanel) {
                VolumePill(
                    volume = volume,
                    onVolumeChange = onVolumeChange,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 26.dp, y = screenHeight * 0.494f),
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(start = 27.dp, end = 27.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CallCircleButton(
                    icon = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = stringResource(
                        if (muted) R.string.call_unmute else R.string.call_mute
                    ),
                    background = ControlBackground,
                    onClick = onToggleMic,
                )
                CallCircleButton(
                    icon = Icons.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.call_volume),
                    background = if (showVolumePanel) Teal else ControlBackground,
                    onClick = { showVolumePanel = !showVolumePanel },
                )
                CallCircleButton(
                    icon = if (cameraEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                    contentDescription = stringResource(
                        if (cameraEnabled) R.string.call_camera_off else R.string.call_camera_on
                    ),
                    background = ControlBackground,
                    onClick = onToggleCamera,
                )
                CallCircleButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.call_hang_up),
                    background = EndRed,
                    onClick = onHangUp,
                )
            }

            if (reconnecting) {
                Text(
                    text = stringResource(R.string.call_reconnecting),
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp),
                )
            }
        }

        if (isIncoming) {
            IncomingControls(
                onDecline = onDecline,
                onAccept = onAccept,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 48.dp),
            )
        }

        val showOutgoingHangUp = !isActive && !isIncoming && !isTerminal
        if (showOutgoingHangUp) {
            CallCircleButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.call_hang_up),
                background = EndRed,
                size = 56.dp,
                onClick = onHangUp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 48.dp),
            )
        }

        if (permissionDenied && !isTerminal) {
            val bannerBottom = when {
                isActive -> 112.dp
                isIncoming -> 236.dp
                else -> 132.dp
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = bannerBottom)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.call_permission_required),
                    color = Color.White,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onRequestPermission) {
                    Text(text = stringResource(R.string.call_permission_grant), color = Teal)
                }
            }
        }
    }
}

@Composable
private fun CallBackdrop(avatarRes: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BackdropTop, BackdropBottom))),
    ) {
        Image(
            painter = painterResource(avatarRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.25f)
                .blur(36.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f)),
        )
    }
}

@Composable
private fun BottomScrim(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
            )
        )
    )
}

@Composable
private fun IncomingControls(
    onDecline: () -> Unit,
    onAccept: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.Start,
        ) {
            QuickAction(
                icon = Icons.Filled.CallEnd,
                label = stringResource(R.string.call_decline),
                onClick = onDecline,
            )
        }
        Spacer(Modifier.height(40.dp))
        SlideToAnswerPill(
            text = stringResource(R.string.call_slide_to_answer),
            onAccept = onAccept,
        )
    }
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(82.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 16.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun SlideToAnswerPill(
    text: String,
    onAccept: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillWidth = 275.dp
    val knobSize = 48.dp
    val knobInset = 6.dp
    val density = LocalDensity.current
    val maxDragPx = with(density) { (pillWidth - knobSize - knobInset * 2).toPx() }
    val baseOffsetPx = with(density) { knobInset.toPx() }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val currentOnAccept by rememberUpdatedState(onAccept)

    Box(
        modifier = modifier
            .width(pillWidth)
            .height(60.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Color.White.copy(alpha = 0.20f))
            .pointerInput(maxDragPx) {
                detectTapGestures(onTap = { currentOnAccept() })
            }
            .pointerInput(maxDragPx) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxDragPx)
                    },
                    onDragEnd = {
                        if (dragOffsetPx >= maxDragPx * 0.65f) {
                            currentOnAccept()
                        }
                        dragOffsetPx = 0f
                    },
                    onDragCancel = { dragOffsetPx = 0f },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 18.sp,
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((baseOffsetPx + dragOffsetPx).roundToInt(), 0) }
                .size(knobSize)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = null,
                tint = AcceptGreen,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun LocalPreview(
    room: Room?,
    localVideo: VideoTrack?,
    cameraEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.5.dp, Color.White, shape)
            .background(Color(0xFF1E1E1E)),
    ) {
        if (room != null && localVideo != null) {
            key(room, localVideo) {
                VideoTrackSurface(
                    track = localVideo,
                    room = room,
                    mirror = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Image(
                painter = painterResource(AvatarCatalog.self),
                contentDescription = stringResource(R.string.call_self_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (!cameraEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideocamOff,
                        contentDescription = stringResource(R.string.call_camera_on),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumePill(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(44.dp)
            .height(VolumePillHeight)
            .clip(RoundedCornerShape(22.dp))
            .background(ControlBackground)
            .padding(top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VolumeSlider(
            volume = volume,
            onVolumeChange = onVolumeChange,
            modifier = Modifier
                .width(44.dp)
                .height(VolumeTrackHeight),
        )
        Spacer(Modifier.height(10.dp))
        Icon(
            imageVector = Icons.Filled.VolumeUp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun VolumeSlider(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = volume.coerceIn(0f, 1f)
    val knobTop = (VolumeTrackHeight - VolumeKnobSize) * (1f - clamped)
    val knobCenterY = knobTop + VolumeKnobSize * 0.5f
    val fillHeight = (VolumeTrackHeight - knobCenterY).coerceAtLeast(0.dp)
    val currentOnChange by rememberUpdatedState(onVolumeChange)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    currentOnChange(1f - (offset.y / height).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        currentOnChange(1f - (offset.y / height).coerceIn(0f, 1f))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        currentOnChange(1f - (change.position.y / height).coerceIn(0f, 1f))
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(4.dp)
                .height(VolumeTrackHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(VolumeTrackColor),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(6.dp)
                .height(fillHeight)
                .clip(RoundedCornerShape(3.dp))
                .background(Teal),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = knobTop)
                .size(VolumeKnobSize)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
private fun statusText(state: CallUiState, role: String): String = when (state) {
    CallUiState.Idle, CallUiState.Starting ->
        stringResource(if (role == CallViewModel.ROLE_CALLER) R.string.call_calling else R.string.call_connecting)
    is CallUiState.Ringing -> stringResource(R.string.call_waiting)
    is CallUiState.Incoming -> stringResource(R.string.call_incoming_hint)
    CallUiState.Connecting -> stringResource(R.string.call_connecting)
    is CallUiState.Active -> stringResource(R.string.call_video)
    is CallUiState.Ended, is CallUiState.Failed -> ""
}

@Composable
private fun terminalText(state: CallUiState): String = when (state) {
    is CallUiState.Ended -> when (state.reason) {
        CallEndReason.PEER_REJECTED -> stringResource(R.string.call_ended_peer_rejected)
        CallEndReason.PEER_CANCELED -> stringResource(R.string.call_ended_peer_canceled)
        CallEndReason.PEER_HUNG_UP -> stringResource(R.string.call_ended_peer_hung_up)
        CallEndReason.TIMEOUT -> stringResource(R.string.call_ended_timeout)
        CallEndReason.LOCAL_HANG_UP -> stringResource(R.string.call_ended_local_hang_up)
    }
    is CallUiState.Failed ->
        state.message?.takeIf { it.isNotBlank() } ?: stringResource(R.string.call_failed)
    else -> ""
}

@Composable
private fun CallCircleButton(
    icon: ImageVector,
    contentDescription: String,
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun VideoTrackSurface(
    track: VideoTrack,
    room: Room,
    mirror: Boolean,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            SurfaceViewRenderer(context).apply {
                setMirror(mirror)
                setEnableHardwareScaler(true)
                room.initVideoRenderer(this)
                track.addRenderer(this)
            }
        },
        onRelease = { renderer ->
            try {
                track.removeRenderer(renderer)
            } finally {
                renderer.release()
            }
        },
    )
}
