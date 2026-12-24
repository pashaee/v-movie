package com.example.v_movie.domain.model

import com.example.v_movie.BuildConfig

/**
 * Built-in Persian playlist (iptv-org `fas.m3u`). Declared at file level because an enum entry
 * initializer runs before the companion object of the enum class, so it cannot read
 * [TvCategory.PERSIAN_DEFAULT_URL] directly.
 */
private const val PERSIAN_DEFAULT_PLAYLIST = "https://iptv-org.github.io/iptv/languages/fas.m3u"

/**
 * The nine live TV playlists of the TV tab, shown as cards (icon + title).
 * Every category owns a unique [id] that partitions its Room cache and TTL metadata,
 * so channel lists (and their fallbacks) never mix between categories.
 *
 * [defaultPlaylistUrl] is the public playlist of each category. [playlistUrl] is the URL the app
 * really downloads: the primary [PERSIAN] list honours the build-time `IPTV_PLAYLIST_URL`
 * (BuildConfig field, fed by the CI Variables / env var) and falls back to its built-in default
 * when the build did not configure one, so the main playlist can be swapped without touching the
 * sources. The other eight categories always keep their own public playlist.
 */
enum class TvCategory(val id: String, val defaultPlaylistUrl: String) {
    PERSIAN(
        id = "persian",
        defaultPlaylistUrl = PERSIAN_DEFAULT_PLAYLIST,
    ),
    IRIB(
        id = "irib",
        defaultPlaylistUrl = "https://raw.githubusercontent.com/Samhouston010/persiana-tv-epg/main/final.m3u",
    ),
    NEWS(
        id = "news",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/news.m3u",
    ),
    MOVIES(
        id = "movies",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/movies.m3u",
    ),
    SPORTS(
        id = "sports",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/sports.m3u",
    ),
    MUSIC(
        id = "music",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/music.m3u",
    ),
    ENTERTAINMENT(
        id = "entertainment",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/entertainment.m3u",
    ),
    KIDS(
        id = "kids",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/kids.m3u",
    ),
    DOCUMENTARY(
        id = "documentary",
        defaultPlaylistUrl = "https://iptv-org.github.io/iptv/categories/documentary.m3u",
    ),
    ;

    /** Playlist URL actually used, with the build-time `IPTV_PLAYLIST_URL` override applied. */
    val playlistUrl: String
        get() = playlistUrlFor(this)

    companion object {
        /** Built-in Persian playlist; the default value of `BuildConfig.IPTV_PLAYLIST_URL`. */
        const val PERSIAN_DEFAULT_URL = PERSIAN_DEFAULT_PLAYLIST

        /**
         * The only category whose playlist can be pointed at another source at build time, so an
         * override can never silently change the other eight lists.
         */
        val OVERRIDABLE: TvCategory = PERSIAN

        /**
         * Resolves the playlist URL of [category]: [configuredUrl] wins for [OVERRIDABLE] when it
         * is not blank, otherwise the built-in [TvCategory.defaultPlaylistUrl] is used.
         */
        fun playlistUrlFor(
            category: TvCategory,
            configuredUrl: String = BuildConfig.IPTV_PLAYLIST_URL,
        ): String {
            val override = configuredUrl.trim()
            return if (category == OVERRIDABLE && override.isNotEmpty()) {
                override
            } else {
                category.defaultPlaylistUrl
            }
        }

        /** Card order of the TV tab. */
        val ordered: List<TvCategory> = entries

        fun fromId(id: String?): TvCategory? = entries.firstOrNull { it.id == id }
    }
}
