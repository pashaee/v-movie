package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.CATALOG_PAGE_SIZE
import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.HOME_HERO_LIMIT
import com.example.v_movie.domain.model.HOME_ROW_LIMIT
import com.example.v_movie.domain.model.HomeRowKind
import com.example.v_movie.ui.home.FakeMovieRepository
import com.example.v_movie.ui.home.movie
import com.example.v_movie.ui.home.movies
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GetHomeFeedUseCaseTest {

    private val repository = FakeMovieRepository()
    private val useCase = GetHomeFeedUseCase(repository)

    @Test
    fun `rows are capped at ten items and animation uses the detected genre id`() = runTest {
        repository.genresResult = Result.success(listOf(Genre(1, "درام"), Genre(3, "انیمیشن + انیمه")))
        repository.pageHandler = { query ->
            when {
                query.type == CatalogType.SERIES ->
                    Result.success(CatalogPage(movies(14, 500), false))

                query.genreId == 3 -> Result.success(CatalogPage(movies(15, 900), false))

                else -> Result.success(CatalogPage(movies(20, 100), false))
            }
        }

        val feed = useCase()

        val latestMovies = feed.rows.first { it.kind == HomeRowKind.LATEST_MOVIES }
        val latestSeries = feed.rows.first { it.kind == HomeRowKind.LATEST_SERIES }
        val animation = feed.rows.first { it.kind == HomeRowKind.ANIMATION }

        assertEquals(HOME_ROW_LIMIT, latestMovies.movies.size)
        assertEquals(HOME_ROW_LIMIT, latestSeries.movies.size)
        assertEquals(HOME_ROW_LIMIT, animation.movies.size)
        assertTrue(animation.movies.all { it.id in 900..914 })
        assertTrue(repository.requestedQueries.any { it.genreId == 3 && it.type == CatalogType.MOVIE })
        assertTrue(feed.hero.size <= HOME_HERO_LIMIT)
    }

    @Test
    fun `animation row falls back to newest movies when no animation genre exists`() = runTest {
        repository.genresResult = Result.success(listOf(Genre(1, "درام")))
        repository.pageHandler = { query ->
            Result.success(
                CatalogPage(movies(12, if (query.type == CatalogType.MOVIE) 1 else 500), false),
            )
        }

        val feed = useCase()

        val animation = feed.rows.first { it.kind == HomeRowKind.ANIMATION }
        assertEquals(HOME_ROW_LIMIT, animation.movies.size)
        assertTrue(repository.requestedQueries.none { it.genreId != CatalogQuery.NO_GENRE })
    }

    @Test
    fun `network failures return an empty feed instead of throwing`() = runTest {
        repository.genresResult = Result.failure(IOException("offline"))
        repository.pageHandler = { Result.failure(IOException("offline")) }

        val feed = useCase()

        assertTrue(feed.hero.isEmpty())
        assertTrue(feed.rows.isEmpty())
    }

    @Test
    fun `year row scans extra pages when page zero has no matching items`() = runTest {
        val year2025 = movies(CATALOG_PAGE_SIZE, 1).map { it.copy(year = 2025) }
        val year2026Page1 = movies(CATALOG_PAGE_SIZE, 101).mapIndexed { index, movie ->
            if (index < 6) movie.copy(year = 2026) else movie.copy(year = 2025)
        }
        val year2026Page2 = movies(10, 201).map { it.copy(year = 2026) }

        repository.genresResult = Result.success(emptyList())
        repository.pageHandler = { query ->
            when {
                query.type == CatalogType.SERIES -> Result.success(CatalogPage(emptyList(), false))
                query.page == 0 -> Result.success(CatalogPage(year2025, false))
                query.page == 1 -> Result.success(CatalogPage(year2026Page1, false))
                else -> Result.success(CatalogPage(year2026Page2, false))
            }
        }

        val feed = useCase()

        val yearRow = feed.rows.first { it.kind == HomeRowKind.YEAR_2026 }
        assertEquals(HOME_ROW_LIMIT, yearRow.movies.size)
        assertTrue(yearRow.movies.all { it.year == 2026 })
        val scannedPages = repository.requestedQueries
            .filter { it.type == CatalogType.MOVIE && it.genreId == CatalogQuery.NO_GENRE }
            .map { it.page }
            .distinct()
        assertTrue(scannedPages.containsAll(listOf(0, 1, 2)))
    }

    @Test
    fun `year scan stops early when a page is not full`() = runTest {
        val shortPage = movies(5, 1).map { it.copy(year = 2025) }
        repository.genresResult = Result.success(emptyList())
        repository.pageHandler = { query ->
            if (query.type == CatalogType.SERIES) {
                Result.success(CatalogPage(emptyList(), false))
            } else {
                Result.success(CatalogPage(shortPage, false))
            }
        }

        useCase()

        val scannedPages = repository.requestedQueries
            .filter { it.type == CatalogType.MOVIE && it.genreId == CatalogQuery.NO_GENRE }
            .map { it.page }
            .distinct()
        assertEquals(listOf(0), scannedPages)
    }

    @Test
    fun `hero keeps the best rated items first`() = runTest {
        val rated = movies(14, 1).mapIndexed { index, movie ->
            movie.copy(imdb = if (index == 4) 9.5 else 4.0)
        }
        repository.genresResult = Result.success(emptyList())
        repository.pageHandler = { query ->
            if (query.type == CatalogType.MOVIE) {
                Result.success(CatalogPage(rated, false))
            } else {
                Result.success(CatalogPage(emptyList(), false))
            }
        }

        val feed = useCase()

        assertEquals(9.5, feed.hero.first().imdb!!, 0.0)
        assertEquals(HOME_HERO_LIMIT, feed.hero.size)
        assertEquals(12, feed.hero.size)
    }

    @Test
    fun `home feed never contains an anime row`() = runTest {
        repository.genresResult = Result.success(
            listOf(Genre(2, "انیمیشن"), Genre(5, "انیمه")),
        )
        repository.pageHandler = { query ->
            when {
                query.type == CatalogType.SERIES -> Result.success(CatalogPage(emptyList(), false))
                query.genreId == 2 -> Result.success(CatalogPage(movies(4, 300), false))
                query.genreId == 5 -> Result.success(CatalogPage(movies(10, 700), false))
                else -> Result.success(CatalogPage(movies(3, 100), false))
            }
        }

        val feed = useCase()

        val kinds = feed.rows.map { it.kind }
        assertEquals(
            listOf(HomeRowKind.LATEST_MOVIES, HomeRowKind.ANIMATION),
            kinds.filter { it != HomeRowKind.YEAR_2026 },
        )
        assertTrue(repository.requestedQueries.none { it.genreId == 5 })
    }

    @Test
    fun `rows and hero never repeat an item of the same page`() = runTest {
        repository.genresResult = Result.success(emptyList())
        repository.pageHandler = { query ->
            if (query.type == CatalogType.MOVIE) {
                Result.success(CatalogPage(movies(3, 1) + movies(3, 1), false))
            } else {
                Result.success(CatalogPage(emptyList(), false))
            }
        }

        val feed = useCase()

        val latest = feed.rows.first { it.kind == HomeRowKind.LATEST_MOVIES }
        assertEquals(listOf(1, 2, 3), latest.movies.map { it.id })
        val animation = feed.rows.first { it.kind == HomeRowKind.ANIMATION }
        assertEquals(listOf(1, 2, 3), animation.movies.map { it.id })
        assertEquals(listOf(1, 2, 3), feed.hero.map { it.id })
    }

    @Test
    fun `same id with another type is not a duplicate`() = runTest {
        repository.genresResult = Result.success(emptyList())
        repository.pageHandler = { query ->
            val items = if (query.type == CatalogType.SERIES) {
                listOf(movie(1).copy(type = CatalogType.SERIES))
            } else {
                listOf(movie(1))
            }
            Result.success(CatalogPage(items, false))
        }

        val feed = useCase()

        assertEquals(2, feed.hero.size)
    }
}
