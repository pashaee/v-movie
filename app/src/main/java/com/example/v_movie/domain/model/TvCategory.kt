package com.example.v_movie.domain.model

/**
 * The nine live TV playlists of the TV tab, shown as cards (icon + title).
 * Every category owns a unique [id] that partitions its Room cache and TTL metadata,
 * so channel lists (and their fallbacks) never mix between categories.
 */
enum class TvCategory(val id: String, val playlistUrl: String) {
    PERSIAN(
        id = "persian",
        playlistUrl = "https://iptv-org.github.io/iptv/languages/fas.m3u",
    ),
    IRIB(
        id = "irib",
        playlistUrl = "https://raw.githubusercontent.com/Samhouston010/persiana-tv-epg/main/final.m3u",
    ),
    NEWS(
        id = "news",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/news.m3u",
    ),
    MOVIES(
        id = "movies",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/movies.m3u",
    ),
    SPORTS(
        id = "sports",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/sports.m3u",
    ),
    MUSIC(
        id = "music",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/music.m3u",
    ),
    ENTERTAINMENT(
        id = "entertainment",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/entertainment.m3u",
    ),
    KIDS(
        id = "kids",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/kids.m3u",
    ),
    DOCUMENTARY(
        id = "documentary",
        playlistUrl = "https://iptv-org.github.io/iptv/categories/documentary.m3u",
    ),
    ;

    companion object {
        /** Card order of the TV tab. */
        val ordered: List<TvCategory> = entries

        fun fromId(id: String?): TvCategory? = entries.firstOrNull { it.id == id }
    }
}
