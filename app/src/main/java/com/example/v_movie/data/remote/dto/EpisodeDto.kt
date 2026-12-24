package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class EpisodeDto(
    val id: Int,
    val title: String = "",
    val description: String? = null,
    val duration: String? = null,
    val sources: List<SourceDto> = emptyList(),
)
