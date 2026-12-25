package com.example.v_movie.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedMovieDao {

    @Query("SELECT * FROM cached_movies WHERE cacheKey = :cacheKey ORDER BY position ASC")
    fun observeByKey(cacheKey: String): Flow<List<CachedMovieEntity>>

    @Query("SELECT * FROM cached_movies WHERE cacheKey = :cacheKey ORDER BY position ASC")
    suspend fun getByKey(cacheKey: String): List<CachedMovieEntity>

    /**
     * First cached list row of a media id (from any page). Used to recover the title of an item
     * whose detail entry is missing from `cached_media` (pruned or never seen).
     */
    @Query("SELECT * FROM cached_movies WHERE id = :id AND type = :type LIMIT 1")
    suspend fun findFirstById(id: Int, type: String): CachedMovieEntity?

    @Query("DELETE FROM cached_movies WHERE cacheKey = :cacheKey")
    suspend fun deleteByKey(cacheKey: String)

    @Upsert
    suspend fun upsertAll(movies: List<CachedMovieEntity>)

    /** Swaps the cached page of one request key atomically: a failed insert keeps the old rows. */
    @Transaction
    suspend fun replaceKey(cacheKey: String, movies: List<CachedMovieEntity>) {
        deleteByKey(cacheKey)
        upsertAll(movies)
    }

    /**
     * Keeps only the [keepPages] most recently written request keys: the oldest pages (lowest
     * last row id) are dropped so the Room cache stays bounded on low-RAM devices.
     */
    @Query(
        "DELETE FROM cached_movies WHERE cacheKey NOT IN (" +
            "SELECT cacheKey FROM cached_movies GROUP BY cacheKey " +
            "ORDER BY MAX(rowid) DESC LIMIT :keepPages)",
    )
    suspend fun pruneToPageLimit(keepPages: Int)
}
