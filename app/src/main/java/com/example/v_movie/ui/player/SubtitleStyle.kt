package com.example.v_movie.ui.player

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView

/**
 * Subtitle look of the player: white text with a black outline and a **fully transparent**
 * box/window (the black band under the subtitles is removed). The ARGB values are plain
 * constants so the rules (and the size scaling) are unit tested on the JVM.
 */
object SubtitleStyleRules {

    /** White text (`#FFFFFFFF`). */
    const val TEXT_COLOR: Int = 0xFFFFFFFF.toInt()

    /** Transparent subtitle box (`#00000000`). */
    const val BACKGROUND_COLOR: Int = 0x00000000

    /** Transparent band/window (`#00000000`). */
    const val WINDOW_COLOR: Int = 0x00000000

    /** Black outline (`#FF000000`), used with `CaptionStyleCompat.EDGE_TYPE_OUTLINE`. */
    const val EDGE_COLOR: Int = 0xFF000000.toInt()

    /** Fractional text size of the Media3 [SubtitleView] for a [SubtitleSize] preset. */
    fun textSizeFraction(baseFraction: Float, scale: Float): Float = baseFraction * scale

    /** Media3 caption style built from the constants above (edge type: outline). */
    fun captionStyle(): CaptionStyleCompat = CaptionStyleCompat(
        TEXT_COLOR,
        BACKGROUND_COLOR,
        WINDOW_COLOR,
        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        EDGE_COLOR,
        null,
    )
}

/**
 * Applies the app subtitle style **and** the selected text size to a Media3 [SubtitleView].
 * Embedded styles/font sizes of the stream are ignored so changing the size from the gear
 * menu never drops the outline or brings the black box back.
 */
@OptIn(UnstableApi::class)
internal fun SubtitleView.applyAppStyle(size: SubtitleSize) {
    setStyle(SubtitleStyleRules.captionStyle())
    setApplyEmbeddedStyles(false)
    setApplyEmbeddedFontSizes(false)
    setFractionalTextSize(
        SubtitleStyleRules.textSizeFraction(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION, size.scale),
    )
}
