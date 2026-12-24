package com.example.v_movie.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.device.LocalDeviceType
import com.example.v_movie.core.device.rememberDeviceType
import com.example.v_movie.core.ui.theme.VMovieTvTheme
import com.example.v_movie.ui.navigation.VMovieNavHost
import com.example.v_movie.ui.splash.SplashConfig
import com.example.v_movie.ui.splash.SplashScreen
import kotlinx.coroutines.delay

@Composable
fun VMovieApp() {
    val deviceType = rememberDeviceType()
    // The splash runs once per process launch (not on every tab/rotation), then hands over
    // to the navigation host.
    var showSplash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(SplashConfig.DURATION_MS)
        showSplash = false
    }
    CompositionLocalProvider(LocalDeviceType provides deviceType) {
        if (deviceType == DeviceType.TV) {
            VMovieTvTheme { AppSurface(showSplash = showSplash) }
        } else {
            AppSurface(showSplash = showSplash)
        }
    }
}

@Composable
private fun AppSurface(showSplash: Boolean) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        if (showSplash) {
            SplashScreen()
        } else {
            VMovieNavHost()
        }
    }
}

