package com.patternrecognition.chess.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgObsidian = Color(0xFF0F1412)
val SurfaceCard = Color(0xFF17201C)
val SurfaceElevated = Color(0xFF202C26)
val BorderSubtle = Color(0xFF2B3B34)

val GoldPrimary = Color(0xFFE5B962)
val GoldDark = Color(0xFFB88B36)
val EmeraldAccent = Color(0xFF4FB286)
val CrimsonAccent = Color(0xFFE56B6F)
val SkyAccent = Color(0xFF63B3ED)

val TextPrimary = Color(0xFFF2F5F3)
val TextSecondary = Color(0xFF9EB0A6)
val TextMuted = Color(0xFF6D7F75)

// Classic warm tournament board colors
val BoardLight = Color(0xFFEDE2CC)
val BoardDark = Color(0xFF6E8E72)
val BoardLastMoveLight = Color(0xFFF6E79B)
val BoardLastMoveDark = Color(0xFFAAB55B)
val BoardSelected = Color(0xFFE5B962)

private val AppColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color(0xFF1A1405),
    secondary = EmeraldAccent,
    onSecondary = Color(0xFF081A12),
    tertiary = SkyAccent,
    background = BgObsidian,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = CrimsonAccent
)

@Composable
fun PatternRecognitionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}
