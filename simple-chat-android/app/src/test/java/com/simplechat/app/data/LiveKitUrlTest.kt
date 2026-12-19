package com.simplechat.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveKitUrlTest {

    @Test
    fun should_rewriteLoopbackToServerHost_when_urlUsesLocalhost() {
        assertEquals(
            "ws://192.168.0.150:7880",
            normalizeLiveKitUrl("ws://127.0.0.1:7880", "192.168.0.150"),
        )
        assertEquals(
            "ws://192.168.0.150:7880/rtc",
            normalizeLiveKitUrl("ws://localhost:7880/rtc", "192.168.0.150"),
        )
    }

    @Test
    fun should_keepUrlUnchanged_when_urlUsesLanHostOrWss() {
        assertEquals(
            "ws://192.168.0.150:7880",
            normalizeLiveKitUrl("ws://192.168.0.150:7880", "192.168.0.150"),
        )
        assertEquals(
            "wss://livekit.example.com",
            normalizeLiveKitUrl("wss://livekit.example.com", "192.168.0.150"),
        )
    }

    @Test
    fun should_returnRawUrl_when_urlInvalid() {
        assertEquals("not-a-url", normalizeLiveKitUrl("not-a-url", "192.168.0.150"))
    }
}
