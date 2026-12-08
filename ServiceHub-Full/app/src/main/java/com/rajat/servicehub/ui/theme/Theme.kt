package com.rajat.servicehub.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF1B5FD1),
    secondary = Color(0xFF0F8A5F),
    tertiary = Color(0xFFE8710A)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    secondary = Color(0xFF5DCAA5),
    tertiary = Color(0xFFFFB066)
)

@Composable
fun ServiceHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
