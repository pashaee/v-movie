package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val contentKey: String,
    val mediaId: Int,
    val type: String,
    val title: String,
    val streamUrl: String,
    val episodeId: Int?,
    val episodeTitle: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)
