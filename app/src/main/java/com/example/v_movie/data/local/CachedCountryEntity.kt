package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_countries")
data class CachedCountryEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val imageUrl: String?,
    val position: Int,
)
