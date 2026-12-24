package com.example.v_movie.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControlRulesTest {

    @Test
    fun `brightness steps up and down in fixed increments`() {
        assertEquals(0.6f, PlayerControlRules.stepBrightness(0.5f), 0.0001f)
        assertEquals(0.4f, PlayerControlRules.stepBrightness(0.5f, -0.1f), 0.0001f)
        assertEquals(1f, PlayerControlRules.stepBrightness(0.95f), 0.0001f)
        assertEquals(0.7f, PlayerControlRules.stepBrightness(0.6f), 0.0001f)
    }

    @Test
    fun `brightness steps stay inside the usable range`() {
        assertEquals(
            PlayerControlRules.MAX_BRIGHTNESS,
            PlayerControlRules.stepBrightness(PlayerControlRules.MAX_BRIGHTNESS, 0.5f),
            0.0001f,
        )
        assertEquals(
            PlayerControlRules.MIN_BRIGHTNESS,
            PlayerControlRules.stepBrightness(PlayerControlRules.MIN_BRIGHTNESS, -0.5f),
            0.0001f,
        )
    }

    @Test
    fun `brightness percent is clamped and rounded`() {
        assertEquals(25, PlayerControlRules.brightnessPercent(0.25f))
        assertEquals(100, PlayerControlRules.brightnessPercent(1.5f))
        assertEquals(0, PlayerControlRules.brightnessPercent(-0.2f))
    }

    @Test
    fun `initial brightness prefers window value and falls back to default`() {
        assertEquals(0.8f, PlayerControlRules.initialBrightness(0.8f), 0.0f)
        assertEquals(
            PlayerControlRules.DEFAULT_BRIGHTNESS,
            PlayerControlRules.initialBrightness(-1f),
            0.0f,
        )
        assertEquals(
            PlayerControlRules.DEFAULT_BRIGHTNESS,
            PlayerControlRules.initialBrightness(0f),
            0.0f,
        )
    }

    @Test
    fun `subtitle scales grow with size preset`() {
        assertTrue(SubtitleSize.SMALL.scale < SubtitleSize.MEDIUM.scale)
        assertTrue(SubtitleSize.MEDIUM.scale < SubtitleSize.LARGE.scale)
        assertEquals(1.0f, SubtitleSize.MEDIUM.scale, 0.0f)
    }
}
