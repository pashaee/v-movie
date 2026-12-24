package com.example.v_movie.ui.search

import com.example.v_movie.domain.model.Movie

data class SearchUiState(
    val query: String = "",
    val results: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val error: Boolean = false,
    val hasSearched: Boolean = false,
) {
    val isIdle: Boolean get() = !hasSearched && !isLoading && !error
}
