package com.example.v_movie.player

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.v_movie.BuildConfig
import okhttp3.OkHttpClient

/**
 * ExoPlayer builder with a load control tuned per content type (VOD vs live IPTV) and per
 * device class (low-RAM TV boxes get a smaller buffer profile).
 *
 * Every media request goes through the app stream client (`@StreamHttpClient`): it resolves the
 * stream hosts with the in-app DNS cache (`1.1.1.1` -> `8.8.8.8` -> `Dns.SYSTEM`) and retries a
 * dropped GET, instead of using the system DNS like the default Media3 HTTP stack does.
 */
@OptIn(UnstableApi::class)
object PlayerFactory {

    private const val TAG = "PlayerFactory"

    fun createLoadControl(isLive: Boolean, lowRam: Boolean = false): DefaultLoadControl {
        val config = loadControlConfig(isLive, lowRam)
        return DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                config.minBufferMs,
                config.maxBufferMs,
                config.bufferForPlaybackMs,
                config.bufferForRebufferMs,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(config.backBufferMs, config.backBufferMs > 0)
            .build()
    }

    /** Media source factory of the player: every stream request is sent by [streamClient]. */
    fun createMediaSourceFactory(
        context: Context,
        streamClient: OkHttpClient,
    ): DefaultMediaSourceFactory = DefaultMediaSourceFactory(context)
        .setDataSourceFactory(
            OkHttpDataSource.Factory(streamClient).setUserAgent(userAgent()),
        )

    fun create(
        context: Context,
        mediaUrl: String?,
        isLive: Boolean = false,
        streamClient: OkHttpClient? = null,
    ): ExoPlayer = ExoPlayer.Builder(context)
        .setLoadControl(createLoadControl(isLive, isLowRamDevice(context)))
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            // Take audio focus so music apps duck/pause while a movie plays.
            true,
        )
        // Pause playback automatically when headphones are unplugged.
        .setHandleAudioBecomingNoisy(true)
        .apply {
            // Without a client the player would fall back to the platform HTTP stack (system
            // DNS); the app always passes the `@StreamHttpClient` instance.
            if (streamClient != null) {
                setMediaSourceFactory(createMediaSourceFactory(context, streamClient))
            }
        }
        .build()
        .apply {
            if (!mediaUrl.isNullOrBlank()) load(this, mediaUrl)
        }

    /**
     * Puts [mediaUrl] into [player] and starts it; used on creation and by the retry button.
     *
     * A manifest whose Media3 module is missing would throw inside `setMediaItem`: the failure
     * is logged and reported as `false`, so PlayerScreen shows its error state instead of
     * crashing. The source stays with the caller, so it can be loaded again.
     */
    fun load(player: Player, mediaUrl: String): Boolean = runCatching {
        player.setMediaItem(MediaItem.fromUri(mediaUrl))
        player.prepare()
        player.playWhenReady = true
    }.onFailure { error ->
        Log.e(TAG, "Unable to start playback", error)
    }.isSuccess

    /** User-Agent of the stream requests (some CDNs reject requests without one). */
    private fun userAgent(): String =
        "v-movie/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE})"

    private fun isLowRamDevice(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return activityManager?.isLowRamDevice == true
    }
}
