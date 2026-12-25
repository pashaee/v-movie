package com.example.v_movie.ui.player

import androidx.media3.common.C
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `screen stays on only while actively playing`() {
        // playWhenReady = true
        assertFalse(PlayerControlRules.shouldKeepScreenOn(true, Player.STATE_IDLE))
        assertTrue(PlayerControlRules.shouldKeepScreenOn(true, Player.STATE_BUFFERING))
        assertTrue(PlayerControlRules.shouldKeepScreenOn(true, Player.STATE_READY))
        assertFalse(PlayerControlRules.shouldKeepScreenOn(true, Player.STATE_ENDED))
        // playWhenReady = false
        assertFalse(PlayerControlRules.shouldKeepScreenOn(false, Player.STATE_IDLE))
        assertFalse(PlayerControlRules.shouldKeepScreenOn(false, Player.STATE_BUFFERING))
        assertFalse(PlayerControlRules.shouldKeepScreenOn(false, Player.STATE_READY))
        assertFalse(PlayerControlRules.shouldKeepScreenOn(false, Player.STATE_ENDED))
    }

    @Test
    fun `retry prepares a loaded player and rebuilds an empty one`() {
        assertEquals(RetryAction.PREPARE, PlayerControlRules.retryAction(1, "http://stream/1"))
        assertEquals(RetryAction.PREPARE, PlayerControlRules.retryAction(1, null))
        assertEquals(RetryAction.RELOAD, PlayerControlRules.retryAction(0, "http://stream/1"))
        assertEquals(RetryAction.NONE, PlayerControlRules.retryAction(0, "  "))
        assertEquals(RetryAction.NONE, PlayerControlRules.retryAction(0, null))
    }

    @Test
    fun `resume position keeps a mid-stream position`() {
        assertEquals(50_000L, PlayerControlRules.resumePosition(50_000L, 100_000L))
    }

    @Test
    fun `resume position restarts at exactly 95 percent`() {
        assertEquals(0L, PlayerControlRules.resumePosition(95_000L, 100_000L))
        assertEquals(94_999L, PlayerControlRules.resumePosition(94_999L, 100_000L))
    }

    @Test
    fun `resume position restarts above 95 percent`() {
        assertEquals(0L, PlayerControlRules.resumePosition(99_000L, 100_000L))
        assertEquals(0L, PlayerControlRules.resumePosition(100_000L, 100_000L))
    }

    @Test
    fun `resume position ignores unknown or live duration`() {
        assertEquals(50_000L, PlayerControlRules.resumePosition(50_000L, 0L))
        assertEquals(50_000L, PlayerControlRules.resumePosition(50_000L, C.TIME_UNSET))
        assertEquals(50_000L, PlayerControlRules.resumePosition(50_000L, -1L))
    }

    @Test
    fun `resume position keeps a negative position`() {
        assertEquals(-5L, PlayerControlRules.resumePosition(-5L, 100_000L))
    }

    @Test
    fun `dash and smoothstreaming media sources are on the classpath`() {
        Class.forName("androidx.media3.exoplayer.dash.DashMediaSource\$Factory")
        Class.forName("androidx.media3.exoplayer.smoothstreaming.SsMediaSource\$Factory")
    }

    @Test
    fun `subtitle scales grow with size preset`() {
        assertTrue(SubtitleSize.SMALL.scale < SubtitleSize.MEDIUM.scale)
        assertTrue(SubtitleSize.MEDIUM.scale < SubtitleSize.LARGE.scale)
        assertEquals(1.0f, SubtitleSize.MEDIUM.scale, 0.0f)
    }
}
