package com.fileworld.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FileWorldColors = lightColorScheme(
    primary = Color(0xFF1B7F79),
    onPrimary = Color.White,
    secondary = Color(0xFFE75F47),
    onSecondary = Color.White,
    tertiary = Color(0xFF2C6FB7),
    background = Color(0xFFF7F8F2),
    surface = Color.White,
    onBackground = Color(0xFF17211F),
    onSurface = Color(0xFF17211F)
)

@Composable
fun FileWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FileWorldColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
