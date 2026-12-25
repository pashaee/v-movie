package com.example.v_movie.domain.model

private val PERSIAN_LANGUAGE_TOKENS =
    setOf("persian", "farsi", "fas", "fa", "fa-ir", "per", "فارسی", "پارسی")
private val PERSIAN_GROUP_KEYWORDS = listOf("iran", "persian", "فارسی")
private const val IRAN_COUNTRY_CODE = "ir"
private val LIST_SEPARATORS = charArrayOf(';', ',', '/', '|')

/** Lower-cased entries of a metadata list such as `Persian;English`. */
private fun String?.metadataTokens(): List<String> = orEmpty()
    .split(*LIST_SEPARATORS)
    .map { it.trim().lowercase() }
    .filter { it.isNotEmpty() }

private fun String.hasPersianLetter(): Boolean =
    any { it.isLetter() && Character.UnicodeBlock.of(it) == Character.UnicodeBlock.ARABIC }

/**
 * True for a Persian channel:
 * - its metadata says so: a Persian `language` or Iran as `country`, or
 * - it has neither field (usual for API search results) and its name or group is written in
 *   Persian script, or its group names Iran / Persian.
 *
 * Explicit non-Persian metadata is never overridden by the name or group.
 */
fun Channel.isPersianSpeaking(): Boolean {
    val languages = language.metadataTokens()
    val countries = country.metadataTokens()
    if (languages.any { it in PERSIAN_LANGUAGE_TOKENS } || IRAN_COUNTRY_CODE in countries) return true
    if (languages.isNotEmpty() || countries.isNotEmpty()) return false
    val groupText = group.orEmpty()
    return name.hasPersianLetter() ||
        groupText.hasPersianLetter() ||
        PERSIAN_GROUP_KEYWORDS.any { groupText.contains(it, ignoreCase = true) }
}

/**
 * Individual group names of a channel: M3U `group-title` may combine several groups with `;`
 * (`News;Sports`), so it is split, trimmed, stripped of blanks and de-duplicated.
 */
fun Channel.groupNames(): List<String> = group.orEmpty()
    .split(';')
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .distinct()

/**
 * Merges search-result channels (primary) with playlist channels (secondary),
 * dropping entries without a stream URL and de-duplicating by stream URL.
 */
fun mergeChannels(primary: List<Channel>, secondary: List<Channel>): List<Channel> {
    val seenStreams = mutableSetOf<String>()
    return (primary + secondary).filter { channel ->
        channel.streamUrl.isNotBlank() && seenStreams.add(channel.streamUrl.trim().lowercase())
    }
}
