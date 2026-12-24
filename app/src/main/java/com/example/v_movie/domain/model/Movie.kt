package com.example.v_movie.domain.model

data class Movie(
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val coverUrl: String?,
    val year: Int?,
    val imdb: Double?,
    val genres: List<String>,
    val streamUrl: String?,
    val type: CatalogType = CatalogType.MOVIE,
)
