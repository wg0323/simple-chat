package com.simplechat.app.data

import com.simplechat.app.data.model.ApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UserMessagesTest {

    @Test
    fun should_hideAddressAndPort_when_connectFails() {
        val error = ConnectException(
            "failed to connect to /192.168.0.150 (port 8080) from /192.168.0.148 (port 39868) after 10000ms"
        )

        val message = error.toUserMessage("加载失败")

        assertEquals("无法连接服务器，请检查网络或稍后重试", message)
        assertFalse(message.contains("192.168"))
        assertFalse(message.contains("8080"))
        assertFalse(message.contains("failed"))
    }

    @Test
    fun should_showTimeoutMessage_when_socketTimesOut() {
        assertEquals("连接服务器超时，请稍后重试", SocketTimeoutException("timeout").toUserMessage("加载失败"))
    }

    @Test
    fun should_showNetworkMessage_when_hostUnknown() {
        assertEquals("无法连接服务器，请检查网络", UnknownHostException("Unable to resolve host").toUserMessage("加载失败"))
    }

    @Test
    fun should_showNetworkMessage_when_ioFails() {
        assertEquals("网络连接失败，请检查网络或稍后重试", IOException("unexpected end of stream").toUserMessage("加载失败"))
    }

    @Test
    fun should_keepBusinessMessage_when_apiException() {
        assertEquals("二维码无效或已过期", ApiException("二维码无效或已过期").toUserMessage("加载失败"))
    }

    @Test
    fun should_useFallback_when_unexpectedException() {
        assertEquals("加载失败", IllegalStateException("boom").toUserMessage("加载失败"))
    }

    @Test
    fun should_useDefaultMessage_when_fallbackBlank() {
        assertEquals("操作失败，请重试", RuntimeException("boom").toUserMessage(" "))
    }
}
