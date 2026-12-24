package com.example.v_movie.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Season(
    val id: Int,
    val title: String,
    val episodes: List<Episode>,
)
