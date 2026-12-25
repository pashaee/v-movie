package com.example.v_movie.data.repository

import com.example.v_movie.core.time.TimeSource
import com.example.v_movie.data.local.CacheMetadataEntity
import com.example.v_movie.data.local.CachedCatalogDao
import com.example.v_movie.data.local.CachedChannelDao
import com.example.v_movie.data.local.CachedChannelEntity
import com.example.v_movie.data.local.CachedCountryEntity
import com.example.v_movie.data.local.CachedGenreEntity
import com.example.v_movie.data.local.CachedMediaDao
import com.example.v_movie.data.local.CachedMediaEntity
import com.example.v_movie.data.local.CachedMovieDao
import com.example.v_movie.data.local.CachedMovieEntity
import com.example.v_movie.data.local.CachedSeasonsEntity
import com.example.v_movie.data.local.FavoriteEntity
import com.example.v_movie.data.local.LibraryDao
import com.example.v_movie.data.local.WatchProgressEntity
import com.example.v_movie.data.remote.ApiService
import com.example.v_movie.data.remote.PlaylistProvider
import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.ChannelSource
import com.example.v_movie.data.remote.dto.CountryDto
import com.example.v_movie.data.remote.dto.GenreDto
import com.example.v_movie.data.remote.dto.MovieDto
import com.example.v_movie.data.remote.dto.SearchChannelDto
import com.example.v_movie.data.remote.dto.SearchResponseDto
import com.example.v_movie.data.remote.dto.SeasonDto
import com.example.v_movie.data.remote.dto.SerieDto
import com.example.v_movie.data.remote.dto.SourceDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal fun movieDto(id: Int, type: String = "movie"): MovieDto = MovieDto(
    id = id,
    type = type,
    title = "Movie $id",
    description = "Description $id",
    year = 2026,
    imdb = 7.0,
    image = "poster-$id",
    sources = listOf(
        SourceDto(id = id, quality = "720", type = "mkv", url = "http://stream/$id"),
        SourceDto(id = id + 1, quality = "1080", type = "mkv", url = "http://stream/hd/$id"),
    ),
)

internal fun seasonDto(id: Int, episodeIds: List<Int>): SeasonDto = SeasonDto(
    id = id,
    title = "Season $id",
    episodes = episodeIds.map { episodeId ->
        com.example.v_movie.data.remote.dto.EpisodeDto(
            id = episodeId,
            title = "Episode $episodeId",
            sources = listOf(SourceDto(id = episodeId, url = "http://episode/$episodeId")),
        )
    },
)

internal class FakeApiService : ApiService {

    val movieCalls = mutableListOf<Triple<Int, String, Int>>()
    val serieCalls = mutableListOf<Triple<Int, String, Int>>()
    val countryCalls = mutableListOf<Triple<Int, String, Int>>()
    val searchCalls = mutableListOf<String>()
    val seasonCalls = mutableListOf<Int>()
    var genresCalls = 0
    var countriesCalls = 0

    var moviesHandler: (genreId: Int, sort: String, page: Int) -> List<MovieDto> = { _, _, _ -> emptyList() }
    var seriesHandler: (genreId: Int, sort: String, page: Int) -> List<SerieDto> = { _, _, _ -> emptyList() }
    var countryHandler: (countryId: Int, sort: String, page: Int) -> List<MovieDto> = { _, _, _ -> emptyList() }
    var searchHandler: (query: String) -> List<MovieDto> = { emptyList() }
    var searchChannelsHandler: (query: String) -> List<SearchChannelDto> = { emptyList() }
    var seasonsHandler: (serieId: Int) -> List<SeasonDto> = { emptyList() }
    var genresHandler: () -> List<GenreDto> = { emptyList() }
    var countriesHandler: () -> List<CountryDto> = { emptyList() }

    override suspend fun getMovies(genreId: Int, sort: String, page: Int, key: String): List<MovieDto> {
        movieCalls += Triple(genreId, sort, page)
        return moviesHandler(genreId, sort, page)
    }

    override suspend fun getSeries(genreId: Int, sort: String, page: Int, key: String): List<SerieDto> {
        serieCalls += Triple(genreId, sort, page)
        return seriesHandler(genreId, sort, page)
    }

    override suspend fun getMoviesByCountry(
        countryId: Int,
        sort: String,
        page: Int,
        key: String,
    ): List<MovieDto> {
        countryCalls += Triple(countryId, sort, page)
        return countryHandler(countryId, sort, page)
    }

    override suspend fun search(query: String, key: String): SearchResponseDto {
        searchCalls += query
        return SearchResponseDto(
            posters = searchHandler(query),
            channels = searchChannelsHandler(query),
        )
    }

    override suspend fun getGenres(key: String): List<GenreDto> {
        genresCalls++
        return genresHandler()
    }

    override suspend fun getCountries(key: String): List<CountryDto> {
        countriesCalls++
        return countriesHandler()
    }

    override suspend fun getSeasons(serieId: Int, key: String): List<SeasonDto> {
        seasonCalls += serieId
        return seasonsHandler(serieId)
    }
}

internal class FakeCachedMovieDao : CachedMovieDao {

    private val pages = mutableMapOf<String, List<CachedMovieEntity>>()

    override fun observeByKey(cacheKey: String): Flow<List<CachedMovieEntity>> =
        flowOf(pages[cacheKey].orEmpty())

    override suspend fun getByKey(cacheKey: String): List<CachedMovieEntity> =
        pages[cacheKey].orEmpty().sortedBy { it.position }

    override suspend fun findFirstById(id: Int, type: String): CachedMovieEntity? =
        pages.values.flatten().firstOrNull { movie -> movie.id == id && movie.type == type }

    override suspend fun deleteByKey(cacheKey: String) {
        pages.remove(cacheKey)
    }

    /** Makes the next inserts fail, like a full disk or a broken row would. */
    var failUpsert = false

    /** Emulates the Room transaction of the real DAO: a failure rolls every change back. */
    override suspend fun replaceKey(cacheKey: String, movies: List<CachedMovieEntity>) {
        val snapshot = pages.toMap()
        try {
            super.replaceKey(cacheKey, movies)
        } catch (error: Exception) {
            pages.clear()
            pages.putAll(snapshot)
            throw error
        }
    }

    override suspend fun upsertAll(movies: List<CachedMovieEntity>) {
        check(!failUpsert) { "insert failed" }
        movies.groupBy { it.cacheKey }.forEach { (key, incoming) ->
            val kept = pages[key].orEmpty().filter { old -> incoming.none { it.cacheId == old.cacheId } }
            pages[key] = (kept + incoming).sortedBy { it.position }
        }
    }

    /** Emulates the SQL page pruning: the most recently written keys survive. */
    override suspend fun pruneToPageLimit(keepPages: Int) {
        if (pages.size <= keepPages) return
        val keep = pages.keys.toList().takeLast(keepPages).toSet()
        pages.keys.filterNot { it in keep }.forEach { pages.remove(it) }
    }

    fun saved(cacheKey: String): List<CachedMovieEntity> = pages[cacheKey].orEmpty()

    fun pageKeys(): Set<String> = pages.keys.toSet()
}

internal class FakeCachedCatalogDao : CachedCatalogDao {

    private val genres = mutableListOf<CachedGenreEntity>()
    private val countries = mutableListOf<CachedCountryEntity>()
    private val metadata = mutableMapOf<String, Long>()

    override suspend fun getGenres(): List<CachedGenreEntity> = genres.sortedBy { it.position }

    override suspend fun upsertGenres(genres: List<CachedGenreEntity>) {
        this.genres.removeAll { old -> genres.any { it.id == old.id } }
        this.genres.addAll(genres)
    }

    override suspend fun clearGenres() = genres.clear()

    override suspend fun getCountries(): List<CachedCountryEntity> = countries.sortedBy { it.position }

    override suspend fun upsertCountries(countries: List<CachedCountryEntity>) {
        this.countries.removeAll { old -> countries.any { it.id == old.id } }
        this.countries.addAll(countries)
    }

    override suspend fun clearCountries() = countries.clear()

    override suspend fun getUpdatedAt(key: String): Long? = metadata[key]

    override suspend fun upsertMetadata(metadata: CacheMetadataEntity) {
        this.metadata[metadata.key] = metadata.updatedAt
    }
}

internal class FakeCachedMediaDao : CachedMediaDao {

    val media = mutableMapOf<String, CachedMediaEntity>()
    val seasons = mutableMapOf<Int, CachedSeasonsEntity>()

    override suspend fun getByKey(mediaKey: String): CachedMediaEntity? = media[mediaKey]

    override suspend fun upsertAll(media: List<CachedMediaEntity>) {
        media.forEach { entity -> this.media[entity.mediaKey] = entity }
    }

    /** Emulates the SQL LRU pruning: entries with the newest `updatedAt` survive. */
    override suspend fun pruneToEntryLimit(keepEntries: Int) {
        if (media.size <= keepEntries) return
        val keep = media.values
            .sortedByDescending { it.updatedAt }
            .take(keepEntries)
            .map { it.mediaKey }
            .toSet()
        media.keys.filterNot { it in keep }.forEach { media.remove(it) }
    }

    override suspend fun getSeasons(serieId: Int): CachedSeasonsEntity? = seasons[serieId]

    override suspend fun upsertSeasons(seasons: CachedSeasonsEntity) {
        this.seasons[seasons.serieId] = seasons
    }
}

internal class FakeLibraryDao : LibraryDao {

    val favorites = linkedMapOf<String, FavoriteEntity>()
    val progress = linkedMapOf<String, WatchProgressEntity>()

    override fun observeFavorites(): Flow<List<FavoriteEntity>> =
        flowOf(favorites.values.sortedByDescending { it.addedAt })

    override fun observeIsFavorite(mediaKey: String): Flow<Boolean> =
        flowOf(favorites.containsKey(mediaKey))

    override suspend fun upsertFavorite(favorite: FavoriteEntity) {
        favorites[favorite.mediaKey] = favorite
    }

    override suspend fun deleteFavorite(mediaKey: String) {
        favorites.remove(mediaKey)
    }

    override fun observeContinueWatching(limit: Int): Flow<List<WatchProgressEntity>> =
        flowOf(progress.values.sortedByDescending { it.updatedAt }.take(limit))

    override suspend fun getProgress(contentKey: String): WatchProgressEntity? = progress[contentKey]

    override suspend fun upsertProgress(progress: WatchProgressEntity) {
        this.progress[progress.contentKey] = progress
    }
}

internal class FakeTimeSource(var current: Long = 1_000_000L) : TimeSource {
    override fun now(): Long = current
}

internal class FakeCachedChannelDao : CachedChannelDao {

    private val channels = linkedMapOf<String, CachedChannelEntity>()

    private fun key(category: String, id: String): String = "${category}_$id"

    override suspend fun getByCategory(category: String): List<CachedChannelEntity> =
        channels.values.filter { it.category == category }.sortedBy { it.position }

    /** Makes the next inserts fail, like a full disk or a broken row would. */
    var failUpsert = false

    /** Emulates the Room transaction of the real DAO: a failure rolls every change back. */
    override suspend fun replaceCategory(category: String, channels: List<CachedChannelEntity>) {
        val snapshot = LinkedHashMap(this.channels)
        try {
            super.replaceCategory(category, channels)
        } catch (error: Exception) {
            this.channels.clear()
            this.channels.putAll(snapshot)
            throw error
        }
    }

    override suspend fun upsertAll(channels: List<CachedChannelEntity>) {
        check(!failUpsert) { "insert failed" }
        channels.forEach { entity -> this.channels[key(entity.category, entity.id)] = entity }
    }

    override suspend fun clearByCategory(category: String) {
        channels.values.removeAll { it.category == category }
    }

    fun stored(category: String? = null): List<CachedChannelEntity> =
        channels.values.filter { category == null || it.category == category }.toList()
}

internal class FakePlaylistProvider : PlaylistProvider {

    var calls = 0
    val requestedUrls = mutableListOf<String>()
    val requestedLimits = mutableListOf<Int>()
    var handler: (String) -> List<Channel> = { emptyList() }

    override suspend fun fetchChannels(playlistUrl: String, maxChannels: Int): List<Channel> {
        calls++
        requestedUrls += playlistUrl
        requestedLimits += maxChannels
        // Emulates the streaming parser, which stops reading once maxChannels are collected.
        return handler(playlistUrl).take(maxChannels)
    }
}

internal fun channel(
    name: String,
    streamUrl: String = "http://stream/$name",
    group: String? = "News",
    source: ChannelSource = ChannelSource.M3U,
): Channel = Channel(
    id = streamUrl,
    name = name,
    streamUrl = streamUrl,
    group = group,
    logoUrl = null,
    source = source,
)
