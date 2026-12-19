package com.simplechat.app.data.model

data class StartCallBody(val conversationId: String)

data class CallDto(
    val id: String? = null,
    val conversationId: String? = null,
    val callerId: String? = null,
    val calleeId: String? = null,
    val status: Int = 0,
    val acceptTime: String? = null,
    val endTime: String? = null,
    val createTime: String? = null,
)

data class CallTokenDto(
    val url: String? = null,
    val roomName: String? = null,
    val token: String? = null,
    val expiresInSeconds: Int = 0,
)

data class CallInviteDto(
    val callId: String? = null,
    val conversationId: String? = null,
    val callerId: String? = null,
    val callerName: String? = null,
    val callerAvatarFileId: String? = null,
    val expireAt: Long = 0L,
)

object CallStatus {
    const val RINGING = 1
    const val ACTIVE = 2
    const val ENDED = 3
    const val REJECTED = 4
    const val CANCELED = 5
    const val TIMEOUT = 6
}
