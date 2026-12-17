package com.simplechat.app.feature.chats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ChatTimeFormatTest {

    private val now = LocalDateTime.of(2026, 12, 17, 12, 0)

    @Test
    fun should_format_hh_mm_when_message_is_today() {
        val message = LocalDateTime.of(2026, 12, 17, 9, 5)

        assertEquals("09:05", ChatTimeFormat.format(message, now))
    }

    @Test
    fun should_prefix_yesterday_when_message_is_one_day_ago() {
        val message = LocalDateTime.of(2026, 12, 16, 23, 30)

        assertEquals("昨天 23:30", ChatTimeFormat.format(message, now))
    }

    @Test
    fun should_prefix_weekday_when_message_is_within_one_week() {
        val twoDaysAgo = LocalDateTime.of(2026, 12, 15, 18, 0)
        val sixDaysAgo = LocalDateTime.of(2026, 12, 11, 8, 0)

        assertEquals("周二 18:00", ChatTimeFormat.format(twoDaysAgo, now))
        assertEquals("周五 08:00", ChatTimeFormat.format(sixDaysAgo, now))
    }

    @Test
    fun should_show_date_only_when_message_is_one_week_or_older() {
        val exactlyOneWeekAgo = LocalDateTime.of(2026, 12, 10, 18, 30)
        val older = LocalDateTime.of(2026, 11, 1, 8, 0)

        assertEquals("2026-12-10", ChatTimeFormat.format(exactlyOneWeekAgo, now))
        assertEquals("2026-11-01", ChatTimeFormat.format(older, now))
    }

    @Test
    fun should_format_hh_mm_when_message_is_tomorrow_due_to_clock_skew() {
        val future = LocalDateTime.of(2026, 12, 18, 8, 0)

        assertEquals("08:00", ChatTimeFormat.format(future, now))
    }

    @Test
    fun should_show_marker_when_last_or_gap_reaches_five_minutes() {
        val base = LocalDateTime.of(2026, 12, 17, 10, 0)

        assertTrue(ChatTimeFormat.shouldShowMarker(base, null))
        assertFalse(ChatTimeFormat.shouldShowMarker(base, base.plusMinutes(4).plusSeconds(59)))
        assertFalse(ChatTimeFormat.shouldShowMarker(base, base.plusMinutes(4)))
        assertTrue(ChatTimeFormat.shouldShowMarker(base, base.plusMinutes(5)))
    }
}
