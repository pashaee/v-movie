package com.example.v_movie.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Always-dark palette of the app. The app intentionally has **no** light theme: even when the
 * system is switched to light mode, v-movie keeps the dark look (a future explicit user
 * setting can introduce a second scheme without touching the screens).
 */
private val DarkColors = darkColorScheme(
    primary = Color(0xFF7C4DFF),
    onPrimary = Color.White,
    secondary = Color(0xFF26C6DA),
    background = Color(0xFF0E0E12),
    surface = Color(0xFF16161C),
    onBackground = Color(0xFFECECF1),
    onSurface = Color(0xFFECECF1),
    error = Color(0xFFEF5350),
)

/**
 * Compose theme used for phone, tablet and TV. Permanently dark, independent of the system
 * light/dark setting.
 */
@Composable
fun VMovieTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = VMovieTypography,
        content = content,
    )
}

