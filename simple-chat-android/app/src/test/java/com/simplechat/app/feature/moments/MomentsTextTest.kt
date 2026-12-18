package com.simplechat.app.feature.moments

import org.junit.Assert.assertEquals
import org.junit.Test

class MomentsTextTest {

    @Test
    fun should_count_emoji_as_single_code_point_when_measuring_length() {
        assertEquals(4, codePointLength("a😀好👍"))
    }

    @Test
    fun should_truncate_on_code_point_boundary_when_exceeding_limit() {
        assertEquals("😀😀", limitCodePoints("😀😀😀", 2))
        assertEquals("😀😀😀", limitCodePoints("😀😀😀", 3))
    }
}
