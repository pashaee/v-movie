package com.example.v_movie.domain.model

/**
 * Normalises the raw age rating of the catalog API into a compact, globally readable badge.
 *
 * - standard labels (`G`, `PG`, `PG-13`, `R`, `NC-17`, `TV-Y`, `TV-Y7`, `TV-G`, `TV-PG`,
 *   `TV-14`, `TV-MA`) are kept as they are (upper-cased),
 * - numeric values (also Persian/Arabic digits, `+18`, `18+`, `رده سنی: بالای 18 سال`) map to
 *   `+18` (18+), `+16` (16-17), `PG-13` (13-15), `PG` (7-12) and `G` (below 7),
 * - empty or unreadable values return `null`, so the caller hides the badge.
 *
 * Pure Kotlin (no Android APIs) so every rule is covered by JVM unit tests.
 */
object AgeRatingFormatter {

    private val KNOWN_LABELS = setOf(
        "G",
        "PG",
        "PG-13",
        "R",
        "NC-17",
        "TV-Y",
        "TV-Y7",
        "TV-G",
        "TV-PG",
        "TV-14",
        "TV-MA",
    )
    private val NUMBERS = Regex("\\d{1,3}")
    private val PERSIAN_DIGITS = '۰'..'۹'
    private val ARABIC_DIGITS = '٠'..'٩'

    fun format(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val normalized = toLatinDigits(value)
            .replace(" ", "")
            .replace("\u200c", "")
            .replace("_", "-")
            .uppercase()
        if (normalized in KNOWN_LABELS) return normalized
        val age = NUMBERS.find(normalized)?.value?.toIntOrNull() ?: return null
        return when {
            age >= ADULT_AGE -> ADULT_BADGE
            age >= TEEN_AGE -> TEEN_BADGE
            age >= PG13_AGE -> PG13_BADGE
            age >= PG_AGE -> PG_BADGE
            else -> GENERAL_BADGE
        }
    }

    private fun toLatinDigits(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                in PERSIAN_DIGITS -> append('0' + (char - PERSIAN_DIGITS.first))
                in ARABIC_DIGITS -> append('0' + (char - ARABIC_DIGITS.first))
                else -> append(char)
            }
        }
    }

    private const val GENERAL_BADGE = "G"
    private const val PG_BADGE = "PG"
    private const val PG13_BADGE = "PG-13"
    private const val TEEN_BADGE = "+16"
    private const val ADULT_BADGE = "+18"
    private const val PG_AGE = 7
    private const val PG13_AGE = 13
    private const val TEEN_AGE = 16
    private const val ADULT_AGE = 18
}
