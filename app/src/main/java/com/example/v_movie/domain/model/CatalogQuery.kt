package com.example.v_movie.domain.model

/**
 * One page request of the catalog.
 * [countryId] only affects movies — the API has no series-by-country endpoint,
 * so the repository ignores it for [CatalogType.SERIES].
 */
data class CatalogQuery(
    val type: CatalogType = CatalogType.MOVIE,
    val genreId: Int = NO_GENRE,
    val countryId: Int = NO_COUNTRY,
    val sort: MovieSort = MovieSort.CREATED,
    val page: Int = FIRST_PAGE,
) {
    companion object {
        const val NO_GENRE = 0
        const val NO_COUNTRY = 0
        const val FIRST_PAGE = 0
    }
}
