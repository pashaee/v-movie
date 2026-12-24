package com.example.v_movie.domain.model

/**
 * Catalog list pages reachable from the home rows (more >) and from the bottom navigation.
 */
enum class CategoryKind(val routeValue: String) {
    YEAR_2026("year_2026"),
    MOVIES("movies"),
    SERIES("series"),
    ANIMATION("animation"),
    ANIME("anime");

    companion object {
        fun fromRoute(value: String?): CategoryKind =
            entries.firstOrNull { it.routeValue == value } ?: MOVIES
    }

    /** Genre dropdown is available on the free Movies / Series lists. */
    val supportsGenreMenu: Boolean
        get() = this == MOVIES || this == SERIES
}

/** User-selectable filters of a category page (dropdown menus). */
data class CategoryFilters(
    val sort: MovieSort = MovieSort.CREATED,
    val genreId: Int = CatalogQuery.NO_GENRE,
)

/** Resolved genre ids from `genre/all` (null when the API naming was not recognised). */
data class GenreIds(
    val animation: Int? = null,
    val anime: Int? = null,
)

/**
 * Maps a category page to the catalog query it paginates:
 * - MOVIES/SERIES: type + user genre + sort,
 * - YEAR_2026: newest movies (filtered client side by year) + sort,
 * - ANIMATION: detected animation genre (fallback: all genres) + sort,
 * - ANIME: dedicated anime genre, falling back to the animation genre, then all genres.
 */
fun CategoryKind.toCatalogQuery(
    page: Int = CatalogQuery.FIRST_PAGE,
    filters: CategoryFilters = CategoryFilters(),
    genreIds: GenreIds = GenreIds(),
): CatalogQuery {
    val sort = filters.sort
    return when (this) {
        CategoryKind.YEAR_2026 ->
            CatalogQuery(type = CatalogType.MOVIE, sort = sort, page = page)

        CategoryKind.MOVIES,
        CategoryKind.SERIES,
        -> CatalogQuery(
            type = if (this == CategoryKind.SERIES) CatalogType.SERIES else CatalogType.MOVIE,
            genreId = filters.genreId,
            sort = sort,
            page = page,
        )

        CategoryKind.ANIMATION -> CatalogQuery(
            type = CatalogType.MOVIE,
            genreId = genreIds.animation ?: CatalogQuery.NO_GENRE,
            sort = sort,
            page = page,
        )

        CategoryKind.ANIME -> CatalogQuery(
            type = CatalogType.MOVIE,
            genreId = genreIds.anime ?: genreIds.animation ?: CatalogQuery.NO_GENRE,
            sort = sort,
            page = page,
        )
    }
}

/**
 * Client-side filter applied to every fetched page (the API has no year parameter).
 */
fun CategoryKind.filterItems(items: List<Movie>, year: Int = HOME_YEAR_FOCUS): List<Movie> =
    if (this == CategoryKind.YEAR_2026) items.filter { it.year == year } else items
