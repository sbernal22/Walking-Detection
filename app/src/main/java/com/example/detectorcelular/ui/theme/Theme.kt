package com.example.detectorcelular.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Color(0xFF003258),
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = BlueOnContainerDark,
    secondary = Blue80,
    secondaryContainer = Color(0xFF204060),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = Teal80,
    tertiaryContainer = TealContainerDark,
    error = Red80,
    background = SurfaceDark,
    onBackground = Color(0xFFF4F7FB),
    surface = SurfaceDark,
    onSurface = Color(0xFFF4F7FB),
    surfaceVariant = Color(0xFF1E2630),
    onSurfaceVariant = Color(0xFFC2CBD6),
    surfaceContainerLowest = Color(0xFF070A0F),
    surfaceContainerLow = Color(0xFF10151C),
    surfaceContainer = Color(0xFF141A22),
    surfaceContainerHigh = Color(0xFF1A222C),
    surfaceContainerHighest = Color(0xFF222B36),
    surfaceBright = Color(0xFF29323D),
    surfaceDim = Color(0xFF080C11),
    outline = Color(0xFF8A96A3),
    outlineVariant = Color(0xFF3E4A58),
)

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Color.White,
    primaryContainer = BlueContainerLight,
    onPrimaryContainer = BlueOnContainerLight,
    secondary = Blue40,
    secondaryContainer = Color(0xFFD9E5FF),
    onSecondaryContainer = Color(0xFF0A2D5A),
    tertiary = Teal40,
    tertiaryContainer = TealContainerLight,
    error = Red40,
    background = SurfaceLight,
    onBackground = Color(0xFF14181F),
    surface = Color.White,
    onSurface = Color(0xFF14181F),
    surfaceVariant = Color(0xFFE8EDF5),
    onSurfaceVariant = Color(0xFF485466),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F7FC),
    surfaceContainer = Color(0xFFEEF2F9),
    surfaceContainerHigh = Color(0xFFE8EEF7),
    surfaceContainerHighest = Color(0xFFE2E9F3),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDCE3ED),
    outline = Color(0xFF7A8798),
    outlineVariant = Color(0xFFC6D0DE),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DetectorCelularTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
