package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CountryDto(
    val id: Int,
    val title: String = "",
    val image: String? = null,
)
