package com.simplechat.app.data

import com.simplechat.app.data.model.ConversationDto
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationStoreTest {

    @Test
    fun should_force_unread_zero_when_last_seq_matches_read_mark() {
        val conversations = listOf(
            ConversationDto(id = "c1", lastSeq = "5", unread = 3),
            ConversationDto(id = "c2", lastSeq = "8", unread = 2),
        )

        val (merged, remaining) = applyReadMarks(conversations, mapOf("c1" to "5"))

        assertEquals(0, merged.first { it.id == "c1" }.unread)
        assertEquals(2, merged.first { it.id == "c2" }.unread)
        assertEquals(mapOf("c1" to "5"), remaining)
    }

    @Test
    fun should_restore_server_unread_when_last_seq_advances() {
        val conversations = listOf(ConversationDto(id = "c1", lastSeq = "6", unread = 1))

        val (merged, remaining) = applyReadMarks(conversations, mapOf("c1" to "5"))

        assertEquals(1, merged.single().unread)
        assertEquals(emptyMap<String, String>(), remaining)
    }

    @Test
    fun should_keep_original_order_and_fields_when_marking_read() {
        val conversations = listOf(
            ConversationDto(id = "c1", title = "Alice", lastSeq = "3", unread = 2, type = 1),
            ConversationDto(id = "c2", title = "Group", lastSeq = "7", unread = 4, type = 2),
        )

        val (merged, _) = applyReadMarks(conversations, mapOf("c2" to "7"))

        assertEquals(listOf("c1", "c2"), merged.map { it.id })
        assertEquals(2, merged[0].unread)
        assertEquals(0, merged[1].unread)
        assertEquals("Group", merged[1].title)
        assertEquals(2, merged[1].type)
    }
}
