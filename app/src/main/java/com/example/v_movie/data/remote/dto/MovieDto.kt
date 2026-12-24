package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class MovieDto(
    val id: Int,
    val type: String? = null,
    val title: String = "",
    val description: String? = null,
    val year: Int? = null,
    val imdb: Double? = null,
    val image: String? = null,
    val cover: String? = null,
    val genres: List<GenreDto> = emptyList(),
    val country: List<CountryDto> = emptyList(),
    val sources: List<SourceDto> = emptyList(),
)
