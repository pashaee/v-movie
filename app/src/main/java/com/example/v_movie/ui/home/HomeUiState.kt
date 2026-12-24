package com.example.v_movie.ui.home

import com.example.v_movie.domain.model.HomeRow
import com.example.v_movie.domain.model.Movie

/**
 * State of the home screen: hero carousel (12 slides) + horizontal rows.
 * Favorites live in the side drawer / favorites page and "Continue watching" is only used
 * inside the player for resume, so neither appears on the home screen.
 */
data class HomeUiState(
    val hero: List<Movie> = emptyList(),
    val rows: List<HomeRow> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: Boolean = false,
)
