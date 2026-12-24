package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

class GetGenresUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(forceRefresh: Boolean = false): Result<List<Genre>> =
        repository.getGenres(forceRefresh)
}
