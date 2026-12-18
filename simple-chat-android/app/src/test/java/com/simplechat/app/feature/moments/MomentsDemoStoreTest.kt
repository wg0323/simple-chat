package com.simplechat.app.feature.moments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MomentsDemoStoreTest {

    @Test
    fun should_toggle_like_and_restore_count_when_toggled_twice() {
        val store = createStore(moment("m1"))

        store.toggleLike("m1")
        val liked = store.moments.value.single()
        assertTrue(liked.liked)
        assertEquals(3, liked.likeCount)

        store.toggleLike("m1")
        val unliked = store.moments.value.single()
        assertFalse(unliked.liked)
        assertEquals(2, unliked.likeCount)
    }

    @Test
    fun should_add_trimmed_own_comment_and_ignore_blank_when_commenting() {
        val store = createStore(moment("m1"))

        store.addComment("m1", "  👍  ")
        store.addComment("m1", "   ")

        val comment = store.moments.value.single().comments.single()
        assertEquals("👍", comment.content)
        assertEquals("Tester", comment.author)
        assertTrue(comment.mine)
    }

    @Test
    fun should_remove_comment_when_deleted() {
        val store = createStore(moment("m1"))
        store.addComment("m1", "hello")

        val commentId = store.moments.value.single().comments.single().id
        store.deleteComment("m1", commentId)

        assertTrue(store.moments.value.single().comments.isEmpty())
    }

    @Test
    fun should_remove_moment_when_deleted() {
        val store = createStore(moment("m1"), moment("m2"))

        store.deleteMoment("m1")

        assertEquals(listOf("m2"), store.moments.value.map { it.id })
    }

    @Test
    fun should_prepend_mine_moment_when_published_and_ignore_empty_draft() {
        val store = createStore(moment("m1"))

        store.publish(PublishDraft(text = "  new moment  ", media = emptyList()))

        val published = store.moments.value.first()
        assertEquals("new moment", published.text)
        assertTrue(published.mine)
        assertEquals("Tester", published.authorName)
        assertEquals(2, store.moments.value.size)

        store.publish(PublishDraft(text = "   ", media = emptyList()))
        assertEquals(2, store.moments.value.size)
    }

    private fun createStore(vararg moments: MomentUi): MomentsDemoStore =
        MomentsDemoStore(
            initial = moments.toList(),
            selfName = "Tester",
            selfAvatarRes = 0,
        )

    private fun moment(id: String): MomentUi = MomentUi(
        id = id,
        authorName = "Bobby",
        authorAvatarRes = 0,
        text = "hello",
        media = emptyList(),
        timeLabel = "刚刚",
        likeCount = 2,
        liked = false,
        comments = emptyList(),
        mine = false,
    )
}
