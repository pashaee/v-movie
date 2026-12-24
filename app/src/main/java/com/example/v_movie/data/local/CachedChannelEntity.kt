package com.example.v_movie.data.local

import androidx.room.Entity

@Entity(
    tableName = "cached_channels",
    primaryKeys = ["category", "id"],
)
data class CachedChannelEntity(
    /** Id of the TV category playlist this channel came from (partitions the cache). */
    val category: String,
    val id: String,
    val name: String,
    val streamUrl: String,
    val group: String?,
    val logoUrl: String?,
    val language: String?,
    val country: String?,
    val source: String,
    val position: Int,
)
