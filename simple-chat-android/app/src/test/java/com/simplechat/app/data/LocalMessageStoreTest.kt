package com.simplechat.app.data

import com.simplechat.app.data.model.MessageDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalMessageStoreTest {

    @Test
    fun should_dedupe_by_seq_and_sort_by_seq_when_merge() {
        val store = LocalMessageStore()

        store.merge("c1", listOf(message("m2", "2"), message("m1", "1")))
        store.merge("c1", listOf(message("m2", "2"), message("m3", "3")))

        assertEquals(listOf("1", "2", "3"), store.messages("c1").map { it.seq })
    }

    @Test
    fun should_dedupe_by_id_when_seq_missing() {
        val store = LocalMessageStore()

        store.merge("c1", listOf(MessageDto(id = "m1"), MessageDto(id = "m1")))

        assertEquals(1, store.messages("c1").size)
    }

    @Test
    fun should_set_watermark_from_history_max_seq_when_no_baseline() {
        val store = LocalMessageStore()

        store.mergeHistory("c1", listOf(message("m1", "1"), message("m2", "2")))

        assertEquals(2L, store.syncedSeq("c1"))
    }

    @Test
    fun should_not_advance_watermark_when_seq_has_gap() {
        val store = LocalMessageStore()
        store.mergeHistory("c1", listOf(message("m1", "1")))

        store.merge("c1", listOf(message("m3", "3")))
        assertEquals(1L, store.syncedSeq("c1"))

        store.merge("c1", listOf(message("m2", "2")))
        assertEquals(3L, store.syncedSeq("c1"))
    }

    @Test
    fun should_keep_watermark_when_history_page_has_gap() {
        val store = LocalMessageStore()
        store.mergeHistory("c1", listOf(message("m1", "1")))

        store.mergeHistory("c1", listOf(message("m51", "51")))

        assertEquals(1L, store.syncedSeq("c1"))
    }

    @Test
    fun should_not_advance_watermark_without_baseline() {
        val store = LocalMessageStore()

        store.merge("c1", listOf(message("m5", "5")))

        assertNull(store.syncedSeq("c1"))
    }

    @Test
    fun should_return_null_watermark_when_conversation_empty() {
        val store = LocalMessageStore()

        assertNull(store.syncedSeq("c1"))
    }

    @Test
    fun should_clear_all_conversations_when_clear() {
        val store = LocalMessageStore()
        store.mergeHistory("c1", listOf(message("m1", "1")))

        store.clear()

        assertEquals(emptyList<MessageDto>(), store.messages("c1"))
        assertNull(store.syncedSeq("c1"))
    }

    private fun message(id: String, seq: String): MessageDto =
        MessageDto(id = id, seq = seq, conversationId = "c1")
}
