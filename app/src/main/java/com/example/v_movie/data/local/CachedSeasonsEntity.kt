package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Seasons/episodes of a series cached as JSON with a refresh timestamp (TTL).
 */
@Entity(tableName = "cached_seasons")
data class CachedSeasonsEntity(
    @PrimaryKey val serieId: Int,
    val payloadJson: String,
    val updatedAt: Long,
)
