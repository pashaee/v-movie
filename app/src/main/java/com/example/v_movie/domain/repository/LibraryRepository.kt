package com.example.v_movie.domain.repository

import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.WatchProgress
import kotlinx.coroutines.flow.Flow

/**
 * User library: favorites and watch progress (room v3 tables).
 */
interface LibraryRepository {

    fun observeFavorites(): Flow<List<FavoriteMedia>>

    fun observeIsFavorite(mediaKey: String): Flow<Boolean>

    suspend fun setFavorite(detail: MediaDetail, favorite: Boolean)

    fun observeContinueWatching(limit: Int): Flow<List<WatchProgress>>

    suspend fun getWatchProgress(contentKey: String): WatchProgress?

    suspend fun saveWatchProgress(progress: WatchProgress)
}
