package com.example.v_movie.domain.model

enum class HomeRowKind { YEAR_2026, LATEST_MOVIES, LATEST_SERIES, ANIMATION }

data class HomeRow(
    val kind: HomeRowKind,
    val movies: List<Movie>,
)

data class HomeFeed(
    val hero: List<Movie> = emptyList(),
    val rows: List<HomeRow> = emptyList(),
    val fromCache: Boolean = false,
)
