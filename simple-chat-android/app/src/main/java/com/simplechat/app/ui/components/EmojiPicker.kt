package com.simplechat.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simplechat.app.R
import com.simplechat.app.ui.theme.LightDivider
import com.simplechat.app.ui.theme.SurfaceGray

private const val EMOJI_COLUMNS = 8

private val EMOJIS = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
    "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰",
    "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜",
    "🤪", "🤨", "🧐", "🤓", "😎", "🥳", "😏", "😒",
    "😞", "😔", "😟", "😕", "🙁", "😣", "😖", "😫",
    "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬",
    "👍", "👎", "👏", "🙏", "💪", "👌", "✌️", "🤞",
    "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
    "🎉", "🎊", "🔥", "✨", "⭐", "🌹", "☀️", "🌙",
)

/**
 * 共享 Emoji 面板：聊天输入与朋友圈评论共用。
 */
@Composable
fun EmojiPicker(
    onEmoji: (String) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceGray),
    ) {
        HorizontalDivider(color = LightDivider, thickness = 1.dp)
        LazyVerticalGrid(
            columns = GridCells.Fixed(EMOJI_COLUMNS),
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            items(EMOJIS.size, key = { it }) { index ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clickable { onEmoji(EMOJIS[index]) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = EMOJIS[index], fontSize = 22.sp)
                }
            }
        }
    }
}
