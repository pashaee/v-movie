package com.example.v_movie

import android.app.ActivityManager
import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.v_movie.core.cache.TempCacheCleaner
import com.example.v_movie.core.cache.cacheLimits
import com.example.v_movie.core.di.PlaylistHttpClient
import com.example.v_movie.core.image.buildAppImageLoader
import com.example.v_movie.core.network.CachedDns
import com.example.v_movie.core.network.CustomDns
import com.example.v_movie.core.network.StreamHttpClients
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class VMovieApplication : Application(), ImageLoaderFactory {

    /** Same client as the M3U playlists: cached DNS + light retry for channel logos. */
    @Inject
    @PlaylistHttpClient
    lateinit var imageHttpClient: OkHttpClient

    /** In-app DNS cache (memory + disk); its memory layer is flushed on network changes. */
    @Inject
    lateinit var dnsCache: CachedDns

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Keeps the cache directory of low-RAM devices from filling up with stale temp files.
        val limits = cacheLimits(isLowRamDevice())
        backgroundScope.launch { TempCacheCleaner.clean(this@VMovieApplication, limits) }
        registerDnsInvalidation()
    }

    override fun newImageLoader(): ImageLoader =
        buildAppImageLoader(this, imageHttpClientOrFallback())

    /**
     * The playlist/image client injected by Hilt. Coil can ask for its loader before
     * `Application.onCreate()` finished (a ContentProvider initializing Coil, for example), when
     * the injected field is still unset; in that case a standalone client with the same in-app
     * DNS cache and light GET retry is built instead of throwing
     * `UninitializedPropertyAccessException`.
     */
    private fun imageHttpClientOrFallback(): OkHttpClient =
        if (::imageHttpClient.isInitialized) {
            imageHttpClient
        } else {
            StreamHttpClients.create(CustomDns.default())
        }

    /**
     * Drops the in-memory DNS entries whenever a network becomes available or is lost: an address
     * resolved on Wi-Fi is often unreachable on mobile data (and the other way around). The disk
     * cache keeps its TTL + stale window, so a flaky resolver still answers. This only listens to
     * connectivity changes and never modifies a system or Wi-Fi setting.
     */
    private fun registerDnsInvalidation() {
        val manager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = dnsCache.clear()

            override fun onLost(network: Network) = dnsCache.clear()
        }
        runCatching { manager.registerNetworkCallback(request, callback) }
    }

    private fun isLowRamDevice(): Boolean {
        val activityManager = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
        return activityManager?.isLowRamDevice == true
    }
}
