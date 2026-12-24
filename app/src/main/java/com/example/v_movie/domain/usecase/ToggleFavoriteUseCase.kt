package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: LibraryRepository,
) {

    fun observeIsFavorite(mediaKey: String): Flow<Boolean> = repository.observeIsFavorite(mediaKey)

    suspend operator fun invoke(detail: MediaDetail, favorite: Boolean) =
        repository.setFavorite(detail, favorite)
}
