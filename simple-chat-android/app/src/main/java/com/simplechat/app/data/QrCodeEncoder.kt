package com.simplechat.app.data

import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

/**
 * 将二维码内容编码为模块点阵（含静区），供界面绘制；编码失败返回 null。
 */
object QrCodeEncoder {

    private const val QUIET_ZONE_MODULES = 4

    fun encode(content: String): Array<BooleanArray>? {
        if (content.isBlank()) {
            return null
        }
        return try {
            val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
            val matrix = Encoder.encode(content, ErrorCorrectionLevel.M, hints).matrix
            val size = matrix.width + QUIET_ZONE_MODULES * 2
            Array(size) { row ->
                BooleanArray(size) { col ->
                    val x = col - QUIET_ZONE_MODULES
                    val y = row - QUIET_ZONE_MODULES
                    x in 0 until matrix.width
                        && y in 0 until matrix.height
                        && matrix.get(x, y).toInt() == 1
                }
            }
        } catch (e: WriterException) {
            null
        }
    }
}
