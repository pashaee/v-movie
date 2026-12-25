package com.example.v_movie.ui.player

import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.v_movie.R
import com.example.v_movie.core.di.AppNetworkEntryPoint
import com.example.v_movie.player.PlayerFactory
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val PROGRESS_SAVE_INTERVAL_MS = 5_000L
private const val RESUME_MIN_POSITION_MS = 3_000L

/** Max automatic recoveries from BEHIND_LIVE_WINDOW in a row (prevents an endless loop). */
private const val MAX_LIVE_WINDOW_RECOVERIES = 3

/** While the settings panel is open the Media3 controller must not auto-hide. */
private const val KEEP_CONTROLLER_VISIBLE_MS = 0

/** Default Media3 controller auto-hide timeout (restored when the panel closes). */
private const val CONTROLLER_AUTO_HIDE_TIMEOUT_MS = 5_000

/**
 * Media3 player: plays the selected source/episode/channel, resumes from the last saved
 * position (VOD only), stores progress and locks to landscape.
 *
 * Brightness and subtitle controls are not pinned to the video; they live behind the gear
 * button of the player overlay (shown when the user taps the screen, hidden on the Media3
 * controller timeout or on the next tap), so nothing disturbs the movie itself.
 */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    onHome: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val url = viewModel.url
    // Playback goes through the app stream client: in-app DNS cache (1.1.1.1 -> 8.8.8.8 ->
    // system) plus one light GET retry, and never the API failover interceptor.
    val streamClient = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AppNetworkEntryPoint::class.java,
        ).streamHttpClient()
    }
    val player = remember(url, viewModel.isLive, streamClient) {
        PlayerFactory.create(context, url, viewModel.isLive, streamClient)
    }
    // A player that could not even load its media item (e.g. unsupported manifest type) starts
    // directly in the error state instead of showing a black screen.
    var hasError by remember(player) {
        mutableStateOf(!url.isNullOrBlank() && player.mediaItemCount == 0)
    }
    var availableTracks by remember(player) { mutableStateOf(player.currentTracks) }

    // Control overlay state (mirrors the Media3 controller visibility) and the settings panel.
    var controlsVisible by remember(player) { mutableStateOf(false) }
    var settingsOpen by remember(player) { mutableStateOf(false) }

    // Remembers whether the user was watching when the app went to the background.
    val resumeTracker = remember(player) { PlaybackResumeTracker() }

    // Landscape lock while in the player (movies, series and live TV).
    LockLandscapeEffect()

    // Hide the system bars while playing (swipe from the edge shows them transiently).
    ImmersiveModeEffect()

    // Brightness control (absolute window brightness, restored on exit).
    val activity = remember(context) { context.findActivity() }
    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness ?: -1f
    }
    var brightness by remember(activity) {
        mutableFloatStateOf(PlayerControlRules.initialBrightness(originalBrightness))
    }
    var brightnessChanged by remember(activity) { mutableStateOf(false) }
    DisposableEffect(activity) {
        onDispose {
            if (brightnessChanged) restoreWindowBrightness(activity, originalBrightness)
        }
    }

    val subtitleSize = viewModel.subtitleSize
    val subtitleSelection = viewModel.subtitleSelection
    val subtitleOptions = remember(availableTracks) { availableTracks.subtitleOptions() }

    val playerView = remember(player) {
        PlayerView(context).apply {
            useController = true
            this.player = player
        }
    }

    val closeSettings: () -> Unit = {
        settingsOpen = false
        playerView.hideController()
    }

    BackHandler {
        when {
            settingsOpen -> closeSettings()
            controlsVisible -> playerView.hideController()
            else -> onBack()
        }
    }

    // Keep the screen awake only while the video is really playing (not paused/idle/ended).
    DisposableEffect(player, playerView) {
        val syncKeepScreenOn = {
            playerView.keepScreenOn = PlayerControlRules.shouldKeepScreenOn(
                playWhenReady = player.playWhenReady,
                state = player.playbackState,
            )
        }
        val keepScreenOnListener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                syncKeepScreenOn()
            }
        }
        syncKeepScreenOn()
        player.addListener(keepScreenOnListener)
        onDispose {
            player.removeListener(keepScreenOnListener)
            playerView.keepScreenOn = false
        }
    }

    DisposableEffect(playerView) {
        val listener = PlayerView.ControllerVisibilityListener { visibility ->
            controlsVisible = visibility == View.VISIBLE
            if (visibility != View.VISIBLE) settingsOpen = false
        }
        playerView.setControllerVisibilityListener(listener)
        onDispose {
            playerView.setControllerVisibilityListener(
                null as PlayerView.ControllerVisibilityListener?,
            )
            playerView.player = null
        }
    }

    // Keep the controller (and the gear button) on screen while the settings panel is open and
    // restore the default auto-hide timeout once it closes.
    LaunchedEffect(playerView, settingsOpen) {
        playerView.controllerShowTimeoutMs = if (settingsOpen) {
            KEEP_CONTROLLER_VISIBLE_MS
        } else {
            CONTROLLER_AUTO_HIDE_TIMEOUT_MS
        }
        if (settingsOpen) playerView.showController()
    }

    // Subtitle track selection (Media3 TrackSelectionParameters / C.TRACK_TYPE_TEXT).
    LaunchedEffect(player, subtitleSelection) {
        applySubtitleSelection(player, subtitleSelection)
    }

    // Bumped when retry had to rebuild the media item, so the resume position is applied again.
    var reloadCount by remember(player) { mutableIntStateOf(0) }

    LaunchedEffect(player, reloadCount) {
        if (!url.isNullOrBlank() && !viewModel.isLive) {
            val resumeMs = viewModel.loadResumePosition()
            if (resumeMs > RESUME_MIN_POSITION_MS) player.seekTo(resumeMs)
        }
    }

    LaunchedEffect(player) {
        while (isActive) {
            delay(PROGRESS_SAVE_INTERVAL_MS)
            if (!viewModel.isLive) saveProgress(viewModel, player)
        }
    }

    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    // Only resume a playback the user did not pause explicitly before leaving.
                    if (!url.isNullOrBlank() && resumeTracker.onForegrounded()) player.play()
                }

                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    // Record the user's intent before the lifecycle pauses the player.
                    resumeTracker.onBackgrounded(
                        playWhenReady = player.playWhenReady &&
                            player.playbackState != Player.STATE_ENDED,
                    )
                    player.pause()
                    saveProgress(viewModel, player)
                }

                else -> Unit
            }
        }
        // Consecutive "behind live window" recoveries; reset by a successful playback.
        var liveWindowRecoveries = 0
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW &&
                    liveWindowRecoveries < MAX_LIVE_WINDOW_RECOVERIES
                ) {
                    // The live window moved past the playback position: rejoin the live edge.
                    liveWindowRecoveries++
                    player.seekToDefaultPosition()
                    player.prepare()
                } else {
                    hasError = true
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) liveWindowRecoveries = 0
            }

            override fun onTracksChanged(tracks: Tracks) {
                availableTracks = tracks
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        player.addListener(listener)

        onDispose {
            saveProgress(viewModel, player)
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            url.isNullOrBlank() -> CenteredMessage(text = stringResource(R.string.player_no_url))

            hasError -> PlaybackError(
                onRetry = {
                    when (PlayerControlRules.retryAction(player.mediaItemCount, url)) {
                        RetryAction.PREPARE -> {
                            hasError = false
                            player.prepare()
                            player.play()
                        }

                        // A new failure keeps the error state, so retry stays available.
                        RetryAction.RELOAD -> if (PlayerFactory.load(player, url.orEmpty())) {
                            hasError = false
                            reloadCount++
                        }

                        RetryAction.NONE -> Unit
                    }
                },
            )

            else -> AndroidView(
                // The same PlayerView comes back after the error state: detach it from the
                // previous holder first.
                factory = {
                    playerView.also { (it.parent as? ViewGroup)?.removeView(it) }
                },
                update = { view ->
                    // Keeps the transparent/outline style and the chosen size in sync.
                    view.subtitleView?.applyAppStyle(subtitleSize)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Focusable only while the Media3 controller is on screen, so a D-Pad centre press
            // can never leave the player by accident while the controls are hidden. Touch taps
            // keep working at any time.
            IconButton(
                onClick = onHome,
                modifier = Modifier.focusProperties { canFocus = controlsVisible || settingsOpen },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_home),
                    contentDescription = stringResource(R.string.action_home),
                    tint = Color.White,
                )
            }
            if (viewModel.title.isNotBlank()) {
                Text(
                    text = viewModel.title,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (viewModel.isLive) {
                Text(
                    text = stringResource(R.string.player_live),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }

        // Overlay controls: only while the player controller is visible (tap / D-Pad show it,
        // the controller timeout or another tap hides it again).
        if (controlsVisible && !url.isNullOrBlank() && !hasError) {
            PlayerSettingsButton(
                onClick = { settingsOpen = !settingsOpen },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }

        if (settingsOpen && controlsVisible) {
            PlayerSettingsPanel(
                brightness = brightness,
                subtitleSize = subtitleSize,
                subtitleSelection = subtitleSelection,
                subtitleOptions = subtitleOptions,
                onBrightnessDecrease = {
                    brightness = PlayerControlRules.stepBrightness(
                        brightness,
                        -PlayerControlRules.BRIGHTNESS_STEP,
                    )
                    brightnessChanged = true
                    setWindowBrightness(activity, brightness)
                },
                onBrightnessIncrease = {
                    brightness = PlayerControlRules.stepBrightness(
                        brightness,
                        PlayerControlRules.BRIGHTNESS_STEP,
                    )
                    brightnessChanged = true
                    setWindowBrightness(activity, brightness)
                },
                onSubtitleSizeSelected = viewModel::onSubtitleSizeSelected,
                onSubtitleSelected = viewModel::onSubtitleSelected,
                onClose = closeSettings,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, end = 8.dp),
            )
        }
    }
}

private fun saveProgress(viewModel: PlayerViewModel, player: ExoPlayer) {
    // Without a media item the position is not real and would overwrite the saved progress.
    if (player.mediaItemCount == 0) return
    val positionMs = player.currentPosition
    if (positionMs <= 0L) return
    val durationMs = player.duration.coerceAtLeast(0L)
    viewModel.saveProgress(positionMs, durationMs)
}

@Composable
private fun PlaybackError(onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.player_error),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onRetry) {
                Text(text = stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun CenteredMessage(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

