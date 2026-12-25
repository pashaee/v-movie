package com.example.v_movie.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

/**
 * Locks the playback screen to landscape while composed (movies, series and live TV)
 * and restores the previous orientation when leaving the player.
 */
@Composable
fun LockLandscapeEffect() {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val previous = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        onDispose {
            if (previous != null) {
                activity.requestedOrientation = previous
            }
        }
    }
}

/**
 * Immersive playback: hides the status/navigation bars while composed (they come back
 * transiently on an edge swipe) and restores the previous bar state and behavior on leave.
 */
@Composable
fun ImmersiveModeEffect() {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val window = activity?.window
        if (window == null) {
            onDispose { }
        } else {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            val previousBehavior = controller.systemBarsBehavior
            val barsWereVisible = ViewCompat.getRootWindowInsets(window.decorView)
                ?.isVisible(WindowInsetsCompat.Type.systemBars())
                ?: true
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            onDispose {
                controller.systemBarsBehavior = previousBehavior
                if (barsWereVisible) controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

/** Applies an absolute window brightness (0.01..1.0) used by the in-player brightness control. */
fun setWindowBrightness(activity: Activity?, value: Float) {
    val window = activity?.window ?: return
    val params = window.attributes
    params.screenBrightness = value.coerceIn(0.01f, 1f)
    window.attributes = params
}

/** Restores the window brightness captured before the player changed it. */
fun restoreWindowBrightness(activity: Activity?, original: Float) {
    val window = activity?.window ?: return
    val params = window.attributes
    params.screenBrightness = original
    window.attributes = params
}
