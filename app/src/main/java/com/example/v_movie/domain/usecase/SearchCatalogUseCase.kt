package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

/**
 * Searches the catalog. Retrofit encodes the path segment, so Persian text and
 * spaces reach the API as proper URL-encoded values.
 */
class SearchCatalogUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(query: String): Result<List<Movie>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return repository.search(trimmed)
    }
}
