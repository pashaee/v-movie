package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveFavoritesUseCase @Inject constructor(
    private val repository: LibraryRepository,
) {

    operator fun invoke(): Flow<List<FavoriteMedia>> = repository.observeFavorites()
}
