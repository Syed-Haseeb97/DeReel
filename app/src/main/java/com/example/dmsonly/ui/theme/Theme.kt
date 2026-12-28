package com.example.dmsonly.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DeReelAccent = Color(0xFFE1306C)

private val DarkColors = darkColorScheme(
    primary = DeReelAccent,
    onPrimary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF5F5F7),
    surfaceContainer = Color(0xFF101012),
    surfaceVariant = Color(0xFF1C1C1F),
    onSurfaceVariant = Color(0xFF8E8E93),
    outlineVariant = Color(0xFF232326),
)

private val LightColors = lightColorScheme(
    primary = DeReelAccent,
    onPrimary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0C0C0E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0C0C0E),
    surfaceContainer = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFFEFEFF4),
    onSurfaceVariant = Color(0xFF6E6E73),
    outlineVariant = Color(0xFFE5E5EA),
)

@Composable
fun DeReelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
