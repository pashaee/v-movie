package com.example.v_movie.ui.home

import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Country
import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.Season
import com.example.v_movie.domain.model.WatchProgress
import com.example.v_movie.domain.repository.LibraryRepository
import com.example.v_movie.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal fun movie(id: Int): Movie = Movie(
    id = id,
    title = "Movie $id",
    posterUrl = "poster-$id",
    coverUrl = null,
    year = 2026,
    imdb = 7.0,
    genres = emptyList(),
    streamUrl = "http://stream/$id",
)

internal fun movies(count: Int, startId: Int = 1): List<Movie> =
    List(count) { index -> movie(startId + index) }

internal class FakeMovieRepository : MovieRepository {

    val requestedQueries = mutableListOf<CatalogQuery>()
    val cachedPages = mutableMapOf<CatalogQuery, List<Movie>>()
    val mediaDetails = mutableMapOf<String, MediaDetail>()
    val seasonsCalls = mutableListOf<Pair<Int, Boolean>>()
    val searchQueries = mutableListOf<String>()

    var searchResult: Result<List<Movie>> = Result.success(emptyList())

    var pageHandler: suspend (CatalogQuery) -> Result<CatalogPage> = {
        Result.success(CatalogPage(movies = emptyList(), fromCache = false))
    }
    var genresResult: Result<List<Genre>> = Result.success(emptyList())
    var countriesResult: Result<List<Country>> = Result.success(emptyList())
    var seasonsResult: Result<List<Season>> = Result.success(emptyList())
    val forceRefreshCalls = mutableListOf<Boolean>()

    override suspend fun getCatalogPage(query: CatalogQuery): Result<CatalogPage> {
        requestedQueries += query
        return pageHandler(query)
    }

    override suspend fun getCachedCatalogPage(query: CatalogQuery): List<Movie> =
        cachedPages[query].orEmpty()

    override suspend fun getMediaDetail(id: Int, type: CatalogType): MediaDetail? =
        mediaDetails[FavoriteMedia.mediaKey(type, id)]

    override suspend fun getGenres(forceRefresh: Boolean): Result<List<Genre>> {
        forceRefreshCalls += forceRefresh
        return genresResult
    }

    override suspend fun getCountries(forceRefresh: Boolean): Result<List<Country>> = countriesResult

    override suspend fun search(query: String): Result<List<Movie>> {
        searchQueries += query
        return searchResult
    }

    override suspend fun getSeasons(serieId: Int, forceRefresh: Boolean): Result<List<Season>> {
        seasonsCalls += serieId to forceRefresh
        return seasonsResult
    }
}

internal class FakeLibraryRepository : LibraryRepository {

    val favoritesFlow = MutableStateFlow<List<FavoriteMedia>>(emptyList())
    val progressFlow = MutableStateFlow<List<WatchProgress>>(emptyList())
    var savedProgress = mutableListOf<WatchProgress>()

    override fun observeFavorites(): Flow<List<FavoriteMedia>> = favoritesFlow

    override fun observeIsFavorite(mediaKey: String): Flow<Boolean> =
        MutableStateFlow(favoritesFlow.value.any { it.mediaKey == mediaKey })

    override suspend fun setFavorite(detail: MediaDetail, favorite: Boolean) {
        val key = FavoriteMedia.mediaKey(detail.type, detail.id)
        val current = favoritesFlow.value.filterNot { it.mediaKey == key }
        favoritesFlow.value = if (favorite) {
            current + FavoriteMedia(
                id = detail.id,
                type = detail.type,
                title = detail.title,
                posterUrl = detail.posterUrl,
                year = detail.year,
                imdb = detail.imdb,
                addedAt = 1L,
            )
        } else {
            current
        }
    }

    override fun observeContinueWatching(limit: Int): Flow<List<WatchProgress>> = progressFlow

    override suspend fun getWatchProgress(contentKey: String): WatchProgress? =
        progressFlow.value.firstOrNull { it.contentKey == contentKey }

    override suspend fun saveWatchProgress(progress: WatchProgress) {
        savedProgress += progress
        progressFlow.value = progressFlow.value.filterNot { it.contentKey == progress.contentKey } +
            progress
    }
}
