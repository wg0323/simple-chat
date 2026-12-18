package com.simplechat.app.feature.moments

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.simplechat.app.R
import com.simplechat.app.ui.components.AvatarCatalog

/**
 * 静态演示用的图片场景：不依赖网络与图库，用渐变和图形模拟照片封面。
 */
enum class MockPhotoScene(
    val colors: List<Color>,
    val accent: Color,
    val aspectRatio: Float,
    val icon: ImageVector,
) {
    Sunset(
        colors = listOf(Color(0xFFFF8A65), Color(0xFFFFD180)),
        accent = Color(0xFFFFF3E0),
        aspectRatio = 4f / 3f,
        icon = Icons.Outlined.WbSunny,
    ),
    Sea(
        colors = listOf(Color(0xFF1E6FA8), Color(0xFF8FD3E8)),
        accent = Color.White,
        aspectRatio = 4f / 3f,
        icon = Icons.Outlined.Waves,
    ),
    City(
        colors = listOf(Color(0xFF2B2E63), Color(0xFFE07A5F)),
        accent = Color(0xFFFFE0B2),
        aspectRatio = 3f / 4f,
        icon = Icons.Outlined.LocationCity,
    ),
    Coffee(
        colors = listOf(Color(0xFF6B4226), Color(0xFFD8A47F)),
        accent = Color(0xFFFFF8E1),
        aspectRatio = 1f,
        icon = Icons.Outlined.LocalCafe,
    ),
    Flowers(
        colors = listOf(Color(0xFFE85D75), Color(0xFFFFC2D1)),
        accent = Color.White,
        aspectRatio = 1f,
        icon = Icons.Outlined.LocalFlorist,
    ),
    Mountain(
        colors = listOf(Color(0xFF2E4A62), Color(0xFFA7C6D9)),
        accent = Color.White,
        aspectRatio = 16f / 9f,
        icon = Icons.Outlined.Landscape,
    ),
    Night(
        colors = listOf(Color(0xFF0E1B33), Color(0xFF314A7A)),
        accent = Color(0xFFFFF8CD),
        aspectRatio = 4f / 3f,
        icon = Icons.Outlined.NightlightRound,
    ),
    Food(
        colors = listOf(Color(0xFFB5482A), Color(0xFFF4B183)),
        accent = Color(0xFFFFF3E0),
        aspectRatio = 1f,
        icon = Icons.Outlined.Restaurant,
    ),
}

sealed interface MomentMediaUi {
    val id: String

    data class Photo(
        override val id: String,
        val scene: MockPhotoScene,
    ) : MomentMediaUi

    data class Video(
        override val id: String,
        val scene: MockPhotoScene,
        val durationSeconds: Int,
    ) : MomentMediaUi
}

data class MomentCommentUi(
    val id: String,
    val author: String,
    val authorAvatarRes: Int,
    val content: String,
    val mine: Boolean = false,
)

data class MomentUi(
    val id: String,
    val authorName: String,
    val authorAvatarRes: Int,
    val text: String,
    val media: List<MomentMediaUi>,
    val timeLabel: String,
    val likeCount: Int,
    val liked: Boolean,
    val comments: List<MomentCommentUi>,
    val mine: Boolean,
)

data class PublishDraft(
    val text: String,
    val media: List<MomentMediaUi>,
)

fun sampleMoments(): List<MomentUi> = listOf(
    MomentUi(
        id = "moment-1",
        authorName = "Bobby",
        authorAvatarRes = R.drawable.avatar_borino,
        text = "周末去了海边，风很大，但天空真的很好看。🌊",
        media = listOf(
            MomentMediaUi.Photo("p-1-1", MockPhotoScene.Sea),
            MomentMediaUi.Photo("p-1-2", MockPhotoScene.Sunset),
            MomentMediaUi.Photo("p-1-3", MockPhotoScene.Night),
        ),
        timeLabel = "10 分钟前",
        likeCount = 12,
        liked = false,
        comments = listOf(
            MomentCommentUi("c-1-1", "Sabila", R.drawable.avatar_sabila, "太美了！下次带我一起"),
            MomentCommentUi("c-1-2", "Alice", AvatarCatalog.self, "👍 好看", mine = true),
            MomentCommentUi("c-1-3", "John", R.drawable.avatar_john, "这是哪片海？"),
            MomentCommentUi("c-1-4", "Alex", R.drawable.avatar_alex, "求定位"),
        ),
        mine = false,
    ),
    MomentUi(
        id = "moment-2",
        authorName = "Sabila",
        authorAvatarRes = R.drawable.avatar_sabila,
        text = "新入的咖啡豆，香气很治愈 ☕️",
        media = listOf(MomentMediaUi.Photo("p-2-1", MockPhotoScene.Coffee)),
        timeLabel = "1 小时前",
        likeCount = 8,
        liked = true,
        comments = listOf(
            MomentCommentUi("c-2-1", "Bobby", R.drawable.avatar_borino, "看起来不错"),
        ),
        mine = false,
    ),
    MomentUi(
        id = "moment-3",
        authorName = "Alex",
        authorAvatarRes = R.drawable.avatar_alex,
        text = "最近一直在路上，从清晨的山谷走到夜晚的城市。途中有潮湿的风、突然的阵雨，也有不期而遇的晚霞。慢下来之后才发现，很多风景不需要刻意寻找，拐个弯就在眼前。把这几张照片留在这里，提醒自己记得抬头看看天空，也记得给生活留一点空白。希望下一次出发，也能遇见这样温柔的黄昏。愿每次抬头，都有好天气。",
        media = listOf(
            MomentMediaUi.Photo("p-3-1", MockPhotoScene.Mountain),
            MomentMediaUi.Photo("p-3-2", MockPhotoScene.Night),
            MomentMediaUi.Photo("p-3-3", MockPhotoScene.Sea),
            MomentMediaUi.Photo("p-3-4", MockPhotoScene.City),
        ),
        timeLabel = "2 小时前",
        likeCount = 9,
        liked = false,
        comments = listOf(
            MomentCommentUi("c-3-1", "Sabila", R.drawable.avatar_sabila, "文案写得真好"),
        ),
        mine = false,
    ),
    MomentUi(
        id = "moment-4",
        authorName = "John",
        authorAvatarRes = R.drawable.avatar_john,
        text = "下班路上的十二秒夜景 🌃",
        media = listOf(MomentMediaUi.Video("p-4-1", MockPhotoScene.Night, 12)),
        timeLabel = "3 小时前",
        likeCount = 5,
        liked = false,
        comments = listOf(
            MomentCommentUi("c-4-1", "Alex", R.drawable.avatar_alex, "氛围感拉满"),
            MomentCommentUi("c-4-2", "Alice", AvatarCatalog.self, "好有感觉", mine = true),
        ),
        mine = false,
    ),
    MomentUi(
        id = "moment-5",
        authorName = "Alice",
        authorAvatarRes = AvatarCatalog.self,
        text = "把最近拍的照片整理了一下，记录生活里的小确幸 ✨",
        media = listOf(
            MomentMediaUi.Photo("p-5-1", MockPhotoScene.Sunset),
            MomentMediaUi.Photo("p-5-2", MockPhotoScene.Sea),
            MomentMediaUi.Photo("p-5-3", MockPhotoScene.Coffee),
            MomentMediaUi.Photo("p-5-4", MockPhotoScene.Flowers),
            MomentMediaUi.Photo("p-5-5", MockPhotoScene.City),
            MomentMediaUi.Photo("p-5-6", MockPhotoScene.Mountain),
            MomentMediaUi.Photo("p-5-7", MockPhotoScene.Night),
            MomentMediaUi.Photo("p-5-8", MockPhotoScene.Food),
            MomentMediaUi.Photo("p-5-9", MockPhotoScene.Sea),
        ),
        timeLabel = "昨天 21:15",
        likeCount = 16,
        liked = false,
        comments = listOf(
            MomentCommentUi("c-5-1", "Bobby", R.drawable.avatar_borino, "九宫格好评"),
            MomentCommentUi("c-5-2", "Sabila", R.drawable.avatar_sabila, "每一张都好看"),
        ),
        mine = true,
    ),
    MomentUi(
        id = "moment-6",
        authorName = "Alice",
        authorAvatarRes = AvatarCatalog.self,
        text = "今天也要好好生活。",
        media = emptyList(),
        timeLabel = "昨天 09:30",
        likeCount = 3,
        liked = false,
        comments = emptyList(),
        mine = true,
    ),
)
