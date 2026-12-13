package com.simplechat.app.data.model

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * 消息 content JSON 的领域模型。服务端只存字符串，类型与结构由客户端约定。
 */
sealed interface MessageContent {

    data class Text(val text: String) : MessageContent

    data class Images(val images: List<MessageImage>, val text: String?) : MessageContent

    data class Voice(val fileId: String, val durationMs: Int) : MessageContent

    data class System(val text: String) : MessageContent

    data object Unknown : MessageContent
}

data class MessageImage(val fileId: String, val width: Int, val height: Int)

data class ImageMessagePayload(val images: List<MessageImage>, val text: String? = null)

data class VoiceMessagePayload(val fileId: String, val durationMs: Int)

object MessageContentParser {

    fun parse(type: Int, raw: String?): MessageContent {
        if (raw.isNullOrBlank()) {
            return MessageContent.Unknown
        }
        if (type == TYPE_SYSTEM) {
            val text = parseObject(raw)?.let { string(it, "text") } ?: raw
            return MessageContent.System(text)
        }
        val json = parseObject(raw) ?: return if (type == TYPE_TEXT) {
            MessageContent.Text(raw)
        } else {
            MessageContent.Unknown
        }
        return when (type) {
            TYPE_TEXT -> {
                val images = images(json)
                val text = string(json, "text")
                when {
                    images.isNotEmpty() -> MessageContent.Images(images, text)
                    text != null -> MessageContent.Text(text)
                    else -> MessageContent.Unknown
                }
            }

            TYPE_IMAGE -> {
                val images = images(json)
                if (images.isEmpty()) {
                    MessageContent.Unknown
                } else {
                    MessageContent.Images(images, string(json, "text"))
                }
            }

            TYPE_VOICE -> {
                val fileId = string(json, "fileId")
                if (fileId == null) {
                    MessageContent.Unknown
                } else {
                    MessageContent.Voice(fileId, int(json, "durationMs"))
                }
            }

            else -> string(json, "text")?.let { MessageContent.Text(it) } ?: MessageContent.Unknown
        }
    }

    private fun parseObject(raw: String): JsonObject? {
        return try {
            JsonParser.parseString(raw).takeIf { it.isJsonObject }?.asJsonObject
        } catch (_: Exception) {
            null
        }
    }

    private fun images(json: JsonObject): List<MessageImage> {
        val array = try {
            json.getAsJsonArray("images")
        } catch (_: Exception) {
            null
        } ?: return emptyList()
        return array.mapNotNull { element ->
            val item = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val fileId = string(item, "fileId") ?: return@mapNotNull null
            MessageImage(fileId = fileId, width = int(item, "width"), height = int(item, "height"))
        }
    }

    private fun string(json: JsonObject, name: String): String? {
        val value = json.get(name) ?: return null
        if (value.isJsonNull) {
            return null
        }
        return try {
            value.asString.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun int(json: JsonObject, name: String): Int {
        val value = json.get(name) ?: return 0
        if (value.isJsonNull) {
            return 0
        }
        return try {
            value.asInt.coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    const val TYPE_TEXT = 1
    const val TYPE_IMAGE = 2
    const val TYPE_VOICE = 3
    const val TYPE_SYSTEM = 4
}
