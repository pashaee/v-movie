package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val mediaKey: String,
    val mediaId: Int,
    val type: String,
    val title: String,
    val posterUrl: String?,
    val year: Int?,
    val imdb: Double?,
    val addedAt: Long,
)
