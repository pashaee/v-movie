package com.example.v_movie.ui.player

/**
 * Ids and resolution rules of the subtitle section of the player settings panel.
 * Pure Kotlin so the selected-track state can be unit tested without Media3.
 */
object SubtitleTrackRules {

    const val AUTO_ID = "auto"
    const val OFF_ID = "off"
    private const val TRACK_PREFIX = "track"
    private const val ID_SEPARATOR = ':'

    fun optionId(groupIndex: Int, trackIndex: Int): String =
        "$TRACK_PREFIX$ID_SEPARATOR$groupIndex$ID_SEPARATOR$trackIndex"

    /** Id of the option that must be highlighted for the current [selection]. */
    fun optionId(selection: SubtitleTrackSelection): String = when (selection) {
        SubtitleTrackSelection.Automatic -> AUTO_ID
        SubtitleTrackSelection.Off -> OFF_ID
        is SubtitleTrackSelection.Track -> optionId(selection.groupIndex, selection.trackIndex)
    }

    /** Resolves a panel option id back to the track selection it represents. */
    fun selectionOf(optionId: String): SubtitleTrackSelection? = when (optionId) {
        AUTO_ID -> SubtitleTrackSelection.Automatic
        OFF_ID -> SubtitleTrackSelection.Off
        else -> parseTrackId(optionId)
    }

    /**
     * Falls back to [SubtitleTrackSelection.Automatic] when the chosen group no longer exists
     * (e.g. after a stream switch or a new set of tracks was reported by the player).
     */
    fun resolve(
        selection: SubtitleTrackSelection,
        availableGroupIndexes: Set<Int>,
    ): SubtitleTrackSelection = when (selection) {
        is SubtitleTrackSelection.Track ->
            if (selection.groupIndex in availableGroupIndexes) {
                selection
            } else {
                SubtitleTrackSelection.Automatic
            }

        SubtitleTrackSelection.Automatic, SubtitleTrackSelection.Off -> selection
    }

    /** Text tracks must be disabled in Media3 only for [SubtitleTrackSelection.Off]. */
    fun textTracksDisabled(selection: SubtitleTrackSelection): Boolean =
        selection is SubtitleTrackSelection.Off

    private fun parseTrackId(optionId: String): SubtitleTrackSelection.Track? {
        val parts = optionId.split(ID_SEPARATOR)
        if (parts.size != 3 || parts[0] != TRACK_PREFIX) return null
        val groupIndex = parts[1].toIntOrNull() ?: return null
        val trackIndex = parts[2].toIntOrNull() ?: return null
        if (groupIndex < 0 || trackIndex < 0) return null
        return SubtitleTrackSelection.Track(groupIndex, trackIndex)
    }
}
