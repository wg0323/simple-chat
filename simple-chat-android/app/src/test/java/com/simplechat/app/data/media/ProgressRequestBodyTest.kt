package com.simplechat.app.data.media

import okhttp3.MediaType.Companion.toMediaType
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProgressRequestBodyTest {

    @Test
    fun should_writeFileAndReportProgress_when_writeToCalled() {
        val file = File.createTempFile("progress-body-", ".mp4")
        try {
            val content = ByteArray(16 * 1024) { (it % 251).toByte() }
            file.writeBytes(content)
            val progress = mutableListOf<Int>()
            val body = ProgressRequestBody(file, "video/mp4".toMediaType()) { progress.add(it) }
            val buffer = Buffer()

            body.writeTo(buffer)

            assertArrayEquals(content, buffer.readByteArray())
            assertEquals(content.size.toLong(), body.contentLength())
            assertEquals("video/mp4", body.contentType().toString())
            assertEquals(0, progress.first())
            assertEquals(100, progress.last())
            assertTrue(progress.zipWithNext().all { (a, b) -> b >= a })
        } finally {
            file.delete()
        }
    }
}
