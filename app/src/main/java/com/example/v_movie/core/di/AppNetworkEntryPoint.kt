package com.example.v_movie.core.di

import com.example.v_movie.core.network.HostHealth
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient

/**
 * Hilt entry point for the network singletons the Compose layer needs directly:
 * - the player composable builds its Media3 data source factory outside a ViewModel and needs the
 *   `@StreamHttpClient` (in-app DNS cache + light retry, no API failover),
 * - every poster/logo composable reports failures to the one shared [HostHealth], so a dead API
 *   host is skipped by the whole grid until its cooldown expires.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppNetworkEntryPoint {

    @StreamHttpClient
    fun streamHttpClient(): OkHttpClient

    fun hostHealth(): HostHealth
}
