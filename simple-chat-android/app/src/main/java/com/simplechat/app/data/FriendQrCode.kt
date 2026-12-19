package com.simplechat.app.data

/**
 * 好友二维码内容约定：应用内扫一扫只接受该前缀的二维码。
 */
object FriendQrCode {

    const val CONTENT_PREFIX = "simplechat://friend?token="

    fun extractToken(raw: String): String? {
        if (!raw.startsWith(CONTENT_PREFIX)) {
            return null
        }
        return raw.removePrefix(CONTENT_PREFIX).trim().takeIf { it.isNotEmpty() }
    }
}
