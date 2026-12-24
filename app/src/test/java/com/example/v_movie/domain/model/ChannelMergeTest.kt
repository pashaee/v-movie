package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelMergeTest {

    private fun channel(
        name: String,
        streamUrl: String = "http://stream/$name",
        source: ChannelSource = ChannelSource.M3U,
    ) = Channel(id = streamUrl, name = name, streamUrl = streamUrl, source = source)

    @Test
    fun `search results are listed before playlist channels`() {
        val merged = mergeChannels(
            primary = listOf(channel("Search Channel", source = ChannelSource.SEARCH)),
            secondary = listOf(channel("Playlist Channel")),
        )

        assertEquals(listOf("Search Channel", "Playlist Channel"), merged.map { it.name })
    }

    @Test
    fun `duplicate stream urls are removed keeping the first occurrence`() {
        val merged = mergeChannels(
            primary = listOf(
                channel("Search One", "http://stream/one.m3u8", ChannelSource.SEARCH),
            ),
            secondary = listOf(
                channel("Playlist One", "http://stream/one.m3u8"),
                channel("Playlist Two", "HTTP://STREAM/ONE.M3U8"),
            ),
        )

        assertEquals(listOf("Search One"), merged.map { it.name })
    }

    @Test
    fun `channels without stream url are dropped`() {
        val merged = mergeChannels(
            primary = listOf(channel("Broken", "   ", ChannelSource.SEARCH)),
            secondary = listOf(channel("Good")),
        )

        assertEquals(listOf("Good"), merged.map { it.name })
    }

    @Test
    fun `empty inputs produce empty list`() {
        assertEquals(emptyList<Channel>(), mergeChannels(emptyList(), emptyList()))
    }
}
