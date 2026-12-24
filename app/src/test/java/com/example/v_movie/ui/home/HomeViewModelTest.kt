package com.example.v_movie.ui.home

import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.HOME_HERO_LIMIT
import com.example.v_movie.domain.usecase.GetHomeFeedUseCase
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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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

    private fun TestScope.createViewModel(): HomeViewModel {
        val viewModel = HomeViewModel(getHomeFeed = GetHomeFeedUseCase(repository))
        advanceUntilIdle()
        return viewModel
    }

    private fun successRepository() {
        repository.genresResult = Result.success(
            listOf(Genre(2, "انیمیشن"), Genre(5, "انیمه")),
        )
        repository.pageHandler = { query ->
            when {
                query.type == CatalogType.SERIES ->
                    Result.success(CatalogPage(movies(3, 500), false))

                query.genreId == 2 -> Result.success(CatalogPage(movies(4, 300), false))

                query.genreId == 5 -> Result.success(CatalogPage(movies(4, 700), false))

                else -> Result.success(CatalogPage(movies(15, 100), false))
            }
        }
    }

    @Test
    fun `initial load builds hero of twelve slides and rows`() = runTest(dispatcher) {
        successRepository()

        val state = createViewModel().uiState.value

        assertFalse(state.isLoading)
        assertFalse(state.error)
        assertEquals(HOME_HERO_LIMIT, state.hero.size)
        assertEquals(12, state.hero.size)
        assertTrue(state.rows.isNotEmpty())
        assertTrue(state.rows.all { it.movies.size <= 10 })
    }

    @Test
    fun `refresh sets refreshing flag and force refreshes genres`() = runTest(dispatcher) {
        successRepository()
        val viewModel = createViewModel()

        viewModel.refresh()
        assertTrue(viewModel.uiState.value.isRefreshing)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertTrue(repository.forceRefreshCalls.contains(true))
    }

    @Test
    fun `empty feed exposes the error state and retry recovers`() = runTest(dispatcher) {
        repository.genresResult = Result.failure(IOException("offline"))
        repository.pageHandler = { Result.failure(IOException("offline")) }
        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)

        successRepository()
        viewModel.onRetry()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.error)
        assertTrue(state.rows.isNotEmpty())
    }
}
