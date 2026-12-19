package com.simplechat.app.feature.moments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class MomentsTimeTest {

    private val now = LocalDateTime.of(2026, 12, 19, 12, 0, 0)

    @Test
    fun should_classifyToday_when_timeIsToday() {
        assertEquals(
            MomentTimeLabel.JustNow,
            classifyMomentTime(LocalDateTime.of(2026, 12, 19, 11, 59, 30), now),
        )
        assertEquals(
            MomentTimeLabel.MinutesAgo(30),
            classifyMomentTime(LocalDateTime.of(2026, 12, 19, 11, 30, 0), now),
        )
        assertEquals(
            MomentTimeLabel.HoursAgo(3),
            classifyMomentTime(LocalDateTime.of(2026, 12, 19, 9, 0, 0), now),
        )
    }

    @Test
    fun should_classifyYesterday_when_dayBefore() {
        assertEquals(
            MomentTimeLabel.Yesterday("22:05"),
            classifyMomentTime(LocalDateTime.of(2026, 12, 18, 22, 5, 0), now),
        )
    }

    @Test
    fun should_classifyDate_when_olderThanYesterday() {
        assertEquals(
            MomentTimeLabel.Date("12月1日 08:05"),
            classifyMomentTime(LocalDateTime.of(2026, 12, 1, 8, 5, 0), now),
        )
        assertEquals(
            MomentTimeLabel.Date("2025-12-01"),
            classifyMomentTime(LocalDateTime.of(2025, 12, 1, 8, 5, 0), now),
        )
    }

    @Test
    fun should_returnNull_when_timeMissingOrInvalid() {
        assertNull(classifyMomentTime(null, now))
        assertNull(parseMomentTime(null))
        assertNull(parseMomentTime(""))
        assertNull(parseMomentTime("not-a-time"))
    }
}
