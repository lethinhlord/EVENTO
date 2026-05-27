package com.eventconcierge.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ConciergeColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = WarmCard,
    primaryContainer = CoralAccent,
    onPrimaryContainer = WarmCard,
    secondary = BerrySecondary,
    onSecondary = WarmCard,
    secondaryContainer = SurfaceMuted,
    onSecondaryContainer = TextPrimary,
    background = WarmSurface,
    onBackground = TextPrimary,
    surface = WarmSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceLow,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceMuted,
    error = DeniedRed,
)

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(36.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(44.dp),
)

@Composable
fun EventConciergeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ConciergeColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

