package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Season
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

class GetSeasonsUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(serieId: Int, forceRefresh: Boolean = false): Result<List<Season>> =
        repository.getSeasons(serieId, forceRefresh)
}
