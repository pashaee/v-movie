package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_genres")
data class CachedGenreEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val position: Int,
)
