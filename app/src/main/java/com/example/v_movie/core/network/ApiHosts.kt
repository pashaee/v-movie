package com.example.v_movie.core.network

import com.example.v_movie.BuildConfig

/**
 * Single source of truth for the API server list (primary first, then failovers).
 * Used by [com.example.v_movie.core.di.NetworkModule] and by the image fallback helper.
 */
object ApiHosts {

    val baseUrls: List<String> = listOf(
        BuildConfig.API_BASE_PRIMARY,
        BuildConfig.API_BASE_FAILOVER_1,
        BuildConfig.API_BASE_FAILOVER_2,
    )

    val hosts: List<String> = baseUrls.mapNotNull { url ->
        Regex("https?://([^/]+)").find(url)?.groupValues?.getOrNull(1)
    }
}
