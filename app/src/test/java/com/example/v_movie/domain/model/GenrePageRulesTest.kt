package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenrePageRulesTest {

    private fun movie(
        id: Int,
        year: Int? = null,
        imdb: Double? = null,
        type: CatalogType = CatalogType.MOVIE,
    ) = Movie(
        id = id,
        title = "Movie $id",
        posterUrl = null,
        coverUrl = null,
        year = year,
        imdb = imdb,
        genres = emptyList(),
        streamUrl = null,
        type = type,
    )

    @Test
    fun `default filters sort by newest release year for movies`() {
        assertEquals(GenreSortOption.NEWEST, GenrePageRules.DEFAULT_FILTERS.sort)
        assertEquals(MovieSort.YEAR, GenrePageRules.DEFAULT_FILTERS.sort.sort)
        assertEquals(CatalogType.MOVIE, GenrePageRules.DEFAULT_FILTERS.type)
    }

    @Test
    fun `query carries genre, content type, sort and page`() {
        val filters = GenrePageFilters(type = CatalogType.SERIES, sort = GenreSortOption.IMDB)

        val query = GenrePageRules.query(genreId = 14, page = 3, filters = filters)

        assertEquals(14, query.genreId)
        assertEquals(CatalogType.SERIES, query.type)
        assertEquals(MovieSort.IMDB, query.sort)
        assertEquals(3, query.page)
        assertEquals(CatalogQuery.NO_COUNTRY, query.countryId)
    }

    @Test
    fun `newest ordering puts the latest release year first and unknown years last`() {
        val items = listOf(
            movie(1, year = 2020),
            movie(2, year = null),
            movie(3, year = 2026),
            movie(4, year = 2024),
        )

        val ordered = GenrePageRules.order(items, GenreSortOption.NEWEST)

        assertEquals(listOf(3, 4, 1, 2), ordered.map { it.id })
    }

    @Test
    fun `newest ordering breaks ties with the imdb rating`() {
        val items = listOf(
            movie(1, year = 2026, imdb = 6.0),
            movie(2, year = 2026, imdb = 8.2),
            movie(3, year = 2025, imdb = 9.0),
        )

        val ordered = GenrePageRules.order(items, GenreSortOption.NEWEST)

        assertEquals(listOf(2, 1, 3), ordered.map { it.id })
    }

    @Test
    fun `imdb ordering puts the best rating first and unrated items last`() {
        val items = listOf(
            movie(1, year = 2026, imdb = null),
            movie(2, year = 2025, imdb = 7.4),
            movie(3, year = 2020, imdb = 8.9),
        )

        val ordered = GenrePageRules.order(items, GenreSortOption.IMDB)

        assertEquals(listOf(3, 2, 1), ordered.map { it.id })
    }

    @Test
    fun `dropdown options are the movies and series types`() {
        assertEquals(listOf(CatalogType.MOVIE, CatalogType.SERIES), GenrePageRules.TYPE_OPTIONS)
        assertEquals(listOf(GenreSortOption.NEWEST, GenreSortOption.IMDB), GenrePageRules.SORT_OPTIONS)
        assertTrue(GenrePageRules.SORT_OPTIONS.first().sort == MovieSort.YEAR)
    }
}

class GenreIconRulesTest {

    @Test
    fun `persian genre titles map to their icon family`() {
        assertEquals(GenreIcon.DOCUMENTARY, GenreIconRules.iconFor("مستند"))
        assertEquals(GenreIcon.CRIME, GenreIconRules.iconFor("جنایی"))
        assertEquals(GenreIcon.SPORTS, GenreIconRules.iconFor("ورزشی"))
        assertEquals(GenreIcon.ACTION, GenreIconRules.iconFor("اکشن"))
        assertEquals(GenreIcon.COMEDY, GenreIconRules.iconFor("کمدی"))
        assertEquals(GenreIcon.DRAMA, GenreIconRules.iconFor("درام"))
        assertEquals(GenreIcon.SCI_FI, GenreIconRules.iconFor("علمی تخیلی"))
        assertEquals(GenreIcon.HORROR, GenreIconRules.iconFor("ترسناک"))
    }

    @Test
    fun `english genre titles map to their icon family`() {
        assertEquals(GenreIcon.DOCUMENTARY, GenreIconRules.iconFor("Documentary"))
        assertEquals(GenreIcon.CRIME, GenreIconRules.iconFor("Crime"))
        assertEquals(GenreIcon.SPORTS, GenreIconRules.iconFor("Sports"))
        assertEquals(GenreIcon.SCI_FI, GenreIconRules.iconFor("Sci-Fi"))
        assertEquals(GenreIcon.HORROR, GenreIconRules.iconFor("Horror"))
    }

    @Test
    fun `animation and family are detected`() {
        assertEquals(GenreIcon.ANIMATION, GenreIconRules.iconFor("انیمیشن"))
        assertEquals(GenreIcon.ANIMATION, GenreIconRules.iconFor("Anime"))
        assertEquals(GenreIcon.FAMILY, GenreIconRules.iconFor("خانواده"))
        assertEquals(GenreIcon.MUSIC, GenreIconRules.iconFor("موسیقی"))
        assertEquals(GenreIcon.NEWS, GenreIconRules.iconFor("خبری"))
    }

    @Test
    fun `unknown or empty genres fall back to the generic icon`() {
        assertEquals(GenreIcon.GENERIC, GenreIconRules.iconFor("نامشخص"))
        assertEquals(GenreIcon.GENERIC, GenreIconRules.iconFor(""))
        assertEquals(GenreIcon.GENERIC, GenreIconRules.iconFor("   "))
    }
}
