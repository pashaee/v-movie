package com.example.v_movie.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.WatchProgress
import com.example.v_movie.domain.usecase.WatchProgressUseCases
import com.example.v_movie.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Owns playback-related persistence (restores the last position and stores new progress) and
 * the in-player settings chosen in the settings panel (subtitle size and subtitle track), so
 * they survive recomposition and configuration changes.
 */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val watchProgress: WatchProgressUseCases,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val url: String? = savedStateHandle.get<String>(Routes.ARG_URL)
    val title: String = savedStateHandle.get<String>(Routes.ARG_TITLE).orEmpty()
    val isLive: Boolean = savedStateHandle.get<String>(Routes.ARG_LIVE) == "true"

    /** Subtitle text size preset applied to the Media3 SubtitleView. */
    var subtitleSize by mutableStateOf(SubtitleSize.MEDIUM)
        private set

    /** Subtitle track choice (automatic, off or one explicit text track). */
    var subtitleSelection by mutableStateOf<SubtitleTrackSelection>(SubtitleTrackSelection.Automatic)
        private set

    private val contentKey: String = savedStateHandle.get<String>(Routes.ARG_KEY).orEmpty()
    private val mediaId: Int = savedStateHandle.get<Int>(Routes.ARG_MEDIA_ID) ?: NO_ID
    private val type: CatalogType = CatalogType.fromApi(savedStateHandle.get<String>(Routes.ARG_TYPE))
    private val episodeId: Int? = savedStateHandle.get<Int>(Routes.ARG_EPISODE_ID)
        ?.takeIf { it != NO_ID }
    private val episodeTitle: String? = savedStateHandle.get<String>(Routes.ARG_EPISODE_TITLE)
        ?.takeIf { it.isNotBlank() }

    fun onSubtitleSizeSelected(size: SubtitleSize) {
        subtitleSize = size
    }

    fun onSubtitleSelected(selection: SubtitleTrackSelection) {
        subtitleSelection = selection
    }

    suspend fun loadResumePosition(): Long {
        if (isLive || contentKey.isBlank()) return 0L
        val saved = watchProgress.load(contentKey) ?: return 0L
        // A (nearly) finished video restarts from the beginning instead of its last seconds.
        return PlayerControlRules.resumePosition(saved.positionMs, saved.durationMs)
    }

    fun saveProgress(positionMs: Long, durationMs: Long) {
        val streamUrl = url
        // Live channels have no meaningful position/duration, so they are never stored.
        if (isLive || contentKey.isBlank() || streamUrl.isNullOrBlank() || positionMs <= 0L) return
        viewModelScope.launch {
            watchProgress.save(
                WatchProgress(
                    contentKey = contentKey,
                    mediaId = mediaId,
                    type = type,
                    title = title,
                    streamUrl = streamUrl,
                    episodeId = episodeId,
                    episodeTitle = episodeTitle,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    updatedAt = 0L,
                ),
            )
        }
    }

    private companion object {
        const val NO_ID = -1
    }
}
