package com.example.v_movie.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleTrackRulesTest {

    @Test
    fun `option ids round trip through the selection model`() {
        val track = SubtitleTrackSelection.Track(groupIndex = 2, trackIndex = 1)
        val id = SubtitleTrackRules.optionId(track)

        assertEquals("track:2:1", id)
        assertEquals(track, SubtitleTrackRules.selectionOf(id))
        assertEquals(SubtitleTrackSelection.Automatic, SubtitleTrackRules.selectionOf(SubtitleTrackRules.AUTO_ID))
        assertEquals(SubtitleTrackSelection.Off, SubtitleTrackRules.selectionOf(SubtitleTrackRules.OFF_ID))
    }

    @Test
    fun `selected option id follows the current selection`() {
        assertEquals("auto", SubtitleTrackRules.optionId(SubtitleTrackSelection.Automatic))
        assertEquals("off", SubtitleTrackRules.optionId(SubtitleTrackSelection.Off))
        assertEquals(
            "track:4:0",
            SubtitleTrackRules.optionId(SubtitleTrackSelection.Track(groupIndex = 4, trackIndex = 0)),
        )
    }

    @Test
    fun `only off disables the media3 text tracks`() {
        assertTrue(SubtitleTrackRules.textTracksDisabled(SubtitleTrackSelection.Off))
        assertFalse(SubtitleTrackRules.textTracksDisabled(SubtitleTrackSelection.Automatic))
        assertFalse(
            SubtitleTrackRules.textTracksDisabled(SubtitleTrackSelection.Track(groupIndex = 1, trackIndex = 0)),
        )
    }

    @Test
    fun `missing track group falls back to automatic`() {
        val selection = SubtitleTrackSelection.Track(groupIndex = 3, trackIndex = 0)

        assertEquals(selection, SubtitleTrackRules.resolve(selection, setOf(1, 3)))
        assertEquals(SubtitleTrackRules.resolve(selection, setOf(1, 2)), SubtitleTrackSelection.Automatic)
        assertEquals(
            SubtitleTrackSelection.Off,
            SubtitleTrackRules.resolve(SubtitleTrackSelection.Off, emptySet()),
        )
        assertEquals(
            SubtitleTrackSelection.Automatic,
            SubtitleTrackRules.resolve(SubtitleTrackSelection.Automatic, emptySet()),
        )
    }

    @Test
    fun `malformed option ids are ignored`() {
        assertNull(SubtitleTrackRules.selectionOf("track:abc:0"))
        assertNull(SubtitleTrackRules.selectionOf("track:1"))
        assertNull(SubtitleTrackRules.selectionOf("unknown"))
        assertNull(SubtitleTrackRules.selectionOf("track:-1:0"))
    }

    @Test
    fun `track option exposes its id and selection`() {
        val option = SubtitleTrackOption(groupIndex = 5, trackIndex = 2, label = "Persian")

        assertEquals("track:5:2", option.id)
        assertEquals(SubtitleTrackSelection.Track(5, 2), option.selection)
    }
}
