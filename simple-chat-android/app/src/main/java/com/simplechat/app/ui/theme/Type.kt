package com.simplechat.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Sans = FontFamily.SansSerif

val AppTypography = Typography(
    displayLarge = Typography().displayLarge.copy(fontFamily = Sans),
    headlineMedium = Typography().headlineMedium.copy(
        fontFamily = Sans,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleLarge = Typography().titleLarge.copy(
        fontFamily = Sans,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleMedium = Typography().titleMedium.copy(
        fontFamily = Sans,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = Sans, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = Sans, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = Typography().bodySmall.copy(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = Typography().labelSmall.copy(fontFamily = Sans, fontSize = 10.sp, lineHeight = 14.sp),
)
