package com.haseeb.unplug.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Sage, onPrimary = androidx.compose.ui.graphics.Color.White,
    secondary = SageLight, onSecondary = Ink,
    background = Cream, onBackground = Ink,
    surface = Cream, onSurface = Ink,
)
private val DarkColors = darkColorScheme(
    primary = SageLight, onPrimary = Ink,
    secondary = Sage, onSecondary = androidx.compose.ui.graphics.Color.White,
    background = SurfaceDark, onBackground = TextDark,
    surface = SurfaceDark, onSurface = TextDark,
)

@Composable
fun UnplugTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
