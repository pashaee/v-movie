package com.example.v_movie.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleStyleRulesTest {

    @Test
    fun `subtitle text is white with a black outline`() {
        assertEquals(0xFFFFFFFF.toInt(), SubtitleStyleRules.TEXT_COLOR)
        assertEquals(0xFF000000.toInt(), SubtitleStyleRules.EDGE_COLOR)
    }

    @Test
    fun `subtitle box and window are fully transparent`() {
        assertEquals(0x00000000, SubtitleStyleRules.BACKGROUND_COLOR)
        assertEquals(0x00000000, SubtitleStyleRules.WINDOW_COLOR)
        assertEquals(0, SubtitleStyleRules.BACKGROUND_COLOR ushr 24)
        assertEquals(0, SubtitleStyleRules.WINDOW_COLOR ushr 24)
    }

    @Test
    fun `text size fraction follows the size preset`() {
        val base = 0.0533f
        val small = SubtitleStyleRules.textSizeFraction(base, SubtitleSize.SMALL.scale)
        val medium = SubtitleStyleRules.textSizeFraction(base, SubtitleSize.MEDIUM.scale)
        val large = SubtitleStyleRules.textSizeFraction(base, SubtitleSize.LARGE.scale)

        assertEquals(base, medium, 0.0001f)
        assertTrue(small < medium)
        assertTrue(medium < large)
    }
}
