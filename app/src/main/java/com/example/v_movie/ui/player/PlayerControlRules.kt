package com.example.v_movie.ui.player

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
}
