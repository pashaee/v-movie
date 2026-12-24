package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeFeedSelectorsTest {

    private fun movie(
        id: Int,
        year: Int? = 2026,
        imdb: Double? = 7.5,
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
    fun `finds persian animation genre`() {
        val genres = listOf(Genre(1, "درام"), Genre(3, "انیمیشن + انیمه"), Genre(4, "کمدی"))

        assertEquals(3, findAnimationGenreId(genres))
    }

    @Test
    fun `animation and anime are distinct when both genres exist`() {
        val genres = listOf(Genre(2, "انیمیشن"), Genre(5, "انیمه"), Genre(7, "درام"))

        assertEquals(2, findAnimationGenreId(genres))
        assertEquals(5, findAnimeGenreId(genres))
    }

    @Test
    fun `combined animation and anime genre is used as fallback for both`() {
        val genres = listOf(Genre(3, "انیمیشن + انیمه"))

        assertEquals(3, findAnimationGenreId(genres))
        assertEquals(3, findAnimeGenreId(genres))
    }

    @Test
    fun `english anime genre is detected separately from animation`() {
        val genres = listOf(Genre(8, "Animation"), Genre(9, "Anime"))

        assertEquals(8, findAnimationGenreId(genres))
        assertEquals(9, findAnimeGenreId(genres))
    }

    @Test
    fun `anime detection returns null when only animation exists`() {
        val genres = listOf(Genre(2, "انیمیشن"), Genre(1, "درام"))

        assertNull(findAnimeGenreId(genres))
        assertEquals(2, findAnimationGenreId(genres))
    }

    @Test
    fun `finds english animation genre case insensitively`() {
        val genres = listOf(Genre(9, "Drama"), Genre(12, "ANIMATION"))

        assertEquals(12, findAnimationGenreId(genres))
    }

    @Test
    fun `returns null when no animation genre exists`() {
        assertNull(findAnimationGenreId(listOf(Genre(1, "درام"), Genre(2, "خانوادگی"))))
        assertNull(findAnimationGenreId(emptyList()))
    }

    @Test
    fun `hero prefers high rated items then fills with newest`() {
        val movies = listOf(movie(1, imdb = 6.1), movie(2, imdb = 8.8), movie(3, imdb = 7.2))
        val series = listOf(movie(4, imdb = 9.1, type = CatalogType.SERIES))

        val hero = selectHero(movies, series, limit = 5)

        assertEquals(listOf(4, 2, 3, 1), hero.map { it.id })
        assertEquals(5, selectHero(movies + movie(5, imdb = 6.0), series, limit = 5).size)
    }

    @Test
    fun `hero uses twelve slides by default`() {
        val movies = (1..20).map { movie(it, imdb = 8.0) }

        assertEquals(12, HOME_HERO_LIMIT)
        assertEquals(12, selectHero(movies, emptyList()).size)
    }

    @Test
    fun `hero returns every item when fewer than the limit exist`() {
        val movies = (1..6).map { movie(it, imdb = 6.0) }

        assertEquals(6, selectHero(movies, emptyList()).size)
    }

    @Test
    fun `hero skips items without imdb until fill-up and never exceeds limit`() {
        val movies = (1..8).map { movie(it, imdb = 5.0) }

        val hero = selectHero(movies, emptyList(), limit = 5)

        assertEquals(5, hero.size)
    }

    @Test
    fun `hero keeps a single entry for duplicated ids`() {
        val movies = listOf(movie(1, imdb = 8.0), movie(1, imdb = 8.0))

        assertEquals(1, selectHero(movies, emptyList()).size)
    }

    @Test
    fun `year selection keeps only the target year and caps at ten`() {
        val movies = (1..12).map { movie(it, year = 2026, imdb = 8.0) } + movie(99, year = 2025)
        val series = listOf(movie(200, year = 2026, imdb = 6.0, type = CatalogType.SERIES))

        val result = selectYearItems(movies, series)

        assertEquals(HOME_ROW_LIMIT, result.size)
        assertEquals(10, result.size)
        assertEquals(true, result.all { it.year == 2026 })
        assertEquals(8.0, result.first().imdb!!, 0.0)
        assertEquals(false, result.any { it.id == 99 })
    }

    @Test
    fun `year selection is empty when nothing matches`() {
        assertEquals(emptyList<Movie>(), selectYearItems(listOf(movie(1, year = 2024)), emptyList()))
    }
}
