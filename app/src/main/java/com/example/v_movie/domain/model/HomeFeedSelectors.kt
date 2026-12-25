package com.example.v_movie.domain.model

/** Maximum number of posters shown in a single horizontal home row (the "More >" page shows all). */
const val HOME_ROW_LIMIT = 10

/** Number of items in the hero carousel. */
const val HOME_HERO_LIMIT = 12

/** Minimum IMDb score preferred for hero slides ("high rated"); lower rated items are only used as fill-up. */
const val HOME_HERO_MIN_IMDB = 7.0

/** Year highlighted by the "New in 2026" row. */
const val HOME_YEAR_FOCUS = 2026

/** Safety cap: how many API pages are scanned to fill the year row so it never ends up empty. */
const val HOME_YEAR_MAX_PAGES = 3

private val ANIMATION_KEYWORDS = listOf("انیمیشن", "animation")
private val ANIME_KEYWORDS = listOf("انیمه", "anime")

/**
 * Finds the animation genre id dynamically from `genre/all`.
 * Prefers a dedicated animation genre; if the API only exposes a combined
 * "انیمیشن + انیمه" entry it falls back to any genre containing an anime keyword.
 */
fun findAnimationGenreId(genres: List<Genre>): Int? {
    val dedicated = genres.firstOrNull { genre ->
        ANIMATION_KEYWORDS.any { keyword -> genre.title.contains(keyword, ignoreCase = true) }
    }
    if (dedicated != null) return dedicated.id
    return genres.firstOrNull { genre ->
        ANIME_KEYWORDS.any { keyword -> genre.title.contains(keyword, ignoreCase = true) }
    }?.id
}

/**
 * Finds the anime genre id dynamically from `genre/all`, distinct from the animation genre
 * when the API provides both. Fallback order:
 * 1) dedicated anime genre (anime keyword without the animation keyword),
 * 2) combined genre ("انیمیشن + انیمه") that also contains an anime keyword,
 * 3) null (callers fall back to the animation genre or the unfiltered newest list).
 */
fun findAnimeGenreId(genres: List<Genre>): Int? {
    fun hasAnimeKeyword(genre: Genre): Boolean = ANIME_KEYWORDS.any { keyword ->
        genre.title.contains(keyword, ignoreCase = true)
    }

    fun hasAnimationKeyword(genre: Genre): Boolean = ANIMATION_KEYWORDS.any { keyword ->
        genre.title.contains(keyword, ignoreCase = true)
    }

    val dedicated = genres.firstOrNull { genre -> hasAnimeKeyword(genre) && !hasAnimationKeyword(genre) }
    if (dedicated != null) return dedicated.id
    return genres.firstOrNull { genre -> hasAnimeKeyword(genre) }?.id
}

/** Stable identity of a catalog item: the API ids are only unique per type (`movie_1` vs `serie_1`). */
fun Movie.uniqueKey(): String = "${type.apiValue}_$id"

/**
 * Picks hero slides: high-rated (IMDb >= [HOME_HERO_MIN_IMDB]) items first, highest rated first,
 * then fills the remaining slots with the newest items so the carousel is never empty.
 */
fun selectHero(
    movies: List<Movie>,
    series: List<Movie>,
    limit: Int = HOME_HERO_LIMIT,
): List<Movie> {
    if (limit <= 0) return emptyList()
    val distinct = (movies + series).distinctBy { it.uniqueKey() }
    val (highRated, rest) = distinct.partition { (it.imdb ?: 0.0) >= HOME_HERO_MIN_IMDB }
    val sortedHighRated = highRated.sortedByDescending { it.imdb ?: 0.0 }
    return (sortedHighRated + rest).take(limit)
}

/**
 * Filters movies and series released in [year], removes duplicates and returns the best rated
 * ones (capped at [limit]) for the "New in 2026" row.
 */
fun selectYearItems(
    movies: List<Movie>,
    series: List<Movie>,
    year: Int = HOME_YEAR_FOCUS,
    limit: Int = HOME_ROW_LIMIT,
): List<Movie> = (movies + series)
    .filter { it.year == year }
    .distinctBy { it.uniqueKey() }
    .sortedByDescending { it.imdb ?: 0.0 }
    .take(limit)
