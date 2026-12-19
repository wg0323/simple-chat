package com.simplechat.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.simplechat.app.data.QrCodeEncoder

/**
 * 绘制本地生成的二维码；内容为空或编码失败时不绘制。
 */
@Composable
fun QrCodeImage(
    content: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val matrix = remember(content) { QrCodeEncoder.encode(content) }
    if (matrix == null || matrix.isEmpty()) {
        return
    }
    Canvas(
        modifier = modifier
            .background(Color.White)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val columns = matrix.first().size
        val cell = minOf(size.width, size.height) / columns
        val left = (size.width - cell * columns) / 2f
        val top = (size.height - cell * matrix.size) / 2f
        matrix.forEachIndexed { row, cells ->
            cells.forEachIndexed { col, dark ->
                if (dark) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(left + col * cell, top + row * cell),
                        size = Size(cell + 0.5f, cell + 0.5f),
                    )
                }
            }
        }
    }
}
