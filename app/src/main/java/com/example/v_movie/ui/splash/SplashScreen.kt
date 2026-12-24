package com.example.v_movie.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.v_movie.R

/**
 * In-app splash: the `v-movie` logo fades and scales in softly on the same background as the
 * Android 12+ system splash, then [com.example.v_movie.ui.navigation.VMovieNavHost] takes over.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SplashConfig.ENTER_DURATION_MS,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorResource(R.color.splash_background)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.home_logo),
            contentDescription = stringResource(R.string.splash_logo_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 320.dp)
                .graphicsLayer {
                    // Read the animation only in the draw phase so no recomposition runs per frame.
                    val value = progress.value
                    alpha = value
                    val scale = SplashConfig.SCALE_START +
                        (SplashConfig.SCALE_END - SplashConfig.SCALE_START) * value
                    scaleX = scale
                    scaleY = scale
                },
        )
    }
}
