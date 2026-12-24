package com.example.v_movie.domain.model

enum class ChannelSource(val apiValue: String) {
    M3U("m3u"),
    SEARCH("search"),
}

/**
 * Live TV channel from either the M3U playlist or the API search `channels` array.
 * [id] is derived from the stream URL so every entry stays unique in Room and in Compose keys.
 */
data class Channel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val group: String? = null,
    val logoUrl: String? = null,
    val language: String? = null,
    val country: String? = null,
    val source: ChannelSource = ChannelSource.M3U,
) {
    companion object {
        fun playableKey(channel: Channel): String = "channel_${channel.id.hashCode()}"
    }
}
