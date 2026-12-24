package com.example.v_movie.player

/**
 * ExoPlayer buffer tuning for unstable Iranian connections:
 * - VOD (movies/series) buffers ahead generously so short drops don't stall playback,
 * - live IPTV keeps a deeper forward buffer than before (so a flaky stream keeps playing)
 *   with no back buffer (seeking back in a live stream is meaningless and wastes RAM),
 * - low-RAM devices (many Android TV boxes) get a reduced profile that never exceeds the
 *   normal profile, keeping memory pressure under control.
 */
data class LoadControlConfig(
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForRebufferMs: Int,
    val backBufferMs: Int,
)

fun loadControlConfig(isLive: Boolean, lowRam: Boolean = false): LoadControlConfig = when {
    isLive && lowRam -> LoadControlConfig(
        minBufferMs = 8_000,
        maxBufferMs = 22_000,
        bufferForPlaybackMs = 1_500,
        bufferForRebufferMs = 2_500,
        backBufferMs = 0,
    )

    isLive -> LoadControlConfig(
        minBufferMs = 12_000,
        maxBufferMs = 35_000,
        bufferForPlaybackMs = 2_000,
        bufferForRebufferMs = 3_500,
        backBufferMs = 0,
    )

    lowRam -> LoadControlConfig(
        minBufferMs = 12_000,
        maxBufferMs = 35_000,
        bufferForPlaybackMs = 2_000,
        bufferForRebufferMs = 4_000,
        backBufferMs = 15_000,
    )

    else -> LoadControlConfig(
        minBufferMs = 20_000,
        maxBufferMs = 60_000,
        bufferForPlaybackMs = 2_500,
        bufferForRebufferMs = 5_000,
        backBufferMs = 30_000,
    )
}
