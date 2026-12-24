package com.example.v_movie.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface CachedMediaDao {

    @Query("SELECT * FROM cached_media WHERE mediaKey = :mediaKey")
    suspend fun getByKey(mediaKey: String): CachedMediaEntity?

    @Upsert
    suspend fun upsertAll(media: List<CachedMediaEntity>)

    /**
     * LRU pruning of the detail cache: keeps the [keepEntries] most recently refreshed items
     * and drops the oldest ones so the cache cannot grow without bound.
     */
    @Query(
        "DELETE FROM cached_media WHERE mediaKey IN (" +
            "SELECT mediaKey FROM cached_media ORDER BY updatedAt DESC LIMIT -1 OFFSET :keepEntries)",
    )
    suspend fun pruneToEntryLimit(keepEntries: Int)

    @Query("SELECT * FROM cached_seasons WHERE serieId = :serieId")
    suspend fun getSeasons(serieId: Int): CachedSeasonsEntity?

    @Upsert
    suspend fun upsertSeasons(seasons: CachedSeasonsEntity)
}
