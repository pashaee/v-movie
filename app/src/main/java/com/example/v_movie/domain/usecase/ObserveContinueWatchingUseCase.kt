package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.WatchProgress
import com.example.v_movie.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveContinueWatchingUseCase @Inject constructor(
    private val repository: LibraryRepository,
) {

    operator fun invoke(limit: Int): Flow<List<WatchProgress>> =
        repository.observeContinueWatching(limit)
}
