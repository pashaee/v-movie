package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

/**
 * Cache-only read so the grid can be painted instantly on weak connections.
 */
class GetCachedCatalogPageUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(query: CatalogQuery): List<Movie> =
        repository.getCachedCatalogPage(query)
}
