package com.incidentia.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Navy,
    onSecondary = Color.White,
    background = BackgroundColor,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    outline = BorderColor
)

@Composable
fun IncidentiaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
