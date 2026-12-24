package com.example.v_movie.core.di

import android.app.ActivityManager
import android.content.Context
import com.example.v_movie.core.cache.CacheLimits
import com.example.v_movie.core.cache.cacheLimits
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Retention policy of the Room catalogs and of the temporary cache, tuned per device class:
 * low-RAM devices (Android TV boxes, old phones) keep far fewer rows and temp bytes.
 */
@Module
@InstallIn(SingletonComponent::class)
object CacheModule {

    @Provides
    @Singleton
    fun provideCacheLimits(@ApplicationContext context: Context): CacheLimits =
        cacheLimits(isLowRamDevice(context))

    private fun isLowRamDevice(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return activityManager?.isLowRamDevice == true
    }
}
