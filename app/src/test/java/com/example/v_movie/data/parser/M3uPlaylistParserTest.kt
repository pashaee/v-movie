package com.example.v_movie.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream

class M3uPlaylistParserTest {

    private val parser = M3uPlaylistParser()

    private fun parse(
        playlist: String,
        maxChannels: Int = M3uPlaylistParser.DEFAULT_MAX_CHANNELS,
        maxLines: Int = M3uPlaylistParser.DEFAULT_MAX_LINES,
    ) = parser.parse(
        ByteArrayInputStream(playlist.toByteArray()),
        maxChannels = maxChannels,
        maxLines = maxLines,
    )

    @Test
    fun `parses standard playlist with attributes and names`() {
        val playlist = """
            #EXTM3U x-tvg-url="http://epg.example/guide.xml"
            #EXTINF:-1 tvg-id="A.ir@SD" tvg-logo="http://logo/a.png" group-title="News",Channel A
            http://stream.example/a.m3u8
            #EXTINF:-1 tvg-id="B.ir@HD" tvg-logo="http://logo/b.png" group-title="Movies",Channel B
            https://stream.example/b.m3u8
        """.trimIndent()

        val channels = parse(playlist)

        assertEquals(2, channels.size)
        val first = channels.first()
        assertEquals("Channel A", first.name)
        assertEquals("http://stream.example/a.m3u8", first.streamUrl)
        assertEquals("http://logo/a.png", first.logoUrl)
        assertEquals("News", first.group)
        assertEquals("http://stream.example/a.m3u8", first.id)
    }

    @Test
    fun `handles crlf line endings`() {
        val playlist = "#EXTM3U\r\n#EXTINF:-1 group-title=\"News\",Channel A\r\nhttp://stream.example/a.m3u8\r\n"

        assertEquals(1, parse(playlist).size)
    }

    @Test
    fun `ignores comments and extvlcopt between extinf and url`() {
        val playlist = """
            #EXTM3U
            # a plain comment
            #EXTINF:-1 group-title="Sports",Sport One
            #EXTVLCOPT:http-user-agent=Mozilla
            #EXTVLCOPT:network-caching=1000
            http://stream.example/sport.m3u8
        """.trimIndent()

        val channels = parse(playlist)

        assertEquals(1, channels.size)
        assertEquals("Sport One", channels.single().name)
        assertEquals("http://stream.example/sport.m3u8", channels.single().streamUrl)
    }

    @Test
    fun `extinf without following url is dropped and next entry still parses`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 group-title="News",Broken Entry
            #EXTINF:-1 group-title="News",Working Entry
            http://stream.example/ok.m3u8
        """.trimIndent()

        val channels = parse(playlist)

        assertEquals(listOf("Working Entry"), channels.map { it.name })
    }

    @Test
    fun `non http url lines are skipped`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Udp Channel
            udp://@239.0.0.1:1234
            #EXTINF:-1,File Channel
            file:///sdcard/a.m3u
            #EXTINF:-1,Good Channel
            http://stream.example/good.m3u8
        """.trimIndent()

        assertEquals(listOf("Good Channel"), parse(playlist).map { it.name })
    }

    @Test
    fun `name containing commas is split on the last comma`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-language="Persian" tvg-country="IR" group-title="News",News, Sports and More
            http://stream.example/multi.m3u8
        """.trimIndent()

        val channel = parse(playlist).single()

        assertEquals("News, Sports and More", channel.name)
        assertEquals("Persian", channel.language)
        assertEquals("IR", channel.country)
    }

    @Test
    fun `missing attributes keep null metadata`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,Plain Channel
            https://stream.example/plain.m3u8
        """.trimIndent()

        val channel = parse(playlist).single()

        assertEquals("Plain Channel", channel.name)
        assertNull(channel.group)
        assertNull(channel.logoUrl)
        assertNull(channel.language)
        assertNull(channel.country)
    }

    @Test
    fun `malformed extinf without comma is skipped`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 no comma here
            http://stream.example/bad.m3u8
            #EXTINF:-1,Good
            http://stream.example/good.m3u8
        """.trimIndent()

        assertEquals(listOf("Good"), parse(playlist).map { it.name })
    }

    @Test
    fun `max channels limit stops reading early`() {
        val playlist = (1..10).joinToString("\n") { index ->
            "#EXTINF:-1,Channel $index\nhttp://stream.example/$index.m3u8"
        }

        val channels = parse(playlist, maxChannels = 3)

        assertEquals(listOf("Channel 1", "Channel 2", "Channel 3"), channels.map { it.name })
    }

    @Test
    fun `cache sized channel cap stops parsing early`() {
        val playlist = (1..50).joinToString("\n") { index ->
            "#EXTINF:-1,Channel $index\nhttp://stream.example/$index.m3u8"
        }

        val channels = parse(playlist, maxChannels = 7)

        assertEquals(7, channels.size)
        assertEquals("Channel 7", channels.last().name)
    }

    @Test
    fun `max lines limit stops parsing`() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,First
            http://stream.example/1.m3u8
            #EXTINF:-1,Second
            http://stream.example/2.m3u8
        """.trimIndent()

        val channels = parse(playlist, maxLines = 3)

        assertEquals(listOf("First"), channels.map { it.name })
    }

    @Test
    fun `empty input returns empty list`() {
        assertEquals(emptyList<String>(), parse("").map { it.name })
    }
}
