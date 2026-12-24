package com.example.v_movie.player

import android.app.ActivityManager
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer

/**
 * ExoPlayer builder with a load control tuned per content type (VOD vs live IPTV) and per
 * device class (low-RAM TV boxes get a smaller buffer profile).
 */
@OptIn(UnstableApi::class)
object PlayerFactory {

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

    fun create(context: Context, mediaUrl: String?, isLive: Boolean = false): ExoPlayer =
        ExoPlayer.Builder(context)
            .setLoadControl(createLoadControl(isLive, isLowRamDevice(context)))
            .build()
            .apply {
                if (!mediaUrl.isNullOrBlank()) {
                    setMediaItem(MediaItem.fromUri(mediaUrl))
                    prepare()
                    playWhenReady = true
                }
            }

    private fun isLowRamDevice(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return activityManager?.isLowRamDevice == true
    }
}
