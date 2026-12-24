package com.example.v_movie.domain.model

/**
 * Presentation metadata of the detail header, derived from the API `title`, `description`
 * (which mixes a "label: value" block into the synopsis) and the DTO country list.
 */
data class MediaMetadata(
    val originalTitle: String,
    val persianTitle: String?,
    val country: String?,
    val ageRating: String?,
    val synopsis: String?,
    val cast: List<String>,
    val directors: List<String>,
) {
    val hasCastAndCrew: Boolean get() = cast.isNotEmpty() || directors.isNotEmpty()
}

/** Parses the presentation metadata of a [MediaDetail]. */
fun MediaDetail.toMetadata(): MediaMetadata = MediaMetadataParser.parse(
    title = title,
    description = description,
    countries = countries,
)

/**
 * Cleans the descriptions returned by the catalog API. The API prepends a block of
 * `label: value` lines (original/Persian name, IMDb, genre, year, country, language,
 * age rating, format, quality, size, cast, director) before the actual synopsis.
 * This parser
 *  - drops those label lines so only the clean synopsis is left for the description box,
 *  - extracts the Persian name, country, age rating, cast and director for the header
 *    and the "Cast & crew" section.
 *
 * Pure Kotlin (no Android APIs) so every rule is covered by JVM unit tests.
 */
object MediaMetadataParser {

    private enum class Field {
        ORIGINAL_TITLE,
        PERSIAN_TITLE,
        IMDB,
        GENRE,
        YEAR,
        COUNTRY,
        LANGUAGE,
        AGE_RATING,
        FORMAT,
        QUALITY,
        SIZE,
        CAST,
        DIRECTOR,
        /** Metadata that is dropped from the synopsis and not shown anywhere else. */
        IGNORED,
        /** Heading such as `خلاصه داستان` / `خلاصه سریال`: drop the heading, keep its value. */
        SYNOPSIS_HEADING,
    }

    private const val MAX_LABEL_LENGTH = 24
    private const val COUNTRY_SEPARATOR = "، "
    private val PARENTHETICAL = Regex("\\(([^)]*)\\)|\\[([^\\]]*)]|（([^）]*)）")
    private val WHITESPACE = Regex("\\s+")
    private val MULTI_BLANK_LINES = Regex("\\n{3,}")
    private val LIST_SEPARATORS = Regex("[,،/|]")
    private val MEDIA_SUFFIXES = listOf(" سریال", " فیلم", " انیمیشن", " انیمه")

    private val LABELS: List<Pair<String, Field>> = listOf(
        "نام اصلی" to Field.ORIGINAL_TITLE,
        "نام انگلیسی" to Field.ORIGINAL_TITLE,
        "نام پارسی" to Field.PERSIAN_TITLE,
        "نام فارسی" to Field.PERSIAN_TITLE,
        "امتیاز imdb" to Field.IMDB,
        "امتیاز فیلم" to Field.IMDB,
        "امتیاز سریال" to Field.IMDB,
        "امتیاز" to Field.IMDB,
        "ژانر" to Field.GENRE,
        "سال تولید" to Field.YEAR,
        "سال ساخت" to Field.YEAR,
        "محصول" to Field.COUNTRY,
        "محصول کشور" to Field.COUNTRY,
        "کشور" to Field.COUNTRY,
        "تاریخ انتشار" to Field.IGNORED,
        "وضعیت" to Field.IGNORED,
        "زبان" to Field.LANGUAGE,
        "رده سنی" to Field.AGE_RATING,
        "رده‌بندی سنی" to Field.AGE_RATING,
        "فرمت" to Field.FORMAT,
        "کیفیت" to Field.QUALITY,
        "حجم" to Field.SIZE,
        "ستارگان" to Field.CAST,
        "بازیگران" to Field.CAST,
        "بازیگر" to Field.CAST,
        "کارگردان" to Field.DIRECTOR,
        "زیرنویس چسبیده پارسی" to Field.IGNORED,
        "زیرنویس چسبیده" to Field.IGNORED,
        "زیرنویس" to Field.IGNORED,
        "خلاصه" to Field.SYNOPSIS_HEADING,
        "خلاصه داستان" to Field.SYNOPSIS_HEADING,
        "خلاصه سریال" to Field.SYNOPSIS_HEADING,
    )

    /** Standalone metadata headings (without a `label: value` pair) that never reach the synopsis. */
    private val STANDALONE_NOISE: Set<String> = setOf(
        "خلاصه",
        "خلاصه داستان",
        "خلاصه سریال",
        "زیرنویس چسبیده پارسی",
        "زیرنویس چسبیده",
        "زیرنویس",
        "کیفیت",
        "فرمت",
        "حجم",
    )

    private val FIELDS: Map<String, Field> = LABELS.associate { (label, field) -> normalizeLabel(label) to field }

    /**
     * Extracts every known field and returns the cleaned synopsis. Unknown lines (the real
     * story text) are kept in order; the label lines never reach the returned values.
     */
    fun parse(
        title: String,
        description: String?,
        countries: List<String> = emptyList(),
    ): MediaMetadata {
        val values = mutableMapOf<Field, String>()
        val synopsisLines = ArrayList<String>()
        val seenSynopsisLines = HashSet<String>()

        fun addSynopsisLine(text: String) {
            if (text.isEmpty()) {
                synopsisLines += ""
                return
            }
            if (seenSynopsisLines.add(text)) synopsisLines += text
        }

        for (rawLine in description.orEmpty().lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                addSynopsisLine("")
                continue
            }
            val split = splitField(line)
            if (split == null) {
                if (normalizeLabel(line) in STANDALONE_NOISE) continue
                addSynopsisLine(line)
                continue
            }
            val kind = FIELDS[split.first]
            if (kind == null) {
                addSynopsisLine(line)
                continue
            }
            when (kind) {
                Field.IGNORED -> Unit
                Field.SYNOPSIS_HEADING -> if (split.second.isNotEmpty()) addSynopsisLine(split.second)
                else -> if (split.second.isNotEmpty()) values.putIfAbsent(kind, split.second)
            }
        }

        val synopsis = synopsisLines
            .joinToString("\n")
            .replace(MULTI_BLANK_LINES, "\n\n")
            .trim()
            .takeIf { it.isNotEmpty() }

        val originalTitle = originalTitle(title, values[Field.ORIGINAL_TITLE])
        val explicitPersian = values[Field.PERSIAN_TITLE]?.takeIf { it.isNotBlank() }
        val persianTitle = (explicitPersian ?: persianSegmentOf(title))
            ?.takeIf { it != originalTitle }

        val country = countries
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(COUNTRY_SEPARATOR)
            ?: values[Field.COUNTRY]?.takeIf { it.isNotBlank() }

        return MediaMetadata(
            originalTitle = originalTitle,
            persianTitle = persianTitle,
            country = country,
            ageRating = AgeRatingFormatter.format(values[Field.AGE_RATING]),
            synopsis = synopsis,
            cast = splitNames(values[Field.CAST]),
            directors = splitNames(values[Field.DIRECTOR]),
        )
    }

    /** Clean synopsis (description box) with every mixed metadata label removed. */
    fun cleanSynopsis(description: String?): String? = parse(title = "", description = description).synopsis

    /**
     * Original (English) name: the explicit `نام اصلی` field, otherwise the title without
     * Persian-only parentheticals ("Mr Irrelevant ( نسخه پرده ای )" -> "Mr Irrelevant").
     */
    fun originalTitle(title: String, extracted: String? = null): String {
        extracted?.takeIf { it.isNotBlank() }?.let { return it }
        val trimmed = title.trim()
        val stripped = stripPersianParenthetical(trimmed)
        return if (stripped.any(::isLatinLetter)) stripped else trimmed
    }

    /** Persian name: explicit `نام پارسی`/`نام فارسی` field, otherwise the Persian part of the title. */
    fun persianTitle(title: String, description: String? = null): String? {
        val extracted = extractField(description, "نام پارسی", "نام فارسی")
        if (extracted != null) return extracted
        return persianSegmentOf(title)?.takeIf { it != originalTitle(title, null) }
    }

    /**
     * Age rating as a compact standard badge (`PG-13`, `+16`, `+18`, `TV-MA`, ...) or `null`
     * when the description has no usable value.
     */
    fun ageRating(description: String?): String? =
        AgeRatingFormatter.format(extractField(description, "رده سنی", "رده‌بندی سنی"))

    /** Value of the first matching `label: value` line of the description. */
    fun extractField(description: String?, vararg labels: String): String? {
        if (description.isNullOrBlank()) return null
        val wanted = labels.map(::normalizeLabel).toSet()
        for (rawLine in description.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val split = splitField(line) ?: continue
            if (split.first in wanted && split.second.isNotEmpty()) return split.second
        }
        return null
    }

    private fun splitField(line: String): Pair<String, String>? {
        val index = line.indexOfFirst { it == ':' || it == '：' }
        if (index <= 0 || index > MAX_LABEL_LENGTH) return null
        val label = line.substring(0, index)
        if (label.isEmpty()) return null
        return normalizeLabel(label) to line.substring(index + 1).trim()
    }

    private fun normalizeLabel(label: String): String {
        val normalized = label
            .replace("\u200c", "")
            .replace(WHITESPACE, " ")
            .trim()
            .lowercase()
        val suffix = MEDIA_SUFFIXES.firstOrNull { suffix ->
            normalized.endsWith(suffix) && normalized.length > suffix.length
        } ?: return normalized
        return normalized.removeSuffix(suffix).trim()
    }

    private fun stripPersianParenthetical(title: String): String =
        PARENTHETICAL.replace(title) { match ->
            if (match.value.any(::isPersianChar)) " " else match.value
        }.replace(WHITESPACE, " ").trim()

    private fun persianSegmentOf(title: String): String? {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.none(::isLatinLetter)) {
            return trimmed.takeIf { value -> value.any(::isPersianChar) }
        }
        return PARENTHETICAL.findAll(trimmed)
            .map { match -> match.value.trim('(', ')', '[', ']', '（', '）').trim() }
            .firstOrNull { segment -> segment.isNotEmpty() && segment.any(::isPersianChar) }
    }

    private fun splitNames(value: String?): List<String> = value
        ?.split(LIST_SEPARATORS)
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()

    private fun isLatinLetter(char: Char): Boolean = char in 'A'..'Z' || char in 'a'..'z'

    private fun isPersianChar(char: Char): Boolean =
        Character.UnicodeBlock.of(char) == Character.UnicodeBlock.ARABIC
}

