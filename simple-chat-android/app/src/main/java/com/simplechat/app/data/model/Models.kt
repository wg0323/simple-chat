package com.simplechat.app.data.model

data class ApiEnvelope<T>(
    val code: Int = -1,
    val message: String? = null,
    val data: T? = null,
)

class ApiException(message: String) : Exception(message)

fun <T> ApiEnvelope<T>.requireData(): T {
    if (code != 0) {
        throw ApiException(message?.takeIf { it.isNotBlank() } ?: "请求失败（$code）")
    }
    return data ?: throw ApiException("响应缺少数据")
}

fun ApiEnvelope<*>.requireSuccess() {
    if (code != 0) {
        throw ApiException(message?.takeIf { it.isNotBlank() } ?: "请求失败（$code）")
    }
}

data class LoginRequest(
    val username: String,
    val password: String,
    val grantType: String = "password",
    val deviceId: String,
)

data class RegisterRequest(val username: String, val password: String, val nickname: String)

data class RefreshRequest(val refreshToken: String, val deviceId: String)

data class LoginResponse(
    val accessToken: String? = null,
    val tokenType: String? = null,
    val expiresIn: Int? = null,
    val refreshToken: String? = null,
    val user: LoginUserDto? = null,
)

data class LoginUserDto(
    val id: String? = null,
    val clientId: String? = null,
    val displayName: String? = null,
)

data class RefreshTokenResponse(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val tokenType: String? = null,
    val expiresIn: Int? = null,
)

data class UserDto(
    val id: String? = null,
    val username: String? = null,
    val nickname: String? = null,
    val avatarFileId: String? = null,
    val signature: String? = null,
    val relation: String? = null,
    val pendingRequestId: String? = null,
)

data class MessageDto(
    val id: String? = null,
    val conversationId: String? = null,
    val seq: String? = null,
    val senderId: String? = null,
    val type: Int = 1,
    val content: String? = null,
    val clientMsgId: String? = null,
    val createTime: String? = null,
)

data class ConversationDto(
    val id: String? = null,
    val type: Int = 1,
    val title: String? = null,
    val avatarFileId: String? = null,
    val lastMessage: MessageDto? = null,
    val unread: Int = 0,
    val lastSeq: String? = null,
    val lastReadSeq: String? = null,
    val lastMessageTime: String? = null,
)

data class SendMessageBody(
    val conversationId: String,
    val type: Int = 1,
    val content: String,
    val clientMsgId: String,
)

data class MediaDto(
    val id: String? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Int? = null,
    val url: String? = null,
    val durationMs: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
)

data class MarkReadBody(val seq: Long)

data class FriendDto(
    val userId: String? = null,
    val username: String? = null,
    val nickname: String? = null,
    val avatarFileId: String? = null,
    val signature: String? = null,
    val remark: String? = null,
)

data class MomentMediaDto(
    val mediaId: String? = null,
    val type: Int = 1,
    val posterFileId: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Int? = null,
)

data class MomentCommentDto(
    val id: String? = null,
    val momentId: String? = null,
    val userId: String? = null,
    val authorNickname: String? = null,
    val authorAvatarFileId: String? = null,
    val content: String? = null,
    val mine: Boolean = false,
    val createTime: String? = null,
)

data class MomentDto(
    val id: String? = null,
    val userId: String? = null,
    val authorNickname: String? = null,
    val authorAvatarFileId: String? = null,
    val content: String? = null,
    val mediaType: Int = 0,
    val mediaCount: Int = 0,
    val media: List<MomentMediaDto>? = null,
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val liked: Boolean = false,
    val mine: Boolean = false,
    val comments: List<MomentCommentDto>? = null,
    val createTime: String? = null,
)

data class MomentPageDto(
    val items: List<MomentDto>? = null,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
)

data class MomentLikeDto(
    val momentId: String? = null,
    val likeCount: Int = 0,
    val liked: Boolean = false,
)

data class MomentMediaRequest(
    val fileId: String,
    val type: String,
    val posterFileId: String? = null,
)

data class CreateMomentBody(
    val content: String,
    val media: List<MomentMediaRequest>,
)

data class CreateCommentBody(val content: String)

data class SendFriendRequestBody(
    val toUserId: String,
    val message: String? = null,
)

data class FriendRequestDto(
    val id: String? = null,
    val fromUser: UserDto? = null,
    val toUser: UserDto? = null,
    val applyMessage: String? = null,
    val status: Int = 0,
    val createTime: String? = null,
)

data class FriendQrCodeDto(
    val content: String? = null,
    val expiresAt: String? = null,
)

data class FriendQrProfileDto(
    val userId: String? = null,
    val username: String? = null,
    val nickname: String? = null,
    val avatarFileId: String? = null,
    val signature: String? = null,
    val relation: String? = null,
    val pendingRequestId: String? = null,
)
