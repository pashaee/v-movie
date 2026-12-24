package com.example.v_movie.domain.model

/** Icon family of a genre card on the "categories" page. */
enum class GenreIcon {
    DOCUMENTARY,
    CRIME,
    SPORTS,
    ACTION,
    COMEDY,
    DRAMA,
    SCI_FI,
    HORROR,
    ANIMATION,
    FAMILY,
    MUSIC,
    NEWS,
    GENERIC,
}

/**
 * Maps the genre titles returned by `genre/all` to an icon family. Pure Kotlin so the mapping
 * is unit tested; the drawable mapping lives in the UI layer.
 */
object GenreIconRules {

    private val KEYWORDS: List<Pair<GenreIcon, List<String>>> = listOf(
        GenreIcon.DOCUMENTARY to listOf("مستند", "documentary", "docu"),
        GenreIcon.CRIME to listOf("جنایی", "جنایت", "پلیسی", "crime", "detective", "heist"),
        GenreIcon.SPORTS to listOf("ورزش", "sport"),
        GenreIcon.ACTION to listOf("اکشن", "action", "ماجراجو", "adventure", "war", "جنگ"),
        GenreIcon.COMEDY to listOf("کمدی", "خنده", "comedy"),
        GenreIcon.DRAMA to listOf("درام", "drama"),
        GenreIcon.SCI_FI to listOf("علمی", "تخیلی", "scifi", "sci-fi", "science", "فانتزی", "fantasy"),
        GenreIcon.HORROR to listOf("ترسناک", "ترس", "دلهره", "horror", "thriller"),
        GenreIcon.ANIMATION to listOf("انیمیشن", "انیمه", "animation", "anime", "کارتون", "cartoon"),
        GenreIcon.FAMILY to listOf("خانواده", "کودک", "family", "kids"),
        GenreIcon.MUSIC to listOf("موسیقی", "music", "concert"),
        GenreIcon.NEWS to listOf("خبر", "news"),
    )

    fun iconFor(title: String): GenreIcon {
        val value = title.trim()
        if (value.isEmpty()) return GenreIcon.GENERIC
        return KEYWORDS.firstOrNull { (_, keywords) ->
            keywords.any { keyword -> value.contains(keyword, ignoreCase = true) }
        }?.first ?: GenreIcon.GENERIC
    }
}
