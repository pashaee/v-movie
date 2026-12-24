package com.example.v_movie.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.v_movie.R
import com.example.v_movie.core.download.DownloadResult
import com.example.v_movie.core.download.MediaDownloader
import com.example.v_movie.core.ui.component.ErrorState
import com.example.v_movie.core.ui.component.FilterChipRow
import com.example.v_movie.core.ui.component.LoadingState
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.MediaMetadata
import com.example.v_movie.domain.model.toMetadata
import com.example.v_movie.ui.detail.components.DetailHeader
import com.example.v_movie.ui.detail.components.EpisodeRow
import com.example.v_movie.ui.detail.components.SectionTitle
import com.example.v_movie.ui.detail.components.SourcesSection
import com.example.v_movie.ui.navigation.PlayRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onNavigateHome: () -> Unit,
    onPlay: (PlayRequest) -> Unit,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val downloader = remember(context) { MediaDownloader(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val startedMessage = stringResource(R.string.download_started)
    val unsupportedMessage = stringResource(R.string.download_unsupported)
    val failedMessage = stringResource(R.string.download_failed)

    val onDownload: (String, String) -> Unit = { url, title ->
        val message = when (downloader.download(url, title)) {
            DownloadResult.STARTED -> startedMessage
            DownloadResult.UNSUPPORTED_URL -> unsupportedMessage
            DownloadResult.FAILED -> failedMessage
        }
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateHome) {
                        Icon(
                            painter = painterResource(R.drawable.ic_home),
                            contentDescription = stringResource(R.string.action_home),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val detail = state.detail
        when {
            state.isLoading -> LoadingState(Modifier.padding(innerPadding))

            detail == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.detail_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onNavigateHome) {
                        Text(text = stringResource(R.string.action_home))
                    }
                }
            }

            else -> DetailContent(
                detail = detail,
                state = state,
                onToggleFavorite = viewModel::onToggleFavorite,
                onSeasonSelected = viewModel::onSeasonSelected,
                onRetrySeasons = viewModel::onRetrySeasons,
                onPlay = onPlay,
                onDownload = onDownload,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun DetailContent(
    detail: MediaDetail,
    state: DetailUiState,
    onToggleFavorite: () -> Unit,
    onSeasonSelected: (Int) -> Unit,
    onRetrySeasons: () -> Unit,
    onPlay: (PlayRequest) -> Unit,
    onDownload: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Clean synopsis + header/cast fields extracted from the mixed API description.
    val metadata = remember(detail) { detail.toMetadata() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = DETAIL_MAX_CONTENT_WIDTH)
                .fillMaxWidth()
                .fillMaxHeight(),
        ) {
            item(key = "header") {
                DetailHeader(
                    detail = detail,
                    metadata = metadata,
                    isFavorite = state.isFavorite,
                    onToggleFavorite = onToggleFavorite,
                )
            }

            // Single synopsis section: only the clean story text (labels/headings removed).
            metadata.synopsis?.let { synopsis ->
                item(key = "description") {
                    Column {
                        SectionTitle(text = stringResource(R.string.detail_description))
                        Text(
                            text = synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }

            if (metadata.hasCastAndCrew) {
                item(key = "cast_crew") {
                    CastCrewSection(metadata = metadata)
                }
            }

            if (detail.isSeries) {
                item(key = "seasons_header") {
                    SectionTitle(text = stringResource(R.string.detail_seasons))
                }
                when {
                    state.isLoadingSeasons -> item(key = "seasons_loading") { SeasonsLoading() }

                    state.seasonsError -> item(key = "seasons_error") {
                        SeasonsError(onRetry = onRetrySeasons)
                    }

                    state.seasons.isNotEmpty() -> item(key = "seasons_chips") {
                        val seasons = state.seasons
                        FilterChipRow(
                            options = seasons,
                            selected = state.selectedSeason ?: seasons.first(),
                            label = { season -> season.title },
                            onSelect = { season -> onSeasonSelected(seasons.indexOf(season)) },
                        )
                    }
                }

                val episodes = state.selectedSeason?.episodes.orEmpty()
                if (episodes.isNotEmpty()) {
                    item(key = "episodes_header") {
                        SectionTitle(text = stringResource(R.string.detail_episodes))
                    }
                    items(items = episodes, key = { episode -> episode.id }) { episode ->
                        EpisodeRow(
                            episode = episode,
                            seriesId = detail.id,
                            seriesTitle = detail.title,
                            onPlay = onPlay,
                            onDownload = onDownload,
                        )
                    }
                }
            } else {
                item(key = "sources") {
                    SourcesSection(detail = detail, onPlay = onPlay, onDownload = onDownload)
                }
            }

            item(key = "bottom_space") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private val DETAIL_MAX_CONTENT_WIDTH = 900.dp

/**
 * "Cast & crew" block below the synopsis: director and starring names extracted from the
 * item metadata (rendered only when the API provided them).
 */
@Composable
private fun CastCrewSection(metadata: MediaMetadata) {
    Column {
        SectionTitle(text = stringResource(R.string.detail_cast))
        if (metadata.directors.isNotEmpty()) {
            CastCrewRow(
                label = stringResource(R.string.detail_director),
                names = metadata.directors.joinToString(separator = NAME_SEPARATOR),
            )
        }
        if (metadata.cast.isNotEmpty()) {
            CastCrewRow(
                label = stringResource(R.string.detail_stars),
                names = metadata.cast.joinToString(separator = NAME_SEPARATOR),
            )
        }
    }
}

@Composable
private fun CastCrewRow(label: String, names: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = names,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
    }
}

private const val NAME_SEPARATOR = "، "

@Composable
private fun SeasonsLoading() {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.detail_loading_seasons),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun SeasonsError(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.detail_seasons_error),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.action_retry))
        }
    }
}

