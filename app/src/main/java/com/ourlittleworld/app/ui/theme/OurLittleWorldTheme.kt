package com.ourlittleworld.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OurLittleWorldColors = darkColorScheme(
    primary = Color(0xFFD8C5FF),
    onPrimary = Color(0xFF241832),
    secondary = Color(0xFFE7D8FF),
    onSecondary = Color(0xFF28213E),
    tertiary = Color(0xFFF0D2FF),
    background = Color(0xFF17121F),
    onBackground = Color(0xFFF4EFF8),
    surface = Color(0xFF211A2B),
    onSurface = Color(0xFFF4EEF8),
    surfaceVariant = Color(0xFF30243F),
    onSurfaceVariant = Color(0xFFCFC2DA),
)

@Composable
fun OurLittleWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OurLittleWorldColors,
        content = content,
    )
}
