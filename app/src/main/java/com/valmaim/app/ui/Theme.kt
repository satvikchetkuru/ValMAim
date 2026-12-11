package com.valmaim.app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Theme {
    val Background = Color(0xFF0F1923)
    val Surface = Color(0xFF1A242E)
    val SurfaceRaised = Color(0xFF22303C)
    val Accent = Color(0xFFFF4655)
    val OnSurface = Color(0xFFECE8E1)
    val Muted = Color(0xFF7B8794)
    val Outline = Color(0xFF2C3A47)
    val Confirm = Color(0xFF22C55E)

    val LabelSmall = 10.sp
    val LabelMedium = 12.sp
}

private val Scheme = darkColorScheme(
    primary = Theme.Accent,
    onPrimary = Theme.Background,
    primaryContainer = Theme.SurfaceRaised,
    onPrimaryContainer = Theme.OnSurface,
    secondary = Theme.SurfaceRaised,
    onSecondary = Theme.OnSurface,
    background = Theme.Background,
    onBackground = Theme.OnSurface,
    surface = Theme.Surface,
    onSurface = Theme.OnSurface,
    surfaceVariant = Theme.SurfaceRaised,
    onSurfaceVariant = Theme.Muted,
    outline = Theme.Outline,
    outlineVariant = Theme.Outline,
    error = Theme.Accent,
    onError = Theme.Background
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

private val AppTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        color = Theme.OnSurface
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        color = Theme.OnSurface
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        color = Theme.Muted
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 10.sp,
        letterSpacing = 0.08.sp,
        fontWeight = FontWeight.Medium,
        color = Theme.Muted
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = Theme.OnSurface
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = Theme.OnSurface
    )
)

@Composable
fun ValMAimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        shapes = AppShapes,
        typography = AppTypography,
        content = content
    )
}

val Mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
