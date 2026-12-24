package com.example.v_movie.core.network

import okhttp3.Dns
import java.net.InetAddress

/** One DNS cache record: resolved IPv4 addresses and the moment they stop being fresh. */
data class DnsCacheEntry(
    val host: String,
    val addresses: List<String>,
    val expiresAt: Long,
) {
    fun isFresh(now: Long): Boolean = now < expiresAt

    /** Expired entries may still be served as a fallback while they are not too old. */
    fun isStaleUsable(now: Long, maxStaleMs: Long): Boolean =
        !isFresh(now) && now - expiresAt <= maxStaleMs
}

/**
 * DNS layer of the app with memory + disk cache, TTL and stale fallback:
 * 1) a fresh memory entry answers immediately (no socket, no disk),
 * 2) a fresh disk entry is promoted to the memory cache,
 * 3) the upstream resolver runs ([CustomDns]: 1.1.1.1 -> 8.8.8.8 -> [Dns.SYSTEM]),
 * 4) any upstream failure serves the expired entry while it is still within [maxStaleMs],
 *    so a flaky/blocked DNS never blocks playlists or channel logos.
 *
 * Pure JVM (no Android APIs) so the cache and its fallbacks are covered by unit tests.
 */
class CachedDns(
    private val upstream: Dns,
    private val disk: DnsDiskStore? = null,
    private val now: () -> Long = System::currentTimeMillis,
    private val ttlMs: Long = DEFAULT_TTL_MS,
    private val maxStaleMs: Long = MAX_STALE_MS,
    private val maxEntries: Int = MAX_ENTRIES,
) : Dns {

    /** Access-ordered map: the eldest entry is the least recently used one. */
    private val memory = LinkedHashMap<String, DnsCacheEntry>(16, 0.75f, true)
    private val lock = Any()

    override fun lookup(hostname: String): List<InetAddress> {
        val host = hostname.trim().lowercase().trimEnd('.')
        if (host.isEmpty()) return upstream.lookup(hostname)
        val current = now()

        memoryFresh(host, current)?.let { entry -> return entry.toAddresses() }

        val persisted = disk?.read(host)
        if (persisted != null && persisted.isFresh(current)) {
            remember(persisted)
            persisted.toAddresses().takeIf { it.isNotEmpty() }?.let { return it }
        }

        val resolved = try {
            upstream.lookup(hostname)
        } catch (error: Exception) {
            staleEntry(host, persisted, current)?.let { entry -> return entry.toAddresses() }
            throw error
        }

        if (resolved.isNotEmpty()) {
            val entry = DnsCacheEntry(
                host = host,
                addresses = resolved.mapNotNull { address -> address.hostAddress },
                expiresAt = current + ttlMs,
            )
            remember(entry)
            disk?.write(entry)
            return resolved
        }

        staleEntry(host, persisted, current)?.let { entry -> return entry.toAddresses() }
        return resolved
    }

    private fun memoryFresh(host: String, current: Long): DnsCacheEntry? = synchronized(lock) {
        memory[host]?.takeIf { entry -> entry.isFresh(current) }
    }

    /**
     * Drops every in-memory entry. The application calls it when the active network changes:
     * addresses resolved on Wi-Fi are often unreachable on mobile data (and the other way
     * around), so the next lookup resolves again. The disk cache is kept, so a failing resolver
     * still has its TTL/stale fallback.
     */
    fun clear() {
        synchronized(lock) { memory.clear() }
    }

    private fun staleEntry(host: String, persisted: DnsCacheEntry?, current: Long): DnsCacheEntry? {
        val fromMemory = synchronized(lock) {
            memory[host]?.takeIf { entry -> entry.isStaleUsable(current, maxStaleMs) }
        }
        if (fromMemory != null) return fromMemory
        return persisted?.takeIf { entry -> entry.isStaleUsable(current, maxStaleMs) }
    }

    private fun remember(entry: DnsCacheEntry) {
        synchronized(lock) {
            memory[entry.host] = entry
            while (memory.size > maxEntries) {
                val eldest = memory.entries.iterator()
                if (!eldest.hasNext()) break
                eldest.next()
                eldest.remove()
            }
        }
    }

    private fun DnsCacheEntry.toAddresses(): List<InetAddress> = addresses.mapNotNull(::parseIpv4)

    companion object {
        const val DEFAULT_TTL_MS = 10 * 60 * 1000L
        const val MAX_STALE_MS = 24 * 60 * 60 * 1000L
        const val MAX_ENTRIES = 64

        /** Parses an IPv4 literal without touching any name service (safe for cached values). */
        internal fun parseIpv4(value: String): InetAddress? {
            val parts = value.trim().split('.')
            if (parts.size != 4) return null
            val bytes = ByteArray(4)
            for (index in parts.indices) {
                val octet = parts[index].toIntOrNull() ?: return null
                if (octet !in 0..255) return null
                bytes[index] = octet.toByte()
            }
            return runCatching { InetAddress.getByAddress(bytes) }.getOrNull()
        }
    }
}
