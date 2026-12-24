package com.example.v_movie.ui.navigation

import android.net.Uri
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.domain.model.WatchProgress

object Routes {

    const val HOME = "home"
    const val SEARCH = "search"
    const val TV = "tv"

    // Dedicated tab destinations (each tab must have its own route pattern, otherwise
    // NavController treats Movies and Series as the same destination and tab clicks no-op).
    const val MOVIES = "movies"
    const val SERIES = "series"
    const val FAVORITES = "favorites"

    // "Categories" page and the detail page of one genre (pushed screens, bottom bar hidden).
    const val GENRES = "genres"
    const val ARG_GENRE_ID = "genreId"
    const val ARG_GENRE_NAME = "genreName"
    const val GENRE = "genre/{$ARG_GENRE_ID}/{$ARG_GENRE_NAME}"

    const val ARG_CATEGORY_KIND = "categoryKind"
    const val CATEGORY = "category/{$ARG_CATEGORY_KIND}"

    const val ARG_TYPE = "type"
    const val ARG_ID = "id"
    const val ARG_URL = "url"
    const val ARG_TITLE = "title"
    const val ARG_KEY = "key"
    const val ARG_MEDIA_ID = "mediaId"
    const val ARG_EPISODE_ID = "episodeId"
    const val ARG_EPISODE_TITLE = "episodeTitle"
    const val ARG_LIVE = "live"

    const val DETAIL = "detail/{$ARG_TYPE}/{$ARG_ID}"

    fun category(kind: CategoryKind): String = "category/${kind.routeValue}"

    const val PLAYER =
        "player?$ARG_URL={$ARG_URL}&$ARG_TITLE={$ARG_TITLE}&$ARG_KEY={$ARG_KEY}" +
            "&$ARG_TYPE={$ARG_TYPE}&$ARG_MEDIA_ID={$ARG_MEDIA_ID}" +
            "&$ARG_EPISODE_ID={$ARG_EPISODE_ID}&$ARG_EPISODE_TITLE={$ARG_EPISODE_TITLE}" +
            "&$ARG_LIVE={$ARG_LIVE}"

    fun detail(type: CatalogType, id: Int): String = "detail/${type.apiValue}/$id"

    fun genre(genreId: Int, genreName: String): String =
        "genre/$genreId/${Uri.encode(genreName)}"

    fun player(request: PlayRequest): String = buildString {
        append("player?$ARG_URL=").append(Uri.encode(request.url))
        append("&$ARG_TITLE=").append(Uri.encode(request.title))
        append("&$ARG_KEY=").append(Uri.encode(request.contentKey))
        append("&$ARG_TYPE=").append(request.type.apiValue)
        append("&$ARG_MEDIA_ID=").append(request.mediaId)
        append("&$ARG_EPISODE_ID=").append(request.episodeId ?: NO_EPISODE)
        append("&$ARG_EPISODE_TITLE=").append(Uri.encode(request.episodeTitle.orEmpty()))
        append("&$ARG_LIVE=").append(request.isLive)
    }

    /**
     * Backwards compatible entry point used by the phase-2 player route (URL only).
     */
    fun player(url: String?): String = player(
        PlayRequest(
            url = url.orEmpty(),
            title = "",
            contentKey = WatchProgress.movieKey(NO_MEDIA_ID),
            type = CatalogType.MOVIE,
            mediaId = NO_MEDIA_ID,
        ),
    )

    const val NO_EPISODE = -1
    const val NO_MEDIA_ID = -1
}

