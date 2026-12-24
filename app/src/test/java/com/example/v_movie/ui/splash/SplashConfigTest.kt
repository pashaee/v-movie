package com.example.v_movie.ui.splash

import org.junit.Assert.assertTrue
import org.junit.Test

class SplashConfigTest {

    @Test
    fun `splash stays on screen for two to three seconds`() {
        assertTrue(SplashConfig.DURATION_MS in SplashConfig.MIN_DURATION_MS..SplashConfig.MAX_DURATION_MS)
        assertTrue(SplashConfig.DURATION_MS in 2_000L..3_000L)
    }

    @Test
    fun `animation fits inside the splash duration and scales the logo up softly`() {
        assertTrue(SplashConfig.ENTER_DURATION_MS < SplashConfig.DURATION_MS)
        assertTrue(SplashConfig.EXIT_DURATION_MS < SplashConfig.DURATION_MS)
        assertTrue(SplashConfig.SCALE_START < SplashConfig.SCALE_END)
        assertTrue(SplashConfig.SCALE_START >= 0.8f)
    }
}
