package com.simplechat.app.feature.moments

import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale

const val MOMENT_TEXT_MAX_CODE_POINTS = 1500
const val MOMENT_COMMENT_MAX_CODE_POINTS = 500
const val MAX_MOMENT_PHOTOS = 9
const val MOMENT_COMMENT_PREVIEW_COUNT = 3

fun codePointLength(text: String): Int = text.codePointCount(0, text.length)

fun limitCodePoints(text: String, maxCodePoints: Int): String {
    if (text.codePointCount(0, text.length) <= maxCodePoints) {
        return text
    }
    return text.substring(0, text.offsetByCodePoints(0, maxCodePoints))
}

fun formatVideoTime(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}

sealed interface MomentTimeLabel {
    data object JustNow : MomentTimeLabel
    data class MinutesAgo(val minutes: Int) : MomentTimeLabel
    data class HoursAgo(val hours: Int) : MomentTimeLabel
    data class Yesterday(val time: String) : MomentTimeLabel
    data class Date(val text: String) : MomentTimeLabel
}

private val FULL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
private val TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm")
private val MONTH_DAY_TIME = DateTimeFormatter.ofPattern("M月d日 HH:mm")
private val DATE_ONLY = DateTimeFormatter.ofPattern("yyyy-MM-dd")

fun parseMomentTime(raw: String?): LocalDateTime? {
    if (raw.isNullOrBlank()) {
        return null
    }
    return try {
        LocalDateTime.parse(raw, FULL_TIME)
    } catch (_: DateTimeParseException) {
        null
    }
}

fun classifyMomentTime(time: LocalDateTime?, now: LocalDateTime = LocalDateTime.now()): MomentTimeLabel? {
    if (time == null) {
        return null
    }
    val minutes = Duration.between(time, now).toMinutes().coerceAtLeast(0L)
    val daysAgo = ChronoUnit.DAYS.between(time.toLocalDate(), now.toLocalDate())
    return when {
        daysAgo <= 0L && minutes < 1L -> MomentTimeLabel.JustNow
        daysAgo <= 0L && minutes < 60L -> MomentTimeLabel.MinutesAgo(minutes.toInt())
        daysAgo <= 0L -> MomentTimeLabel.HoursAgo((minutes / 60L).toInt())
        daysAgo == 1L -> MomentTimeLabel.Yesterday(time.format(TIME_ONLY))
        time.year == now.year -> MomentTimeLabel.Date(time.format(MONTH_DAY_TIME))
        else -> MomentTimeLabel.Date(time.format(DATE_ONLY))
    }
}
