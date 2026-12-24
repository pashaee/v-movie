package com.example.v_movie.domain.model

/** Sort choices of a genre category page: newest release first (default) or IMDb rating. */
enum class GenreSortOption(val sort: MovieSort) {
    NEWEST(MovieSort.YEAR),
    IMDB(MovieSort.IMDB),
}

/** Filters of the genre category page (content type + sort dropdowns). */
data class GenrePageFilters(
    val type: CatalogType = CatalogType.MOVIE,
    val sort: GenreSortOption = GenreSortOption.NEWEST,
)

/**
 * Pure rules of the "categories" page: the two dropdowns (content type and sort), the catalog
 * query built from them and the client-side ordering applied on top of the API order, so the
 * default landing state of a genre is always "newest release year first".
 */
object GenrePageRules {

    val TYPE_OPTIONS: List<CatalogType> = listOf(CatalogType.MOVIE, CatalogType.SERIES)
    val SORT_OPTIONS: List<GenreSortOption> = GenreSortOption.entries
    val DEFAULT_FILTERS: GenrePageFilters = GenrePageFilters()

    fun query(
        genreId: Int,
        page: Int = CatalogQuery.FIRST_PAGE,
        filters: GenrePageFilters = DEFAULT_FILTERS,
    ): CatalogQuery = CatalogQuery(
        type = filters.type,
        genreId = genreId,
        sort = filters.sort.sort,
        page = page,
    )

    /**
     * Orders a page of a genre: newest release year first (then best IMDb, then id) for
     * [GenreSortOption.NEWEST], best IMDb first (then newest, then id) for
     * [GenreSortOption.IMDB]. Items without year/rating go last.
     */
    fun order(items: List<Movie>, sort: GenreSortOption): List<Movie> = when (sort) {
        GenreSortOption.NEWEST -> items.sortedWith(
            compareByDescending<Movie> { movie -> movie.year ?: Int.MIN_VALUE }
                .thenByDescending { movie -> movie.imdb ?: NO_RATING }
                .thenBy { movie -> movie.id },
        )

        GenreSortOption.IMDB -> items.sortedWith(
            compareByDescending<Movie> { movie -> movie.imdb ?: NO_RATING }
                .thenByDescending { movie -> movie.year ?: Int.MIN_VALUE }
                .thenBy { movie -> movie.id },
        )
    }

    private const val NO_RATING = -1.0
}
