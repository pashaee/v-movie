package com.example.v_movie.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadControlConfigTest {

    @Test
    fun `vod buffers generously ahead with a back buffer`() {
        val config = loadControlConfig(isLive = false)

        assertEquals(20_000, config.minBufferMs)
        assertEquals(60_000, config.maxBufferMs)
        assertEquals(2_500, config.bufferForPlaybackMs)
        assertEquals(5_000, config.bufferForRebufferMs)
        assertEquals(30_000, config.backBufferMs)
    }

    @Test
    fun `live streams keep a deeper forward buffer and no back buffer`() {
        val config = loadControlConfig(isLive = true)

        assertEquals(12_000, config.minBufferMs)
        assertEquals(35_000, config.maxBufferMs)
        assertEquals(2_000, config.bufferForPlaybackMs)
        assertEquals(3_500, config.bufferForRebufferMs)
        assertEquals(0, config.backBufferMs)
    }

    @Test
    fun `live buffers are never larger than vod buffers`() {
        val live = loadControlConfig(isLive = true)
        val vod = loadControlConfig(isLive = false)

        assertTrue(live.minBufferMs <= vod.minBufferMs)
        assertTrue(live.maxBufferMs <= vod.maxBufferMs)
        assertTrue(live.bufferForRebufferMs <= vod.bufferForRebufferMs)
        assertTrue(live.minBufferMs >= live.bufferForPlaybackMs)
        assertTrue(live.maxBufferMs >= live.minBufferMs)
    }

    @Test
    fun `live profile resists weak connections better than the first phase`() {
        val live = loadControlConfig(isLive = true)

        assertTrue(live.minBufferMs >= 12_000)
        assertTrue(live.maxBufferMs >= 35_000)
        assertTrue(live.bufferForRebufferMs >= 3_500)
    }

    @Test
    fun `low ram profile never exceeds the normal profile`() {
        val lowRamLive = loadControlConfig(isLive = true, lowRam = true)
        val live = loadControlConfig(isLive = true)
        val lowRamVod = loadControlConfig(isLive = false, lowRam = true)
        val vod = loadControlConfig(isLive = false)

        assertTrue(lowRamLive.minBufferMs <= live.minBufferMs)
        assertTrue(lowRamLive.maxBufferMs <= live.maxBufferMs)
        assertTrue(lowRamVod.minBufferMs <= vod.minBufferMs)
        assertTrue(lowRamVod.maxBufferMs <= vod.maxBufferMs)
        assertTrue(lowRamVod.backBufferMs <= vod.backBufferMs)
        assertEquals(0, lowRamLive.backBufferMs)
        assertTrue(lowRamVod.maxBufferMs >= lowRamVod.minBufferMs)
    }
}
