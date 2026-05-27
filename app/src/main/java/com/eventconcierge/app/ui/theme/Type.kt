package com.eventconcierge.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.eventconcierge.app.R

private val Nunito = FontFamily(
    Font(R.font.nunito_bold, weight = FontWeight.Bold),
    Font(R.font.nunito_extrabold, weight = FontWeight.ExtraBold),
    Font(R.font.nunito_black, weight = FontWeight.Black),
)

private val EditorialDisplay = Nunito
private val InterfaceSans = Nunito

val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = EditorialDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = 0.45.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = EditorialDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = EditorialDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.1).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = EditorialDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = EditorialDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.1).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = EditorialDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.Black,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.Black,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.Black,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.12.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.05.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.12.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.Black,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.12.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.Black,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterfaceSans,
        fontWeight = FontWeight.Black,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.22.sp,
    ),
)
