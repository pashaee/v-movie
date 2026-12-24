package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores the last successful refresh time of cached filter lists (genres, countries)
 * so they can be served with a TTL instead of hitting the API on every app start.
 */
@Entity(tableName = "cache_metadata")
data class CacheMetadataEntity(
    @PrimaryKey val key: String,
    val updatedAt: Long,
)
