package com.example.v_movie.ui.player

import androidx.media3.common.Player
import kotlin.math.roundToInt

/** Subtitle text size presets (fractional scale applied to Media3 SubtitleView). */
enum class SubtitleSize(val scale: Float) {
    SMALL(0.75f),
    MEDIUM(1.0f),
    LARGE(1.4f),
}

/** Subtitle track choice exposed by the player settings panel. */
sealed interface SubtitleTrackSelection {
    /** Let the player pick the best matching text track (default behaviour). */
    data object Automatic : SubtitleTrackSelection

    /** Subtitles turned off completely. */
    data object Off : SubtitleTrackSelection

    /** One specific text track of one specific Media3 track group. */
    data class Track(val groupIndex: Int, val trackIndex: Int) : SubtitleTrackSelection
}

/** One subtitle entry rendered in the settings panel. */
data class SubtitleTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
) {
    val id: String get() = SubtitleTrackRules.optionId(groupIndex, trackIndex)
    val selection: SubtitleTrackSelection get() = SubtitleTrackSelection.Track(groupIndex, trackIndex)
}

/** What the "retry" button of the playback error state has to do. */
enum class RetryAction {
    /** The player still holds its media item: preparing it again is enough. */
    PREPARE,

    /** The media item never made it into the player: build it again from the retained source. */
    RELOAD,

    /** There is no source to play. */
    NONE,
}

/**
 * Pure logic of the in-player settings panel (brightness steps and subtitle selection ids)
 * so it can be unit tested without a device.
 */
object PlayerControlRules {

    const val MIN_BRIGHTNESS = 0.05f
    const val MAX_BRIGHTNESS = 1f
    const val BRIGHTNESS_STEP = 0.1f
    const val DEFAULT_BRIGHTNESS = 0.5f

    /** Window brightness after a quick step (e.g. `+0.1` / `-0.1`), clamped and rounded. */
    fun stepBrightness(current: Float, delta: Float = BRIGHTNESS_STEP): Float {
        val stepped = (current + delta).coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
        return (stepped * 100f).roundToInt() / 100f
    }

    fun brightnessPercent(value: Float): Int = (value.coerceIn(0f, 1f) * 100f + 0.5f).toInt()

    fun initialBrightness(windowBrightness: Float): Float =
        if (windowBrightness in 0.01f..1f) windowBrightness else DEFAULT_BRIGHTNESS

    /**
     * Screen must stay awake while a video is actually playing: paused, idle (initial
     * prepare/error) and ended playback must release the wake lock again.
     */
    fun shouldKeepScreenOn(playWhenReady: Boolean, state: Int): Boolean =
        playWhenReady && state != Player.STATE_IDLE && state != Player.STATE_ENDED

    fun retryAction(mediaItemCount: Int, sourceUrl: String?): RetryAction = when {
        mediaItemCount > 0 -> RetryAction.PREPARE
        !sourceUrl.isNullOrBlank() -> RetryAction.RELOAD
        else -> RetryAction.NONE
    }

    /** Resume offset threshold: everything from 95% of the duration restarts from the beginning. */
    const val RESUME_END_PERCENT = 95L

    /**
     * Position to resume from: a finished (or almost finished) stream starts again from 0
     * instead of resuming from the very last seconds. Integer math only (no Float rounding);
     * an unknown duration (live / `C.TIME_UNSET`, i.e. `<= 0`) keeps the saved position.
     */
    fun resumePosition(positionMs: Long, durationMs: Long): Long =
        if (durationMs > 0L && positionMs > 0L && positionMs >= durationMs * RESUME_END_PERCENT / 100L) {
            0L
        } else {
            positionMs
        }
}
