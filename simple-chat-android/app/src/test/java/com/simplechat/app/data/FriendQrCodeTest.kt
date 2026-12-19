package com.simplechat.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendQrCodeTest {

    @Test
    fun should_extractToken_when_contentHasFriendPrefix() {
        val token = "scf1.1001.1798000000.0.signature"
        assertEquals(token, FriendQrCode.extractToken(FriendQrCode.CONTENT_PREFIX + token))
    }

    @Test
    fun should_returnNull_when_contentIsNotFriendQr() {
        assertNull(FriendQrCode.extractToken("https://example.com"))
        assertNull(FriendQrCode.extractToken("plain text"))
    }

    @Test
    fun should_returnNull_when_tokenIsBlank() {
        assertNull(FriendQrCode.extractToken(FriendQrCode.CONTENT_PREFIX))
        assertNull(FriendQrCode.extractToken(FriendQrCode.CONTENT_PREFIX + "   "))
    }
}
