package com.example.v_movie.data.parser

import com.example.v_movie.domain.model.Channel
import java.io.InputStream
import javax.inject.Inject

/**
 * Streaming M3U parser: reads the playlist line by line (never the whole file into a
 * String), so a multi-megabyte playlist cannot cause OOM on low-RAM devices.
 *
 * Supported lines:
 *  - `#EXTINF:-1 tvg-id=".." tvg-logo=".." group-title=".." tvg-language=".." tvg-country="..",Name`
 *  - `#EXTM3U`, `#EXTVLCOPT` and any other `#...` line are ignored
 *  - the first non-comment line after `#EXTINF` is treated as the stream URL
 */
class M3uPlaylistParser @Inject constructor() {

    fun parse(
        input: InputStream,
        maxChannels: Int = DEFAULT_MAX_CHANNELS,
        maxLines: Int = DEFAULT_MAX_LINES,
    ): List<Channel> {
        val channels = ArrayList<Channel>()
        var pending: PendingEntry? = null
        var lineNumber = 0

        input.bufferedReader(Charsets.UTF_8).use { reader ->
            while (lineNumber < maxLines && channels.size < maxChannels) {
                val rawLine = reader.readLine() ?: break
                lineNumber++
                val line = rawLine.trim()
                if (line.isEmpty()) continue

                when {
                    line.startsWith(EXTINF_PREFIX, ignoreCase = true) -> {
                        pending = parseExtInf(line)
                    }

                    line.startsWith("#") -> Unit

                    pending != null -> {
                        if (isStreamUrl(line)) {
                            channels += pending.toChannel(line)
                        }
                        pending = null
                    }
                }
            }
        }
        return channels
    }

    private fun parseExtInf(line: String): PendingEntry? {
        val commaIndex = firstUnquotedComma(line) ?: return null
        if (commaIndex == line.lastIndex) return null

        val attributes = line.substring(0, commaIndex)
        val name = line.substring(commaIndex + 1).trim()
        if (name.isEmpty()) return null

        val attrs = extractAttributes(attributes)
        return PendingEntry(
            name = name,
            group = attrs[ATTR_GROUP]?.takeIf { it.isNotBlank() },
            logoUrl = attrs[ATTR_LOGO]?.takeIf { it.isNotBlank() },
            language = attrs[ATTR_LANGUAGE]?.takeIf { it.isNotBlank() },
            country = attrs[ATTR_COUNTRY]?.takeIf { it.isNotBlank() },
        )
    }

    /**
     * The display name starts after the first comma that is outside quoted attribute values,
     * so commas inside the name itself are preserved.
     */
    private fun firstUnquotedComma(line: String): Int? {
        var inQuotes = false
        for (index in line.indices) {
            when (line[index]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) return index
            }
        }
        return null
    }

    private fun extractAttributes(text: String): Map<String, String> {
        val result = HashMap<String, String>()
        for (match in ATTRIBUTE_REGEX.findAll(text)) {
            result[match.groupValues[1].lowercase()] = match.groupValues[2]
        }
        return result
    }

    private fun isStreamUrl(line: String): Boolean =
        line.startsWith("http://", ignoreCase = true) ||
            line.startsWith("https://", ignoreCase = true)

    private data class PendingEntry(
        val name: String,
        val group: String?,
        val logoUrl: String?,
        val language: String?,
        val country: String?,
    ) {
        fun toChannel(streamUrl: String): Channel = Channel(
            id = streamUrl,
            name = name,
            streamUrl = streamUrl,
            group = group,
            logoUrl = logoUrl,
            language = language,
            country = country,
        )
    }

    companion object {
        const val DEFAULT_MAX_CHANNELS = 5_000
        const val DEFAULT_MAX_LINES = 60_000

        private const val EXTINF_PREFIX = "#EXTINF"
        private const val ATTR_GROUP = "group-title"
        private const val ATTR_LOGO = "tvg-logo"
        private const val ATTR_LANGUAGE = "tvg-language"
        private const val ATTR_COUNTRY = "tvg-country"
        private val ATTRIBUTE_REGEX = Regex("([A-Za-z0-9_-]+)=\"([^\"]*)\"")
    }
}
