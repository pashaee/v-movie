package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

class GetCatalogPageUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(query: CatalogQuery): Result<CatalogPage> =
        repository.getCatalogPage(query)
}
