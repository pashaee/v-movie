package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SourceDto(
    val id: Int? = null,
    val quality: String? = null,
    val type: String? = null,
    val url: String = "",
)
