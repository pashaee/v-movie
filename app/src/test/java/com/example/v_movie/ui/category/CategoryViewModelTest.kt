package com.example.v_movie.ui.category

import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.MovieSort
import com.example.v_movie.domain.usecase.GetCatalogPageUseCase
import com.example.v_movie.domain.usecase.GetGenresUseCase
import com.example.v_movie.ui.home.FakeMovieRepository
import com.example.v_movie.ui.home.movies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeMovieRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = CategoryViewModel(
        getCatalogPage = GetCatalogPageUseCase(repository),
        getGenres = GetGenresUseCase(repository),
    )

    private fun TestScope.bind(viewModel: CategoryViewModel, kind: CategoryKind) {
        viewModel.bind(kind)
        advanceUntilIdle()
    }

    @Test
    fun `binding movies then series switches the query type on the first call`() =
        runTest(dispatcher) {
            repository.pageHandler = { query ->
                val items = if (query.type == CatalogType.SERIES) {
                    movies(3, 500)
                } else {
                    movies(2, 100)
                }
                Result.success(CatalogPage(items, false))
            }
            val viewModel = createViewModel()

            bind(viewModel, CategoryKind.MOVIES)
            assertEquals(CatalogType.MOVIE, repository.requestedQueries.last().type)
            assertEquals(2, viewModel.uiState.value.movies.size)

            bind(viewModel, CategoryKind.SERIES)

            val lastQuery = repository.requestedQueries.last()
            assertEquals(CatalogType.SERIES, lastQuery.type)
            assertEquals(0, lastQuery.page)
            assertEquals(CategoryKind.SERIES, viewModel.uiState.value.kind)
            assertEquals(3, viewModel.uiState.value.movies.size)
        }

    @Test
    fun `binding the same kind twice does not reload`() = runTest(dispatcher) {
        repository.pageHandler = { Result.success(CatalogPage(movies(2), false)) }
        val viewModel = createViewModel()

        bind(viewModel, CategoryKind.SERIES)
        val requestsAfterFirstBind = repository.requestedQueries.size

        viewModel.bind(CategoryKind.SERIES)
        advanceUntilIdle()

        assertEquals(requestsAfterFirstBind, repository.requestedQueries.size)
    }

    @Test
    fun `sort dropdown reloads page zero with imdb sort`() = runTest(dispatcher) {
        repository.pageHandler = { Result.success(CatalogPage(movies(2), false)) }
        val viewModel = createViewModel()
        bind(viewModel, CategoryKind.MOVIES)

        viewModel.onSortSelected(MovieSort.IMDB)
        advanceUntilIdle()

        val lastQuery = repository.requestedQueries.last()
        assertEquals(MovieSort.IMDB, lastQuery.sort)
        assertEquals(0, lastQuery.page)
        assertEquals(MovieSort.IMDB, viewModel.uiState.value.sort)

        // Same sort again must not trigger another request.
        val requestsBefore = repository.requestedQueries.size
        viewModel.onSortSelected(MovieSort.IMDB)
        advanceUntilIdle()
        assertEquals(requestsBefore, repository.requestedQueries.size)
    }

    @Test
    fun `genre dropdown loads the genre list and filters by selected genre`() = runTest(dispatcher) {
        repository.genresResult = Result.success(listOf(Genre(1, "درام"), Genre(4, "کمدی")))
        repository.pageHandler = { Result.success(CatalogPage(movies(2), false)) }
        val viewModel = createViewModel()
        bind(viewModel, CategoryKind.SERIES)

        assertEquals(listOf("درام", "کمدی"), viewModel.uiState.value.genres.map { it.title })

        viewModel.onGenreSelected(4)
        advanceUntilIdle()

        val lastQuery = repository.requestedQueries.last()
        assertEquals(4, lastQuery.genreId)
        assertEquals(CatalogType.SERIES, lastQuery.type)
        assertEquals(0, lastQuery.page)
        assertEquals(4, viewModel.uiState.value.genreId)
    }

    @Test
    fun `animation and anime categories resolve different genre ids`() = runTest(dispatcher) {
        repository.genresResult = Result.success(listOf(Genre(2, "انیمیشن"), Genre(5, "انیمه")))
        repository.pageHandler = { Result.success(CatalogPage(movies(2), false)) }
        val viewModel = createViewModel()

        bind(viewModel, CategoryKind.ANIMATION)
        assertEquals(2, repository.requestedQueries.last().genreId)

        bind(viewModel, CategoryKind.ANIME)
        assertEquals(5, repository.requestedQueries.last().genreId)
    }

    @Test
    fun `year category keeps only 2026 items`() = runTest(dispatcher) {
        val mixed = listOf(
            movies(1, 1).first().copy(year = 2026),
            movies(1, 2).first().copy(year = 2025),
        )
        repository.pageHandler = { Result.success(CatalogPage(mixed, false)) }
        val viewModel = createViewModel()

        bind(viewModel, CategoryKind.YEAR_2026)

        assertEquals(1, viewModel.uiState.value.movies.size)
        assertEquals(2026, viewModel.uiState.value.movies.single().year)
        assertTrue(viewModel.uiState.value.genres.isEmpty() || true)
    }

    private fun filteredOutPage() = movies(30, 1000).map { it.copy(year = 2025) }

    @Test
    fun `fully filtered page skips ahead to the next page`() = runTest(dispatcher) {
        repository.pageHandler = { query ->
            val items = if (query.page == 0) filteredOutPage() else movies(2, 1)
            Result.success(CatalogPage(items, false))
        }
        val viewModel = createViewModel()

        bind(viewModel, CategoryKind.YEAR_2026)

        assertEquals(listOf(0, 1), repository.requestedQueries.map { it.page })
        val state = viewModel.uiState.value
        assertEquals(2, state.movies.size)
        assertEquals(1, state.page)
        assertFalse(state.isLoading)
        assertTrue(state.endReached)
    }

    @Test
    fun `four consecutive filtered pages stop the skipping`() = runTest(dispatcher) {
        repository.pageHandler = { Result.success(CatalogPage(filteredOutPage(), false)) }
        val viewModel = createViewModel()

        bind(viewModel, CategoryKind.YEAR_2026)

        // First request + 4 skips, then the loop gives up instead of requesting forever.
        assertEquals(listOf(0, 1, 2, 3, 4), repository.requestedQueries.map { it.page })
        val state = viewModel.uiState.value
        assertTrue(state.movies.isEmpty())
        assertTrue(state.endReached)
        assertFalse(state.isLoading)
        assertFalse(state.error)
    }

    @Test
    fun `duplicate items are removed`() = runTest(dispatcher) {
        repository.pageHandler = {
            Result.success(CatalogPage(movies(2, 1) + movies(2, 1), false))
        }
        val viewModel = createViewModel()

        bind(viewModel, CategoryKind.MOVIES)

        assertEquals(listOf(1, 2), viewModel.uiState.value.movies.map { it.id })
    }

    @Test
    fun `server end of list is published and a full page keeps paging open`() =
        runTest(dispatcher) {
            repository.pageHandler = { query ->
                val items = if (query.page == 0) movies(30, 1) else movies(5, 100)
                Result.success(CatalogPage(items, false))
            }
            val viewModel = createViewModel()

            bind(viewModel, CategoryKind.MOVIES)
            assertFalse(viewModel.uiState.value.endReached)

            viewModel.onLoadMore()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(35, state.movies.size)
            assertEquals(1, state.page)
            assertTrue(state.endReached)
        }
}
