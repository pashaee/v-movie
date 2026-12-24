package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Country
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

class GetCountriesUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(forceRefresh: Boolean = false): Result<List<Country>> =
        repository.getCountries(forceRefresh)
}
