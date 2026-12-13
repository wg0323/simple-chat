package com.simplechat.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageContentParserTest {

    @Test
    fun should_parse_text_when_type_is_text() {
        val content = MessageContentParser.parse(1, """{"text":"hello"}""")

        assertEquals(MessageContent.Text("hello"), content)
    }

    @Test
    fun should_parse_images_and_caption_when_type_is_image() {
        val content = MessageContentParser.parse(
            2,
            """{"images":[{"fileId":"11","width":1600,"height":1200},{"fileId":"12","width":800,"height":600}],"text":"look"}""",
        )

        assertEquals(
            MessageContent.Images(
                images = listOf(
                    MessageImage("11", 1600, 1200),
                    MessageImage("12", 800, 600),
                ),
                text = "look",
            ),
            content,
        )
    }

    @Test
    fun should_parse_images_without_caption_when_text_missing() {
        val content = MessageContentParser.parse(
            2,
            """{"images":[{"fileId":"11","width":1600,"height":1200}]}""",
        )

        assertEquals(
            MessageContent.Images(listOf(MessageImage("11", 1600, 1200)), null),
            content,
        )
    }

    @Test
    fun should_parse_voice_when_type_is_voice() {
        val content = MessageContentParser.parse(3, """{"fileId":"21","durationMs":3200}""")

        assertEquals(MessageContent.Voice("21", 3200), content)
    }

    @Test
    fun should_parse_system_text_when_type_is_system() {
        val content = MessageContentParser.parse(4, """{"text":"群聊已创建"}""")

        assertEquals(MessageContent.System("群聊已创建"), content)
    }

    @Test
    fun should_fallback_to_raw_text_when_text_json_is_malformed() {
        val content = MessageContentParser.parse(1, "not-json")

        assertEquals(MessageContent.Text("not-json"), content)
    }

    @Test
    fun should_return_unknown_when_image_content_has_no_images() {
        val content = MessageContentParser.parse(2, """{"text":"missing images"}""")

        assertEquals(MessageContent.Unknown, content)
    }

    @Test
    fun should_return_unknown_when_voice_file_id_missing() {
        val content = MessageContentParser.parse(3, """{"durationMs":1000}""")

        assertEquals(MessageContent.Unknown, content)
    }

    @Test
    fun should_default_dimensions_to_zero_when_missing() {
        val content = MessageContentParser.parse(
            2,
            """{"images":[{"fileId":"11"}]}""",
        )

        assertEquals(
            MessageContent.Images(listOf(MessageImage("11", 0, 0)), null),
            content,
        )
    }
}
