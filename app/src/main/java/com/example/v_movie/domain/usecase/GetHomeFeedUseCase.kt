package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.CATALOG_PAGE_SIZE
import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.HOME_ROW_LIMIT
import com.example.v_movie.domain.model.HOME_YEAR_MAX_PAGES
import com.example.v_movie.domain.model.HomeFeed
import com.example.v_movie.domain.model.HomeRow
import com.example.v_movie.domain.model.HomeRowKind
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.MovieSort
import com.example.v_movie.domain.model.findAnimationGenreId
import com.example.v_movie.domain.model.selectHero
import com.example.v_movie.domain.model.selectYearItems
import com.example.v_movie.domain.model.uniqueKey
import com.example.v_movie.domain.repository.MovieRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * Builds the home feed: hero slides plus horizontal rows (New in 2026, latest movies,
 * latest series, latest animations). Fetches run in parallel and failures degrade gracefully
 * (a row is skipped) so a weak connection still shows something useful. The anime row is
 * intentionally not part of the home feed anymore (anime titles are reachable through the
 * "categories" page of the side drawer).
 */
class GetHomeFeedUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(forceGenres: Boolean = false): HomeFeed = coroutineScope {
        val genresDeferred = async {
            repository.getGenres(forceGenres).getOrDefault(emptyList())
        }
        val moviesPage0Deferred = async {
            repository.getCatalogPage(
                CatalogQuery(type = CatalogType.MOVIE, sort = MovieSort.CREATED, page = 0),
            )
        }
        val seriesPage0Deferred = async {
            repository.getCatalogPage(
                CatalogQuery(type = CatalogType.SERIES, sort = MovieSort.CREATED, page = 0),
            )
        }

        val genres = genresDeferred.await()
        val animationGenreId = findAnimationGenreId(genres)
        // The animation row only needs the genre list, so its page is requested right away and
        // overlaps with the two page-zero requests instead of waiting for them.
        val animationPageDeferred = async {
            if (animationGenreId == null) {
                // Safe fallback: no animation genre found -> reuse the newest movies page.
                moviesPage0Deferred.await()
            } else {
                repository.getCatalogPage(
                    CatalogQuery(
                        type = CatalogType.MOVIE,
                        genreId = animationGenreId,
                        sort = MovieSort.CREATED,
                        page = 0,
                    ),
                )
            }
        }

        val moviesPage0 = moviesPage0Deferred.await()
        val seriesPage0 = seriesPage0Deferred.await()

        // The two year scans never share a page (movies vs series), so they run together; the
        // pages inside one scan stay sequential to keep the Room detail cache churn low.
        val yearMoviesDeferred = async { collectYearCandidates(moviesPage0, CatalogType.MOVIE) }
        val yearSeriesDeferred = async { collectYearCandidates(seriesPage0, CatalogType.SERIES) }

        val animationPage = animationPageDeferred.await()
        val yearMovies = yearMoviesDeferred.await()
        val yearSeries = yearSeriesDeferred.await()

        // A page can repeat an item: every row/hero source is de-duplicated by id+type first.
        val latestMovies = moviesPage0.getOrNull()?.movies.orEmpty().distinctBy { it.uniqueKey() }
        val latestSeries = seriesPage0.getOrNull()?.movies.orEmpty().distinctBy { it.uniqueKey() }
        val animationMovies = animationPage.getOrNull()?.movies.orEmpty().distinctBy { it.uniqueKey() }

        val rows = buildList {
            val yearItems = selectYearItems(yearMovies.first, yearSeries.first)
            if (yearItems.isNotEmpty()) {
                add(HomeRow(kind = HomeRowKind.YEAR_2026, movies = yearItems))
            }
            if (latestMovies.isNotEmpty()) {
                add(HomeRow(kind = HomeRowKind.LATEST_MOVIES, movies = latestMovies.take(HOME_ROW_LIMIT)))
            }
            if (latestSeries.isNotEmpty()) {
                add(HomeRow(kind = HomeRowKind.LATEST_SERIES, movies = latestSeries.take(HOME_ROW_LIMIT)))
            }
            if (animationMovies.isNotEmpty()) {
                add(HomeRow(kind = HomeRowKind.ANIMATION, movies = animationMovies.take(HOME_ROW_LIMIT)))
            }
        }

        val fromCache = listOf(
            moviesPage0.getOrNull()?.fromCache == true,
            seriesPage0.getOrNull()?.fromCache == true,
            animationPage.getOrNull()?.fromCache == true,
            yearMovies.second,
            yearSeries.second,
        ).any { it }

        HomeFeed(
            hero = selectHero(latestMovies, latestSeries),
            rows = rows,
            fromCache = fromCache,
        )
    }

    /**
     * Scans up to [HOME_YEAR_MAX_PAGES] newest pages so the year row can still be filled when
     * page 0 has only a few matching items. Stops early once the row is full, the page is not
     * full (end of catalog) or the page budget is exhausted.
     */
    private suspend fun collectYearCandidates(
        firstPage: Result<CatalogPage>,
        type: CatalogType,
    ): Pair<List<Movie>, Boolean> {
        val collected = mutableListOf<Movie>()
        var current = firstPage
        var fromCache = false
        var page = 0

        while (page < HOME_YEAR_MAX_PAGES) {
            val result = current.getOrNull()
            val pageMovies = result?.movies.orEmpty()
            fromCache = fromCache || result?.fromCache == true
            collected += pageMovies

            val yearCount = selectYearItems(collected, emptyList()).size
            val pageIsFull = pageMovies.size >= CATALOG_PAGE_SIZE
            if (yearCount >= HOME_ROW_LIMIT || !pageIsFull) break

            page++
            if (page >= HOME_YEAR_MAX_PAGES) break
            current = repository.getCatalogPage(
                CatalogQuery(type = type, sort = MovieSort.CREATED, page = page),
            )
        }
        return collected to fromCache
    }
}
