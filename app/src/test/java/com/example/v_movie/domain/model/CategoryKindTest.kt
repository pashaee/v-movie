package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryKindTest {

    private fun movie(id: Int, year: Int?) = Movie(
        id = id,
        title = "Movie $id",
        posterUrl = null,
        coverUrl = null,
        year = year,
        imdb = null,
        genres = emptyList(),
        streamUrl = null,
    )

    @Test
    fun `movies and series tabs map to their catalog types`() {
        assertEquals(CatalogType.MOVIE, CategoryKind.MOVIES.toCatalogQuery().type)
        assertEquals(CatalogType.SERIES, CategoryKind.SERIES.toCatalogQuery().type)
        assertEquals(CatalogType.MOVIE, CategoryKind.YEAR_2026.toCatalogQuery().type)
        assertEquals(CatalogQuery.NO_GENRE, CategoryKind.MOVIES.toCatalogQuery().genreId)
    }

    @Test
    fun `sort filter is applied to every category query`() {
        val filters = CategoryFilters(sort = MovieSort.IMDB)

        CategoryKind.entries.forEach { kind ->
            assertEquals(
                MovieSort.IMDB,
                kind.toCatalogQuery(page = 3, filters = filters).sort,
            )
            assertEquals(3, kind.toCatalogQuery(page = 3, filters = filters).page)
        }
    }

    @Test
    fun `genre filter applies to movies and series tabs`() {
        val filters = CategoryFilters(genreId = 14)

        assertEquals(14, CategoryKind.MOVIES.toCatalogQuery(filters = filters).genreId)
        assertEquals(14, CategoryKind.SERIES.toCatalogQuery(filters = filters).genreId)
        assertTrue(CategoryKind.MOVIES.supportsGenreMenu)
        assertTrue(CategoryKind.SERIES.supportsGenreMenu)
        assertFalse(CategoryKind.ANIMATION.supportsGenreMenu)
    }

    @Test
    fun `animation and anime pages use their detected genre ids`() {
        val ids = GenreIds(animation = 2, anime = 5)

        assertEquals(2, CategoryKind.ANIMATION.toCatalogQuery(genreIds = ids).genreId)
        assertEquals(5, CategoryKind.ANIME.toCatalogQuery(genreIds = ids).genreId)
    }

    @Test
    fun `anime page falls back to animation genre then to all genres`() {
        assertEquals(
            2,
            CategoryKind.ANIME.toCatalogQuery(genreIds = GenreIds(animation = 2, anime = null)).genreId,
        )
        assertEquals(
            CatalogQuery.NO_GENRE,
            CategoryKind.ANIME.toCatalogQuery(genreIds = GenreIds(animation = null, anime = null)).genreId,
        )
        assertEquals(
            CatalogQuery.NO_GENRE,
            CategoryKind.ANIMATION.toCatalogQuery(genreIds = GenreIds()).genreId,
        )
    }

    @Test
    fun `only the year page filters items locally`() {
        val items = listOf(movie(1, 2026), movie(2, 2025), movie(3, null))

        assertEquals(listOf(1), CategoryKind.YEAR_2026.filterItems(items).map { it.id })
        assertEquals(items, CategoryKind.MOVIES.filterItems(items))
        assertEquals(items, CategoryKind.ANIME.filterItems(items))
    }

    @Test
    fun `route values round trip and unknown values default to movies`() {
        CategoryKind.entries.forEach { kind ->
            assertEquals(kind, CategoryKind.fromRoute(kind.routeValue))
        }
        assertEquals(CategoryKind.MOVIES, CategoryKind.fromRoute("unknown"))
        assertEquals(CategoryKind.MOVIES, CategoryKind.fromRoute(null))
        assertEquals(CategoryKind.ANIME, CategoryKind.fromRoute("anime"))
    }
}
