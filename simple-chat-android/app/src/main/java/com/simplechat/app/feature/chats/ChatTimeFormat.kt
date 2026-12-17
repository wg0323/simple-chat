package com.simplechat.app.feature.chats

import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * 聊天页时间标记规则：
 * 间隔不足 5 分钟不新增标记；当天 HH:mm；昨天/1 周内显示日期+时分；超过 1 周只显示日期。
 */
object ChatTimeFormat {

    const val MARKER_GAP_MINUTES = 5L

    private val TIME_LABEL = DateTimeFormatter.ofPattern("HH:mm")
    private val DATE_LABEL = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun shouldShowMarker(current: LocalDateTime?, next: LocalDateTime?): Boolean {
        if (next == null) {
            return true
        }
        if (current == null) {
            return false
        }
        return Duration.between(current, next).toMinutes() >= MARKER_GAP_MINUTES
    }

    fun format(timestamp: LocalDateTime, now: LocalDateTime = LocalDateTime.now()): String {
        val date = timestamp.toLocalDate()
        val daysAgo = ChronoUnit.DAYS.between(date, now.toLocalDate())
        return when {
            daysAgo <= 0L -> timestamp.format(TIME_LABEL)
            daysAgo == 1L -> "昨天 ${timestamp.format(TIME_LABEL)}"
            daysAgo < 7L -> "${weekdayLabel(date)} ${timestamp.format(TIME_LABEL)}"
            else -> date.format(DATE_LABEL)
        }
    }

    private fun weekdayLabel(date: java.time.LocalDate): String =
        WEEKDAYS[date.dayOfWeek.value - 1]
}
