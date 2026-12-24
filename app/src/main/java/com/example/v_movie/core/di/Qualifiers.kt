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

/**
 * OkHttp client of media playback (VOD, HLS and live IPTV). Media3 uses it through
 * `PlayerFactory.createMediaSourceFactory`, so every stream request resolves through the same
 * in-app DNS cache (`CachedDns`: 1.1.1.1 -> 8.8.8.8 -> system) as the rest of the app.
 *
 * It never carries the API failover interceptor: rewriting scheme/host/port of a media URL to
 * an API server would break the stream.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class StreamHttpClient

