package com.example.v_movie.core.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRulesTest {

    @Test
    fun `direct http media links are downloadable`() {
        assertTrue(DownloadRules.isDirectDownloadUrl("http://cdn.example/film/720p.mkv"))
        assertTrue(DownloadRules.isDirectDownloadUrl("https://cdn.example/film/movie.2026.mp4?token=abc"))
        assertTrue(DownloadRules.isDirectDownloadUrl("https://cdn.example/audio.mp3"))
    }

    @Test
    fun `hls playlists and manifests are not direct downloads`() {
        assertFalse(DownloadRules.isDirectDownloadUrl("https://cdn.example/live/index.m3u8"))
        assertFalse(DownloadRules.isDirectDownloadUrl("https://cdn.example/live/stream.mpd"))
        assertFalse(DownloadRules.isDirectDownloadUrl("https://cdn.example/list.m3u"))
    }

    @Test
    fun `blank, invalid and non http urls are rejected`() {
        assertFalse(DownloadRules.isDirectDownloadUrl(null))
        assertFalse(DownloadRules.isDirectDownloadUrl("   "))
        assertFalse(DownloadRules.isDirectDownloadUrl("not a url"))
        assertFalse(DownloadRules.isDirectDownloadUrl("ftp://cdn.example/file.mp4"))
        assertFalse(DownloadRules.isDirectDownloadUrl("https://cdn.example/download/movie"))
    }

    @Test
    fun `file name is derived from the last path segment and sanitized`() {
        assertEquals(
            "Movie.2026.1080p.mkv",
            DownloadRules.fileName("https://cdn.example/film/Movie.2026.1080p.mkv?token=1"),
        )
        assertEquals(
            "fallback-name",
            DownloadRules.fileName("https://cdn.example/", fallback = "fallback-name"),
        )
        assertEquals(
            "v-movie-download",
            DownloadRules.fileName("not a url episode_1.mp4"),
        )
    }
}
