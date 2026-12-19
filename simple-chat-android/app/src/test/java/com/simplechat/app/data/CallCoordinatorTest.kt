package com.simplechat.app.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallCoordinatorTest {

    private val coordinator = CallCoordinator(Gson())

    @Test
    fun should_storeIncomingInvite_when_callInviteReceived() {
        val data = """{"callId":"9001","conversationId":"2001","callerId":"1001",""" +
            """"callerName":"小明","callerAvatarFileId":null,"expireAt":1766124056000}"""

        coordinator.onSocketEvent(SocketEvent.CallEvent("call.invite", data))

        val invite = coordinator.currentIncoming()
        assertEquals("9001", invite?.callId)
        assertEquals("2001", invite?.conversationId)
        assertEquals("1001", invite?.callerId)
        assertEquals("小明", invite?.callerName)
        assertEquals(1766124056000L, invite?.expireAt)
    }

    @Test
    fun should_ignoreInvite_when_payloadMalformedOrMissingCallId() {
        coordinator.onSocketEvent(SocketEvent.CallEvent("call.invite", "not-json"))
        assertNull(coordinator.currentIncoming())

        coordinator.onSocketEvent(SocketEvent.CallEvent("call.invite", """{"callerName":"小明"}"""))
        assertNull(coordinator.currentIncoming())
    }

    @Test
    fun should_clearIncomingOnlyForMatchingCall_when_clearIncomingCalled() {
        val data = """{"callId":"9001","callerName":"小明"}"""
        coordinator.onSocketEvent(SocketEvent.CallEvent("call.invite", data))

        coordinator.clearIncoming("other-call")
        assertEquals("9001", coordinator.currentIncoming()?.callId)

        coordinator.clearIncoming("9001")
        assertNull(coordinator.currentIncoming())
    }
}
