package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.WatchProgress
import com.example.v_movie.domain.repository.LibraryRepository
import javax.inject.Inject

class WatchProgressUseCases @Inject constructor(
    private val repository: LibraryRepository,
) {

    suspend fun load(contentKey: String): WatchProgress? =
        repository.getWatchProgress(contentKey)

    suspend fun save(progress: WatchProgress) =
        repository.saveWatchProgress(progress)
}
