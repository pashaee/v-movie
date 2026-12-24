package com.example.v_movie.core.cache

/** One temporary file (relative path inside the cache directory) used by the janitor rules. */
data class TempFileEntry(
    val path: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
)

/**
 * Pure retention rules of the temporary cache: files older than the age limit are always
 * dropped, then the oldest remaining files are removed until the survivors fit into
 * [CacheLimits.maxTempBytes]. Kept free of Android APIs so it is unit tested on the JVM.
 */
object CacheJanitor {

    fun selectForDeletion(
        entries: List<TempFileEntry>,
        now: Long,
        limits: CacheLimits,
    ): List<String> {
        val expired = entries.filter { entry -> now - entry.lastModifiedMs > limits.maxTempAgeMs }
        val expiredPaths = expired.map { it.path }.toSet()
        val surviving = entries
            .filterNot { it.path in expiredPaths }
            // Newest first, so the tail of the list is the oldest and gets deleted first.
            .sortedByDescending { it.lastModifiedMs }

        var totalBytes = surviving.sumOf { it.sizeBytes }
        val overflow = ArrayList<String>()
        for (entry in surviving.asReversed()) {
            if (totalBytes <= limits.maxTempBytes) break
            overflow += entry.path
            totalBytes -= entry.sizeBytes
        }
        return expired.map { it.path } + overflow
    }
}
