package com.example.v_movie.ui.splash

/**
 * Timing and motion of the in-app splash screen. Kept as plain constants so the duration
 * window (2-3 seconds, matching the Android 12+ system splash) is covered by a unit test.
 */
object SplashConfig {

    /** Total time the splash stays on screen before the home screen appears. */
    const val DURATION_MS = 2_400L

    /** Fade-in / scale-in animation of the logo. */
    const val ENTER_DURATION_MS = 700

    /** Fade-out at the end so the switch to the home screen never jumps. */
    const val EXIT_DURATION_MS = 300

    /** Logo starts slightly smaller and grows to its natural size. */
    const val SCALE_START = 0.86f
    const val SCALE_END = 1f

    /** The system splash (Android 12+) must never stay longer than this window. */
    const val MIN_DURATION_MS = 2_000L
    const val MAX_DURATION_MS = 3_000L
}
