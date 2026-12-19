package com.simplechat.app.data

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeEncoderTest {

    @Test
    fun should_encodeDecodableQrMatrix_when_contentIsFriendQr() {
        val content = FriendQrCode.CONTENT_PREFIX + "scf1.1001.1798000000.0.signature"
        val matrix = QrCodeEncoder.encode(content)

        assertNotNull(matrix)
        val size = matrix!!.size * DECODE_SCALE
        val bitmap = BinaryBitmap(
            GlobalHistogramBinarizer(RGBLuminanceSource(size, size, toScaledPixels(matrix)))
        )
        assertEquals(content, QRCodeReader().decode(bitmap).text)
    }

    @Test
    fun should_returnNull_when_contentIsBlank() {
        assertNull(QrCodeEncoder.encode(""))
        assertNull(QrCodeEncoder.encode("   "))
    }

    @Test
    fun should_keepSquareMatrixWithQuietZone_when_encoded() {
        val matrix = QrCodeEncoder.encode("hello")

        assertNotNull(matrix)
        assertTrue(matrix!!.isNotEmpty())
        assertTrue(matrix.all { it.size == matrix.size })
        assertTrue(matrix.first().none { it })
        assertTrue(matrix.last().none { it })
    }

    private fun toScaledPixels(matrix: Array<BooleanArray>): IntArray {
        val modules = matrix.size
        val size = modules * DECODE_SCALE
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dark = matrix[y / DECODE_SCALE][x / DECODE_SCALE]
                pixels[y * size + x] = if (dark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        }
        return pixels
    }

    private companion object {
        const val DECODE_SCALE = 4
    }
}
