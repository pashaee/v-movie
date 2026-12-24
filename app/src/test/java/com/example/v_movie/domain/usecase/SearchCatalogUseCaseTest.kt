package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Movie
import com.example.v_movie.ui.home.FakeMovieRepository
import com.example.v_movie.ui.home.movies
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SearchCatalogUseCaseTest {

    private val repository = FakeMovieRepository()
    private val useCase = SearchCatalogUseCase(repository)

    @Test
    fun `blank query returns empty list without calling the repository`() = runTest {
        val result = useCase("   ")

        assertEquals(emptyList<Movie>(), result.getOrThrow())
        assertTrue(repository.searchQueries.isEmpty())
    }

    @Test
    fun `query is trimmed before reaching the repository`() = runTest {
        repository.searchResult = Result.success(movies(2))

        val result = useCase("  the matrix  ")

        assertEquals(2, result.getOrThrow().size)
        assertEquals(listOf("the matrix"), repository.searchQueries)
    }

    @Test
    fun `repository failure is propagated`() = runTest {
        repository.searchResult = Result.failure(IOException("offline"))

        assertTrue(useCase("dune").isFailure)
    }

    @Test
    fun `persian query is passed through unchanged`() = runTest {
        repository.searchResult = Result.success(movies(1))

        useCase("فیلم تست")

        assertEquals(listOf("فیلم تست"), repository.searchQueries)
    }
}
