package com.example.v_movie.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Episode(
    val id: Int,
    val title: String,
    val streamUrl: String?,
)
