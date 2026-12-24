package com.example.v_movie.core.download

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Pure rules for deciding whether a stream URL can be handed to Android DownloadManager.
 * Only direct HTTP(S) file links are downloadable; HLS playlists (.m3u8) and blank/invalid
 * URLs are rejected with a user message.
 */
object DownloadRules {

    private val DIRECT_EXTENSIONS = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp", "ts", "mp3", "zip",
    )

    private val UNSUPPORTED_EXTENSIONS = setOf("m3u8", "m3u", "mpd")

    fun isDirectDownloadUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = url.trim().toHttpUrlOrNull() ?: return false
        if (parsed.scheme != "http" && parsed.scheme != "https") return false
        val fileName = parsed.pathSegments.lastOrNull().orEmpty()
        val extension = fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        if (extension in UNSUPPORTED_EXTENSIONS) return false
        return extension in DIRECT_EXTENSIONS
    }

    /**
     * Builds a safe file name for DownloadManager from the URL path (falls back to a generic
     * name when the URL has no usable last segment).
     */
    fun fileName(url: String, fallback: String = "v-movie-download"): String {
        val parsed = url.toHttpUrlOrNull()
        val raw = parsed?.pathSegments?.lastOrNull { it.isNotBlank() } ?: fallback
        val sanitized = raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return sanitized.ifBlank { fallback }
    }
}
