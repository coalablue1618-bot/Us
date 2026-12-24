package com.ourlittleworld.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OurLittleWorldColors = darkColorScheme(
    primary = Color(0xFFB9D7FF),
    onPrimary = Color(0xFF15233B),
    secondary = Color(0xFFD2C2FF),
    onSecondary = Color(0xFF28213E),
    tertiary = Color(0xFFF0D2FF),
    background = Color(0xFF101629),
    onBackground = Color(0xFFF0F2FF),
    surface = Color(0xFF19233A),
    onSurface = Color(0xFFE8ECFF),
    surfaceVariant = Color(0xFF26324D),
    onSurfaceVariant = Color(0xFFC2CBE4),
)

@Composable
fun OurLittleWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OurLittleWorldColors,
        content = content,
    )
}
