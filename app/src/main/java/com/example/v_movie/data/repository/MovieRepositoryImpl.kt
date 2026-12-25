package com.example.v_movie.data.repository

import com.example.v_movie.core.cache.CacheLimits
import com.example.v_movie.core.cache.cacheLimits
import com.example.v_movie.core.di.IoDispatcher
import com.example.v_movie.core.time.TimeSource
import com.example.v_movie.data.local.CacheKeyFactory
import com.example.v_movie.data.local.CacheMetadataEntity
import com.example.v_movie.data.local.CachedCatalogDao
import com.example.v_movie.data.local.CachedMediaDao
import com.example.v_movie.data.local.CachedMovieDao
import com.example.v_movie.data.local.CachedSeasonsEntity
import com.example.v_movie.data.mapper.decodeSeasons
import com.example.v_movie.data.mapper.encodeSeasons
import com.example.v_movie.data.mapper.toCacheEntity
import com.example.v_movie.data.mapper.toDetail
import com.example.v_movie.data.mapper.toDomain
import com.example.v_movie.data.mapper.toEntity
import com.example.v_movie.data.remote.ApiService
import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Country
import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.Season
import com.example.v_movie.domain.model.uniqueKey
import com.example.v_movie.domain.repository.MovieRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remote-first repository:
 * - catalog pages are stored in Room per `cacheKey` and served from cache when the network fails,
 * - genre/country filter lists are cached with a TTL (or refreshed manually),
 * - all network work runs on the IO dispatcher.
 */
@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val cachedMovieDao: CachedMovieDao,
    private val cachedCatalogDao: CachedCatalogDao,
    private val cachedMediaDao: CachedMediaDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    private val limits: CacheLimits = cacheLimits(lowRam = false),
) : MovieRepository {

    override suspend fun getCatalogPage(query: CatalogQuery): Result<CatalogPage> =
        withContext(ioDispatcher) {
            val cacheKey = CacheKeyFactory.catalogKey(query)
            try {
                val payload = fetchCatalogPage(query)
                cachePage(cacheKey, payload)
                Result.success(CatalogPage(movies = payload.movies, fromCache = false))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                val cached = cachedMovieDao.getByKey(cacheKey).map { it.toDomain() }
                if (cached.isNotEmpty()) {
                    Result.success(CatalogPage(movies = cached, fromCache = true))
                } else {
                    Result.failure(error)
                }
            }
        }

    override suspend fun getCachedCatalogPage(query: CatalogQuery): List<Movie> =
        withContext(ioDispatcher) {
            runCatching {
                cachedMovieDao.getByKey(CacheKeyFactory.catalogKey(query)).map { it.toDomain() }
            }.getOrDefault(emptyList())
        }

    /**
     * Detail of an item. The API exposes no single-item endpoint, so the entry is normally read
     * from the detail cache. When it was pruned (or never seen) the item is recovered through the
     * title still present in the list cache and the search endpoint, so a favorite or a
     * continue-watching entry never dead-ends on "not found".
     */
    override suspend fun getMediaDetail(id: Int, type: CatalogType): MediaDetail? =
        withContext(ioDispatcher) {
            val mediaKey = FavoriteMedia.mediaKey(type, id)
            runCatching { cachedMediaDao.getByKey(mediaKey)?.toDomain() }.getOrNull()
                ?.let { cached -> return@withContext cached }

            val title = runCatching { cachedMovieDao.findFirstById(id, type.apiValue)?.title }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: return@withContext null

            val results = runCatching { api.search(title).posters }.getOrNull().orEmpty()
            val match = results.firstOrNull { dto ->
                dto.id == id && CatalogType.fromApi(dto.type) == type
            } ?: results.firstOrNull { dto -> dto.id == id } ?: return@withContext null
            val detail = match.toDetail()
            cacheDetails(listOf(detail))
            detail
        }

    override suspend fun getGenres(forceRefresh: Boolean): Result<List<Genre>> = cachedList(
        metaKey = META_GENRES,
        forceRefresh = forceRefresh,
        readCache = { cachedCatalogDao.getGenres().map { it.toDomain() } },
        writeCache = { genres ->
            cachedCatalogDao.clearGenres()
            cachedCatalogDao.upsertGenres(genres.mapIndexed { index, genre -> genre.toEntity(index) })
        },
        fetch = { api.getGenres().map { it.toDomain() } },
    )

    override suspend fun getCountries(forceRefresh: Boolean): Result<List<Country>> = cachedList(
        metaKey = META_COUNTRIES,
        forceRefresh = forceRefresh,
        readCache = { cachedCatalogDao.getCountries().map { it.toDomain() } },
        writeCache = { countries ->
            cachedCatalogDao.clearCountries()
            cachedCatalogDao.upsertCountries(
                countries.mapIndexed { index, country -> country.toEntity(index) },
            )
        },
        fetch = { api.getCountries().map { it.toDomain() } },
    )

    override suspend fun search(query: String): Result<List<Movie>> = withContext(ioDispatcher) {
        try {
            // The search endpoint can repeat an item; keep the first occurrence of each id+type.
            val dtos = api.search(query).posters.distinctBy { it.toDomain().uniqueKey() }
            val movies = dtos.map { it.toDomain() }
            cacheDetails(dtos.map { it.toDetail() })
            Result.success(movies)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    override suspend fun getSeasons(serieId: Int, forceRefresh: Boolean): Result<List<Season>> =
        withContext(ioDispatcher) {
            val cached = runCatching { cachedMediaDao.getSeasons(serieId) }.getOrNull()
            val isFresh = !forceRefresh &&
                cached != null &&
                timeSource.now() - cached.updatedAt <= CATALOG_LIST_TTL_MS
            if (isFresh) {
                val seasons = decodeSeasons(cached.payloadJson)
                if (seasons.isNotEmpty()) return@withContext Result.success(seasons)
            }
            try {
                val remote = api.getSeasons(serieId).map { it.toDomain() }
                runCatching {
                    cachedMediaDao.upsertSeasons(
                        CachedSeasonsEntity(
                            serieId = serieId,
                            payloadJson = encodeSeasons(remote),
                            updatedAt = timeSource.now(),
                        ),
                    )
                }
                Result.success(remote)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                val fallback = cached?.let { decodeSeasons(it.payloadJson) }.orEmpty()
                if (fallback.isNotEmpty()) Result.success(fallback) else Result.failure(error)
            }
        }

    private data class CatalogPayload(
        val movies: List<Movie>,
        val details: List<MediaDetail>,
    )

    private suspend fun fetchCatalogPage(query: CatalogQuery): CatalogPayload = when {
        query.type == CatalogType.SERIES -> {
            val dtos = api.getSeries(query.genreId, query.sort.apiValue, query.page)
            CatalogPayload(
                movies = dtos.map { it.toDomain() },
                details = dtos.map { it.toDetail() },
            )
        }

        query.countryId != CatalogQuery.NO_COUNTRY -> {
            val dtos = api.getMoviesByCountry(query.countryId, query.sort.apiValue, query.page)
            CatalogPayload(
                movies = dtos.map { it.toDomain() },
                details = dtos.map { it.toDetail() },
            )
        }

        else -> {
            val dtos = api.getMovies(query.genreId, query.sort.apiValue, query.page)
            CatalogPayload(
                movies = dtos.map { it.toDomain() },
                details = dtos.map { it.toDetail() },
            )
        }
    }

    private suspend fun <T> cachedList(
        metaKey: String,
        forceRefresh: Boolean,
        readCache: suspend () -> List<T>,
        writeCache: suspend (List<T>) -> Unit,
        fetch: suspend () -> List<T>,
    ): Result<List<T>> = withContext(ioDispatcher) {
        if (!forceRefresh && isFresh(metaKey)) {
            val cached = readCache()
            if (cached.isNotEmpty()) return@withContext Result.success(cached)
        }
        try {
            val remote = fetch()
            runCatching {
                writeCache(remote)
                cachedCatalogDao.upsertMetadata(CacheMetadataEntity(metaKey, timeSource.now()))
            }
            Result.success(remote)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            val cached = readCache()
            if (cached.isNotEmpty()) Result.success(cached) else Result.failure(error)
        }
    }

    private suspend fun isFresh(metaKey: String): Boolean {
        val updatedAt = cachedCatalogDao.getUpdatedAt(metaKey) ?: return false
        return timeSource.now() - updatedAt <= CATALOG_LIST_TTL_MS
    }

    private suspend fun cachePage(cacheKey: String, payload: CatalogPayload) {
        runCatching {
            cachedMovieDao.replaceKey(
                cacheKey,
                payload.movies.mapIndexed { position, movie -> movie.toEntity(cacheKey, position) },
            )
            // Low-RAM friendly retention: keep only the newest pages.
            cachedMovieDao.pruneToPageLimit(limits.maxCatalogPages)
        }
        cacheDetails(payload.details)
    }

    private suspend fun cacheDetails(details: List<MediaDetail>) {
        if (details.isEmpty()) return
        runCatching {
            val now = timeSource.now()
            cachedMediaDao.upsertAll(details.map { it.toCacheEntity(now) })
            // LRU pruning of the detail cache so it stays bounded on weak devices.
            cachedMediaDao.pruneToEntryLimit(limits.maxMediaEntries)
        }
    }

    private companion object {
        const val CATALOG_LIST_TTL_MS = 24 * 60 * 60 * 1000L
        const val META_GENRES = "genres"
        const val META_COUNTRIES = "countries"
    }
}
