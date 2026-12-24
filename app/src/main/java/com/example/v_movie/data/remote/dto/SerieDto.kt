package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SerieDto(
    val id: Int,
    val title: String = "",
    val description: String? = null,
    val year: Int? = null,
    val imdb: Double? = null,
    val duration: String? = null,
    val image: String? = null,
    val cover: String? = null,
    val genres: List<GenreDto> = emptyList(),
    val country: List<CountryDto> = emptyList(),
)
