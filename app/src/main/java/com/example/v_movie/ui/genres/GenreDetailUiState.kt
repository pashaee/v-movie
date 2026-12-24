package com.example.v_movie.ui.genres

import com.example.v_movie.domain.model.GenrePageFilters
import com.example.v_movie.domain.model.Movie

data class GenreDetailUiState(
    val filters: GenrePageFilters = GenrePageFilters(),
    val movies: List<Movie> = emptyList(),
    val page: Int = 0,
    val isLoading: Boolean = true,
    val isAppending: Boolean = false,
    val appendError: Boolean = false,
    val error: Boolean = false,
    val endReached: Boolean = false,
    val fromCache: Boolean = false,
)
