package com.example.v_movie.core.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Lightweight fallback for poster/cover URLs: media images live on the same host as the API
 * (`https://{server}/uploads/...`), so when one server host fails to serve an image we can try
 * the same path on the remaining API hosts. Returns an empty list for non-API hosts
 * (e.g. channel logos from third-party CDNs), keeping the fallback strictly opt-in.
 */
object ImageUrlFallback {

    fun candidates(
        originalUrl: String?,
        apiHosts: List<String>,
        health: HostHealth? = null,
    ): List<String> {
        if (originalUrl.isNullOrBlank() || apiHosts.isEmpty()) return emptyList()
        val parsed = originalUrl.toHttpUrlOrNull() ?: return emptyList()
        if (parsed.host !in apiHosts) return emptyList()

        // Hosts that just failed (shared cooldown) are offered last, so a poster switches to the
        // healthy server instead of waiting for a dead one first.
        val ordered = health?.prioritize(apiHosts) ?: apiHosts
        return ordered
            .filter { host -> host != parsed.host }
            .map { host -> parsed.newBuilder().host(host).build().toString() }
    }
}
