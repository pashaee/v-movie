package com.example.v_movie.domain.model

enum class CatalogType(val apiValue: String) {
    MOVIE("movie"),
    SERIES("serie");

    companion object {
        fun fromApi(value: String?): CatalogType =
            entries.firstOrNull { it.apiValue == value } ?: MOVIE
    }
}
