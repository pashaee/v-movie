package com.example.v_movie.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Cached copy of a movie list entry. [cacheKey] identifies the request
 * (sort + genre + page) so different pages never overwrite each other.
 */
@Entity(tableName = "cached_movies")
data class CachedMovieEntity(
    @PrimaryKey val cacheId: String,
    val cacheKey: String,
    val position: Int,
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val coverUrl: String?,
    val year: Int?,
    val imdb: Double?,
    val genres: String,
    val streamUrl: String?,
    @ColumnInfo(defaultValue = "movie") val type: String = "movie",
)
