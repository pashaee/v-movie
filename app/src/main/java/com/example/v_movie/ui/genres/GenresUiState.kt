package com.example.v_movie.ui.genres

import com.example.v_movie.domain.model.Genre

data class GenresUiState(
    val genres: List<Genre> = emptyList(),
    val isLoading: Boolean = true,
    val error: Boolean = false,
)
