package com.simplechat.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MomentRepositoryTest {

    @Test
    fun should_formatContentDigest_when_bytesGiven() {
        val digest = MomentRepository.contentDigest("abc".toByteArray(Charsets.UTF_8))

        assertEquals("sha-256=:ungWv48Bz+pBQUDeXa4iI7ADYaOWF3qctBD/YfIAFa0=:", digest)
    }
}
