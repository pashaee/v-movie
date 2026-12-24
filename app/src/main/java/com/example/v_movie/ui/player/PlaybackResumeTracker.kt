package com.example.v_movie.ui.player

/**
 * Decides whether playback continues when the app returns to the foreground.
 *
 * The lifecycle pauses the player on `ON_PAUSE`/`ON_STOP` and must resume it on `ON_RESUME`, but
 * calling `play()` unconditionally would undo an explicit pause of the user (and restart a stream
 * the user stopped). The tracker records the user's intent on the first pause of a background
 * transition — `ON_STOP` follows `ON_PAUSE` and must not overwrite it — and hands the decision
 * back exactly once on the next foreground return.
 *
 * Pure Kotlin so the rule is covered by a JVM unit test.
 */
class PlaybackResumeTracker {

    private var inBackground = false
    private var resumeOnReturn = false

    /**
     * Called while the app goes to the background with the state the player had right before the
     * lifecycle paused it. Repeated calls of the same transition are ignored.
     */
    fun onBackgrounded(playWhenReady: Boolean) {
        if (inBackground) return
        inBackground = true
        resumeOnReturn = playWhenReady
    }

    /** Called on every foreground return; `true` when playback should be resumed now. */
    fun onForegrounded(): Boolean {
        val resume = resumeOnReturn
        inBackground = false
        resumeOnReturn = false
        return resume
    }
}
