package com.example.v_movie.core.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * OkHttp client used only for the public M3U playlist download (no API failover interceptor,
 * longer timeouts because the playlist is a few megabytes on slow connections).
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PlaylistHttpClient

