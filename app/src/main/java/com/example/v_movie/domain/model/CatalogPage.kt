package com.example.v_movie.domain.model

/** The catalog API returns 30 items per page. */
const val CATALOG_PAGE_SIZE = 30

data class CatalogPage(
    val movies: List<Movie>,
    val fromCache: Boolean,
)
