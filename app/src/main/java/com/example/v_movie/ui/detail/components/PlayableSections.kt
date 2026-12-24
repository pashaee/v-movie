package com.example.v_movie.ui.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.core.ui.component.PlayActionButton
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Episode
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.WatchProgress
import com.example.v_movie.ui.navigation.PlayRequest

private val DOWNLOAD_BUTTON_WIDTH = 96.dp

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    )
}

/**
 * Quality/source rows of a movie: each row has a Play button and a Download button
 * side by side (both focusable for Android TV D-Pad navigation).
 */
@Composable
fun SourcesSection(
    detail: MediaDetail,
    onPlay: (PlayRequest) -> Unit,
    onDownload: (url: String, title: String) -> Unit,
) {
    SectionTitle(text = stringResource(R.string.detail_sources))
    val sources = detail.playableSources
    if (sources.isEmpty()) {
        Text(
            text = stringResource(R.string.detail_no_sources),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        return
    }

    val fallbackLabel = stringResource(R.string.action_play)
    val downloadLabel = stringResource(R.string.action_download)
    Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sources.forEach { source ->
            val qualityLabel = source.label.ifBlank { fallbackLabel }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayActionButton(
                    label = qualityLabel,
                    onClick = {
                        onPlay(
                            PlayRequest(
                                url = source.url,
                                title = detail.title,
                                contentKey = WatchProgress.movieKey(detail.id),
                                type = detail.type,
                                mediaId = detail.id,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                PlayActionButton(
                    label = downloadLabel,
                    onClick = {
                        onDownload(source.url, "${detail.title} - $qualityLabel")
                    },
                    modifier = Modifier.width(DOWNLOAD_BUTTON_WIDTH),
                )
            }
        }
    }
}

@Composable
fun EpisodeRow(
    episode: Episode,
    seriesId: Int,
    seriesTitle: String,
    onPlay: (PlayRequest) -> Unit,
    onDownload: (url: String, title: String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = episode.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        val playLabel = stringResource(R.string.action_play)
        val downloadLabel = stringResource(R.string.action_download)
        val episodeTitle = "$seriesTitle - ${episode.title}"
        PlayActionButton(
            label = playLabel,
            enabled = !episode.streamUrl.isNullOrBlank(),
            onClick = {
                val url = episode.streamUrl ?: return@PlayActionButton
                onPlay(
                    PlayRequest(
                        url = url,
                        title = episodeTitle,
                        contentKey = WatchProgress.episodeKey(episode.id),
                        type = CatalogType.SERIES,
                        mediaId = seriesId,
                        episodeId = episode.id,
                        episodeTitle = episode.title,
                    ),
                )
            },
        )
        Spacer(Modifier.width(6.dp))
        PlayActionButton(
            label = downloadLabel,
            enabled = !episode.streamUrl.isNullOrBlank(),
            onClick = {
                val url = episode.streamUrl ?: return@PlayActionButton
                onDownload(url, episodeTitle)
            },
        )
    }
}
