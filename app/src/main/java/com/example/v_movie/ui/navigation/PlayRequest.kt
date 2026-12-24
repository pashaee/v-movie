package com.example.v_movie.ui.navigation

import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.WatchProgress

/**
 * Everything the player needs to start playback and later store watch progress.
 * [isLive] marks IPTV channels: they must never be resumed or stored as watch progress.
 */
data class PlayRequest(
    val url: String,
    val title: String,
    val contentKey: String,
    val type: CatalogType,
    val mediaId: Int,
    val episodeId: Int? = null,
    val episodeTitle: String? = null,
    val isLive: Boolean = false,
) {
    companion object {
        fun fromProgress(progress: WatchProgress): PlayRequest = PlayRequest(
            url = progress.streamUrl,
            title = progress.title,
            contentKey = progress.contentKey,
            type = progress.type,
            mediaId = progress.mediaId,
            episodeId = progress.episodeId,
            episodeTitle = progress.episodeTitle,
        )

        fun fromChannel(channel: Channel): PlayRequest = PlayRequest(
            url = channel.streamUrl,
            title = channel.name,
            contentKey = Channel.playableKey(channel),
            type = CatalogType.MOVIE,
            mediaId = 0,
            isLive = true,
        )
    }
}
