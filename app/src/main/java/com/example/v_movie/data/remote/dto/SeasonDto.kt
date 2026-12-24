package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SeasonDto(
    val id: Int,
    val title: String = "",
    val episodes: List<EpisodeDto> = emptyList(),
)
