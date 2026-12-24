package com.example.v_movie.ui.detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.device.LocalDeviceType
import com.example.v_movie.core.ui.component.RemoteImage
import com.example.v_movie.domain.model.AgeRatingFormatter
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.MediaMetadata
import java.util.Locale

private const val POSTER_WIDTH_PHONE_DP = 110
private const val POSTER_WIDTH_LARGE_DP = 140
private const val POSTER_ASPECT_RATIO = 2f / 3f
private const val META_SEPARATOR = " • "
private const val GENRE_SEPARATOR = " • "

/**
 * Top card of the detail screen. The poster stays on its side of the row (mirrored
 * automatically for RTL) and the column next to it shows, in order:
 * 1) original (English) name, 2) Persian name, 3) IMDb - year - country,
 * 4) genres - age rating, then the favorite button right below.
 */
@Composable
fun DetailHeader(
    detail: MediaDetail,
    metadata: MediaMetadata,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
    ) {
        Poster(detail)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = metadata.originalTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            metadata.persianTitle?.let { persianTitle ->
                Text(
                    text = persianTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            ratingLine(detail, metadata)?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            genreLine(detail, metadata)?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            FavoriteButton(isFavorite = isFavorite, onToggleFavorite = onToggleFavorite)
        }
    }
}

@Composable
private fun Poster(detail: MediaDetail) {
    val posterWidth = when (LocalDeviceType.current) {
        DeviceType.PHONE -> POSTER_WIDTH_PHONE_DP
        DeviceType.TABLET, DeviceType.TV -> POSTER_WIDTH_LARGE_DP
    }
    Box(
        modifier = Modifier
            .width(posterWidth.dp)
            .aspectRatio(POSTER_ASPECT_RATIO)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        RemoteImage(
            url = detail.posterUrl,
            contentDescription = stringResource(R.string.poster_description, detail.title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            fallback = {
                Text(
                    text = detail.title.trim().take(1),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
) {
    if (isFavorite) {
        OutlinedButton(onClick = onToggleFavorite) {
            Text(text = stringResource(R.string.action_remove_favorite))
        }
    } else {
        Button(onClick = onToggleFavorite) {
            Text(text = stringResource(R.string.action_add_favorite))
        }
    }
}

/** IMDb rating - release year - producing country. */
@Composable
private fun ratingLine(detail: MediaDetail, metadata: MediaMetadata): String? {
    val imdb = detail.imdb?.let { score ->
        stringResource(R.string.badge_imdb, String.format(Locale.US, "%.1f", score))
    }
    val country = metadata.country?.takeIf { it.isNotBlank() }
    return joinMeta(listOf(imdb, detail.year?.toString(), country))
}

/** Genres - abbreviated age rating (e.g. PG-13, +18, TV-MA). */
@Composable
private fun genreLine(detail: MediaDetail, metadata: MediaMetadata): String? {
    val genres = detail.genres
        .filter { it.isNotBlank() }
        .joinToString(separator = GENRE_SEPARATOR)
        .takeIf { it.isNotEmpty() }
    val ageRating = AgeRatingFormatter.format(metadata.ageRating)
    return joinMeta(listOf(genres, ageRating))
}

private fun joinMeta(parts: List<String?>): String? = parts
    .filterNot { it.isNullOrBlank() }
    .takeIf { it.isNotEmpty() }
    ?.joinToString(separator = META_SEPARATOR)
