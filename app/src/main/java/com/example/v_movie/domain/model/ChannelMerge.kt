package com.example.v_movie.domain.model

/**
 * Merges search-result channels (primary) with playlist channels (secondary),
 * dropping entries without a stream URL and de-duplicating by stream URL.
 */
fun mergeChannels(primary: List<Channel>, secondary: List<Channel>): List<Channel> {
    val seenStreams = mutableSetOf<String>()
    return (primary + secondary).filter { channel ->
        channel.streamUrl.isNotBlank() && seenStreams.add(channel.streamUrl.trim().lowercase())
    }
}
