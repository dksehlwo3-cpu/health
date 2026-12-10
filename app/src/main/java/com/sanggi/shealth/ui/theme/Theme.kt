package com.sanggi.shealth.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDeep = Color(0xFF0B0E14)
val CardDark = Color(0xFF141923)
val CardElevated = Color(0xFF1C2331)
val BorderSubtle = Color(0xFF283244)

val AccentCyan = Color(0xFF38BDF8)
val AccentGreen = Color(0xFF22C55E)
val AccentAmber = Color(0xFFF59E0B)
val AccentRed = Color(0xFFEF4444)
val AccentPurple = Color(0xFFA78BFA)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

private val DarkColors = darkColorScheme(
    primary = AccentCyan,
    onPrimary = Color(0xFF04131E),
    secondary = AccentGreen,
    onSecondary = Color(0xFF041C0E),
    tertiary = AccentAmber,
    background = BgDeep,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = AccentRed
)

@Composable
fun SanggiHealthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
