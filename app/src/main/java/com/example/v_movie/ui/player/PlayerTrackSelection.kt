package com.example.v_movie.ui.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi

/**
 * Media3 glue of the subtitle section: turns the text tracks reported by the player into
 * panel options and applies the chosen [SubtitleTrackSelection] to the player.
 */
@OptIn(UnstableApi::class)
fun Tracks.subtitleOptions(): List<SubtitleTrackOption> {
    val options = ArrayList<SubtitleTrackOption>()
    groups.forEachIndexed { groupIndex, group ->
        if (group.type != C.TRACK_TYPE_TEXT) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            val format = group.getTrackFormat(trackIndex)
            val label = format.label?.takeIf { it.isNotBlank() }
                ?: format.language?.takeIf { it.isNotBlank() }
                ?: format.id.orEmpty()
            options += SubtitleTrackOption(
                groupIndex = groupIndex,
                trackIndex = trackIndex,
                label = label,
            )
        }
    }
    return options
}

/** Applies the selected subtitle option (specific track, automatic or off) to [player]. */
@OptIn(UnstableApi::class)
fun applySubtitleSelection(player: Player, selection: SubtitleTrackSelection) {
    val groups = player.currentTracks.groups
    val textGroupIndexes = groups.indices.filter { groups[it].type == C.TRACK_TYPE_TEXT }.toSet()
    val resolved = SubtitleTrackRules.resolve(selection, textGroupIndexes)
    val builder = player.trackSelectionParameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
    when (resolved) {
        SubtitleTrackSelection.Off -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)

        SubtitleTrackSelection.Automatic -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)

        is SubtitleTrackSelection.Track -> {
            val group = groups.getOrNull(resolved.groupIndex) ?: return
            val trackIndex = resolved.trackIndex.coerceIn(0, (group.length - 1).coerceAtLeast(0))
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .addOverride(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
        }
    }
    player.trackSelectionParameters = builder.build()
}
