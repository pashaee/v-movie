package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "cached_channels",
    primaryKeys = ["category", "id"],
    // Channel list of one category is always read ordered by position.
    indices = [Index(value = ["category", "position"])],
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
