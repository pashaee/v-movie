package com.example.v_movie.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme

/** TV palette: the same always-dark colors as the phone/tablet theme. */
private val TvDarkColors = tvDarkColorScheme(
    primary = Color(0xFF7C4DFF),
    onPrimary = Color.White,
    secondary = Color(0xFF26C6DA),
    background = Color(0xFF0E0E12),
    onBackground = Color(0xFFECECF1),
    surface = Color(0xFF16161C),
    onSurface = Color(0xFFECECF1),
    surfaceVariant = Color(0xFF22222B),
    onSurfaceVariant = Color(0xFFC7C7D1),
)

/**
 * TV Material3 theme wrapper. Applied on top of the normal Material theme when the app runs
 * on Android TV so both `androidx.tv.material3` and classic `androidx.compose.material3`
 * components can be used side by side. The TV scheme is always dark, never derived from the
 * system light/dark setting.
 */
@Composable
fun VMovieTvTheme(content: @Composable () -> Unit) {
    TvMaterialTheme(colorScheme = TvDarkColors, content = content)
}

