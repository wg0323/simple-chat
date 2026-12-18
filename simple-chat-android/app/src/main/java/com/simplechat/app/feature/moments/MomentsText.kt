package com.simplechat.app.feature.moments

import java.util.Locale

const val MOMENT_TEXT_MAX_CODE_POINTS = 1500
const val MOMENT_COMMENT_MAX_CODE_POINTS = 500
const val MAX_MOMENT_PHOTOS = 9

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
