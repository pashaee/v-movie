package com.example.v_movie.data.repository

import com.example.v_movie.core.di.IoDispatcher
import com.example.v_movie.core.time.TimeSource
import com.example.v_movie.data.local.LibraryDao
import com.example.v_movie.data.mapper.mediaKey
import com.example.v_movie.data.mapper.toDomain
import com.example.v_movie.data.mapper.toEntity
import com.example.v_movie.data.mapper.toFavoriteEntity
import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.WatchProgress
import com.example.v_movie.domain.repository.LibraryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Favorites and watch progress backed by the local Room library tables.
 */
@Singleton
class LibraryRepositoryImpl @Inject constructor(
    private val libraryDao: LibraryDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
) : LibraryRepository {

    override fun observeFavorites(): Flow<List<FavoriteMedia>> =
        libraryDao.observeFavorites().map { entities -> entities.map { it.toDomain() } }

    override fun observeIsFavorite(mediaKey: String): Flow<Boolean> =
        libraryDao.observeIsFavorite(mediaKey)

    override suspend fun setFavorite(detail: MediaDetail, favorite: Boolean) =
        withContext(ioDispatcher) {
            if (favorite) {
                libraryDao.upsertFavorite(detail.toFavoriteEntity(timeSource.now()))
            } else {
                libraryDao.deleteFavorite(detail.mediaKey())
            }
        }

    override fun observeContinueWatching(limit: Int): Flow<List<WatchProgress>> =
        libraryDao.observeContinueWatching(limit)
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun getWatchProgress(contentKey: String): WatchProgress? =
        withContext(ioDispatcher) {
            runCatching { libraryDao.getProgress(contentKey)?.toDomain() }.getOrNull()
        }

    override suspend fun saveWatchProgress(progress: WatchProgress) =
        withContext(ioDispatcher) {
            libraryDao.upsertProgress(
                progress.copy(updatedAt = timeSource.now()).toEntity(),
            )
        }
}
