package com.fishai.cardnote.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Set of Material typography styles to start with
val Typography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold, // Reduced from Bold for softer look
        fontSize = 26.sp, // Increased from 22sp for larger title
        lineHeight = 36.sp, // Increased line height
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp, // Increased from 16sp for better readability
        lineHeight = 28.sp, // Increased line height for "breathing room" (approx 1.6x)
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp, // Increased from 14sp
        lineHeight = 24.sp, // Increased line height
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp, // Increased from 12sp
        lineHeight = 18.sp,
        letterSpacing = 0.5.sp
    )
)