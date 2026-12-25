package com.example.v_movie.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface CachedChannelDao {

    @Query("SELECT * FROM cached_channels WHERE category = :category ORDER BY position ASC")
    suspend fun getByCategory(category: String): List<CachedChannelEntity>

    @Upsert
    suspend fun upsertAll(channels: List<CachedChannelEntity>)

    @Query("DELETE FROM cached_channels WHERE category = :category")
    suspend fun clearByCategory(category: String)

    /** Swaps the cached list of one category atomically: a failed insert keeps the old rows. */
    @Transaction
    suspend fun replaceCategory(category: String, channels: List<CachedChannelEntity>) {
        clearByCategory(category)
        upsertAll(channels)
    }
}
