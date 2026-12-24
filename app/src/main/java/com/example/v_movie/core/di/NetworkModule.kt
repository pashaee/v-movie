package com.example.v_movie.core.di

import android.content.Context
import com.example.v_movie.BuildConfig
import com.example.v_movie.core.network.ApiHosts
import com.example.v_movie.core.network.CachedDns
import com.example.v_movie.core.network.CustomDns
import com.example.v_movie.core.network.DnsDiskStore
import com.example.v_movie.core.network.FailoverInterceptor
import com.example.v_movie.core.network.HostHealth
import com.example.v_movie.core.network.RetryInterceptor
import com.example.v_movie.core.network.RetryPolicy
import com.example.v_movie.core.network.StreamHttpClients
import com.example.v_movie.data.remote.ApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // Shorter API timeouts so a dead host fails over to the next server quickly.
    private const val CONNECT_TIMEOUT_SECONDS = 6L
    private const val READ_TIMEOUT_SECONDS = 12L
    private const val CALL_TIMEOUT_SECONDS = 30L

    private const val PLAYLIST_CONNECT_TIMEOUT_SECONDS = 8L
    private const val PLAYLIST_READ_TIMEOUT_SECONDS = 20L
    private const val PLAYLIST_CALL_TIMEOUT_SECONDS = 60L

    private const val PLAYLIST_RETRY_BACKOFF_MS = 300L
    private const val DNS_CACHE_FILE = "dns_cache.txt"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        isLenient = true
    }

    /**
     * Primary server first, then the failover servers (from BuildConfig).
     */
    @Provides
    @Singleton
    fun provideServerUrls(): List<HttpUrl> = ApiHosts.baseUrls.map { it.toHttpUrl() }

    /**
     * Direct resolvers (1.1.1.1 -> 8.8.8.8 -> system) wrapped into the in-app DNS cache
     * (memory + disk, TTL, stale fallback). Everything (API, M3U playlists, channel logos and
     * the player streams) resolves through this single instance; it is exposed as the concrete
     * [CachedDns] too, so the application can flush the memory layer when the network changes.
     */
    @Provides
    @Singleton
    fun provideCachedDns(@ApplicationContext context: Context): CachedDns = CachedDns(
        upstream = CustomDns.default(),
        disk = DnsDiskStore(File(context.cacheDir, DNS_CACHE_FILE)),
    )

    @Provides
    @Singleton
    fun provideDns(cachedDns: CachedDns): Dns = cachedDns

    /**
     * Host health/cooldown shared by the image fallback chain: a host that just failed is
     * skipped (offered last) by every poster and logo until its cooldown expires, instead of
     * being retried once per image. It is deliberately not the API failover interceptor.
     */
    @Provides
    @Singleton
    fun provideHostHealth(): HostHealth = HostHealth()

    @Provides
    @Singleton
    fun provideOkHttpClient(serverUrls: List<HttpUrl>, dns: Dns): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .dns(dns)
            .addInterceptor(FailoverInterceptor(serverUrls))

        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC },
            )
        }
        return builder.build()
    }

    /**
     * Client of the M3U playlists and of the channel logos (Coil reuses the same instance):
     * explicit DNS cache, longer body timeout, redirects and one light retry for GETs so a
     * single dropped connection does not fail the playlist or a logo.
     */
    @Provides
    @Singleton
    @PlaylistHttpClient
    fun providePlaylistHttpClient(dns: Dns): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(PLAYLIST_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(PLAYLIST_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(PLAYLIST_CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .dns(dns)
        .addInterceptor(
            RetryInterceptor(
                RetryPolicy(backoffMs = PLAYLIST_RETRY_BACKOFF_MS),
            ),
        )
        .build()

    /**
     * Client of the video player (VOD, HLS and live IPTV). Media3 uses it through
     * `PlayerFactory.createMediaSourceFactory`, so playback resolves through the same [CachedDns]
     * as the API, the M3U playlists and the Coil images; it carries no API failover (see
     * [StreamHttpClients]).
     */
    @Provides
    @Singleton
    @StreamHttpClient
    fun provideStreamHttpClient(dns: Dns): OkHttpClient = StreamHttpClients.create(dns)

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_PRIMARY)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)
}
