package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.repository.MovieRepository
import javax.inject.Inject

class GetMediaDetailUseCase @Inject constructor(
    private val repository: MovieRepository,
) {

    suspend operator fun invoke(id: Int, type: CatalogType): MediaDetail? =
        repository.getMediaDetail(id, type)
}
