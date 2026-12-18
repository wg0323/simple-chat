package com.simplechat.app.feature.moments

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun MockPhotoArt(
    scene: MockPhotoScene,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    showIcon: Boolean = true,
) {
    Box(modifier = modifier.background(Brush.linearGradient(scene.colors))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = scene.accent.copy(alpha = 0.18f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.78f, size.height * 0.22f),
            )
            drawCircle(
                color = scene.accent.copy(alpha = 0.12f),
                radius = size.minDimension * 0.32f,
                center = Offset(size.width * 0.2f, size.height * 0.75f),
            )
            val hill = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.72f)
                quadraticTo(size.width * 0.28f, size.height * 0.58f, size.width * 0.55f, size.height * 0.7f)
                quadraticTo(size.width * 0.8f, size.height * 0.8f, size.width, size.height * 0.65f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(hill, scene.accent.copy(alpha = 0.16f))
        }
        if (showIcon) {
            Icon(
                imageVector = scene.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(iconSize),
            )
        }
    }
}
