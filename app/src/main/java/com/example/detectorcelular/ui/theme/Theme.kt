package com.example.detectorcelular.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Color(0xFF003258),
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = BlueOnContainerDark,
    secondary = Blue80,
    error = Red80,
    background = SurfaceDark,
    onBackground = Color(0xFFF4F7FB),
    surface = SurfaceDark,
    onSurface = Color(0xFFF4F7FB),
    surfaceVariant = Color(0xFF1E2630),
    onSurfaceVariant = Color(0xFFC2CBD6),
    outline = Color(0xFF8A96A3),
)

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Color.White,
    primaryContainer = BlueContainerLight,
    onPrimaryContainer = BlueOnContainerLight,
    secondary = Blue40,
    error = Red40,
    background = SurfaceLight,
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EDF5),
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
        content = content,
    )
}
