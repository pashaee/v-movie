package com.example.v_movie.core.network

import java.io.File

/**
 * Tiny text-backed disk cache of the DNS records (`cacheDir/dns_cache.txt`), one line per host:
 * `host|expiresAt|ip,ip`. Written through a temp file and trimmed to the [maxEntries] records
 * with the furthest expiry, so the cache survives app restarts without growing forever.
 */
class DnsDiskStore(
    private val file: File,
    private val maxEntries: Int = CachedDns.MAX_ENTRIES,
) {
    private val lock = Any()
    private var snapshot: MutableMap<String, DnsCacheEntry>? = null

    fun read(host: String): DnsCacheEntry? = synchronized(lock) {
        load()[host]
    }

    fun write(entry: DnsCacheEntry) {
        synchronized(lock) {
            val entries = load()
            entries[entry.host] = entry
            while (entries.size > maxEntries) {
                val oldest = entries.values.minByOrNull { it.expiresAt } ?: break
                entries.remove(oldest.host)
            }
            persist(entries)
        }
    }

    private fun load(): MutableMap<String, DnsCacheEntry> {
        snapshot?.let { entries -> return entries }
        val entries = LinkedHashMap<String, DnsCacheEntry>()
        runCatching {
            if (!file.exists()) return@runCatching
            file.readLines().forEach { line ->
                parseLine(line)?.let { entry -> entries[entry.host] = entry }
            }
        }
        snapshot = entries
        return entries
    }

    private fun persist(entries: Map<String, DnsCacheEntry>) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(
                entries.values.joinToString(separator = "\n") { entry ->
                    "${entry.host}|${entry.expiresAt}|${entry.addresses.joinToString(",")}"
                },
            )
            if (file.exists()) file.delete()
            temp.renameTo(file)
        }
    }

    private fun parseLine(line: String): DnsCacheEntry? {
        val parts = line.trim().split('|')
        if (parts.size != 3) return null
        val host = parts[0].trim()
        val expiresAt = parts[1].toLongOrNull() ?: return null
        val addresses = parts[2].split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (host.isEmpty() || addresses.isEmpty()) return null
        return DnsCacheEntry(host = host, addresses = addresses, expiresAt = expiresAt)
    }
}
