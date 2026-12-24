package com.example.v_movie

import android.app.ActivityManager
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.v_movie.core.cache.TempCacheCleaner
import com.example.v_movie.core.cache.cacheLimits
import com.example.v_movie.core.di.PlaylistHttpClient
import com.example.v_movie.core.image.buildAppImageLoader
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

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Keeps the cache directory of low-RAM devices from filling up with stale temp files.
        val limits = cacheLimits(isLowRamDevice())
        backgroundScope.launch { TempCacheCleaner.clean(this@VMovieApplication, limits) }
    }

    override fun newImageLoader(): ImageLoader =
        buildAppImageLoader(this, imageHttpClient)

    private fun isLowRamDevice(): Boolean {
        val activityManager = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
        return activityManager?.isLowRamDevice == true
    }
}
