package com.example.v_movie.ui.category

import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.MovieSort

data class CategoryUiState(
    val kind: CategoryKind = CategoryKind.MOVIES,
    val sort: MovieSort = MovieSort.CREATED,
    val genreId: Int = CatalogQuery.NO_GENRE,
    val genres: List<Genre> = emptyList(),
    val movies: List<Movie> = emptyList(),
    val page: Int = 0,
    val isLoading: Boolean = true,
    val isAppending: Boolean = false,
    val appendError: Boolean = false,
    val error: Boolean = false,
    val endReached: Boolean = false,
    val fromCache: Boolean = false,
)

