package com.example.v_movie.core.network

import java.util.concurrent.ConcurrentHashMap

/**
 * Host health/cooldown shared by the image fallback chain (one singleton instance).
 *
 * The API [FailoverInterceptor] keeps its own sticky-host state and must not be installed on the
 * playlist/image/stream clients (it rewrites the host to an API server). This small tracker gives
 * the images the same idea without touching those clients: a host that just failed is put on a
 * cooldown and offered last until the cooldown expires, so a grid of posters does not wait for a
 * dead host on every single card. Pure JVM and thread-safe.
 */
class HostHealth(
    private val now: () -> Long = System::currentTimeMillis,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
) {

    private val cooldownUntil = ConcurrentHashMap<String, Long>()

    /**
     * Keeps the relative order of [hosts] but moves the hosts that are cooling down behind the
     * healthy ones.
     */
    fun prioritize(hosts: List<String>): List<String> {
        val current = now()
        val (healthy, cooling) = hosts.partition { host ->
            (cooldownUntil[key(host)] ?: 0L) <= current
        }
        return healthy + cooling
    }

    fun isCoolingDown(host: String): Boolean =
        host.isNotBlank() && (cooldownUntil[key(host)] ?: 0L) > now()

    fun markHealthy(host: String) {
        if (host.isNotBlank()) cooldownUntil.remove(key(host))
    }

    fun markFailed(host: String) {
        if (host.isBlank()) return
        cooldownUntil[key(host)] = now() + cooldownMs
    }

    private fun key(host: String): String = host.trim().lowercase()

    companion object {
        const val DEFAULT_COOLDOWN_MS = 60_000L
    }
}
