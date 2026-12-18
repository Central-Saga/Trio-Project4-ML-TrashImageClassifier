package com.trio.trashlens.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF0F6B5C),
        onPrimary = Color.White,
        secondary = Color(0xFF4A635B),
        background = Color(0xFFF5F7F4),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEAF2ED),
        error = Color(0xFFB3261E),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF7FD7C2),
        onPrimary = Color(0xFF00382F),
        secondary = Color(0xFFB3CCC2),
        background = Color(0xFF101512),
        surface = Color(0xFF171D19),
        surfaceVariant = Color(0xFF24302A),
        error = Color(0xFFF2B8B5),
    )

@Composable
fun TrashLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
