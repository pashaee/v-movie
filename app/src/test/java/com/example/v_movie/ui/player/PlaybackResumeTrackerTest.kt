package com.example.v_movie.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackResumeTrackerTest {

    @Test
    fun `nothing is resumed before the app ever went to the background`() {
        val tracker = PlaybackResumeTracker()

        assertFalse(tracker.onForegrounded())
    }

    @Test
    fun `a running player resumes when the app returns to the foreground`() {
        val tracker = PlaybackResumeTracker()

        tracker.onBackgrounded(playWhenReady = true)

        assertTrue(tracker.onForegrounded())
    }

    @Test
    fun `an explicit pause of the user is never undone by returning to the foreground`() {
        val tracker = PlaybackResumeTracker()

        tracker.onBackgrounded(playWhenReady = false)

        assertFalse(tracker.onForegrounded())
    }

    @Test
    fun `the stop event that follows the pause keeps the recorded intent`() {
        val tracker = PlaybackResumeTracker()

        // ON_PAUSE while the user was watching.
        tracker.onBackgrounded(playWhenReady = true)
        // ON_STOP arrives right after: the lifecycle already paused the player, which must not
        // overwrite the recorded intent with "paused".
        tracker.onBackgrounded(playWhenReady = false)

        assertTrue(tracker.onForegrounded())
    }

    @Test
    fun `the decision is handed back exactly once and later transitions are tracked again`() {
        val tracker = PlaybackResumeTracker()

        tracker.onBackgrounded(playWhenReady = true)
        assertTrue(tracker.onForegrounded())
        assertFalse(tracker.onForegrounded())

        tracker.onBackgrounded(playWhenReady = true)
        assertTrue(tracker.onForegrounded())
        assertFalse(tracker.onForegrounded())
    }
}
