package com.hiago.habitos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green = Color(0xFF3DDC97)
private val GreenDark = Color(0xFF1E9E68)

private val Dark = darkColorScheme(
    primary = Green,
    onPrimary = Color(0xFF00281A),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFE7EAF0),
    surface = Color(0xFF0E1116),
    onSurface = Color(0xFFE7EAF0),
    surfaceVariant = Color(0xFF1A1F27),
    onSurfaceVariant = Color(0xFF9AA3B2),
    surfaceContainer = Color(0xFF161B22),
    surfaceContainerHigh = Color(0xFF1C222B),
    outline = Color(0xFF2B323D),
)

private val Light = lightColorScheme(
    primary = GreenDark,
    onPrimary = Color.White,
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFF6F7F9),
    surfaceVariant = Color(0xFFE6E9EE),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF0F2F5),
)

@Composable
fun HabitosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
