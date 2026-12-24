package com.example.v_movie.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.core.device.LocalDeviceType
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.HOME_ROW_LIMIT
import com.example.v_movie.domain.model.HomeRowKind
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.ui.home.HomeRowSpec
import com.example.v_movie.ui.home.MovieCard

private const val ROW_HORIZONTAL_PADDING_DP = 12
private const val ROW_SPACING_DP = 8

/**
 * Horizontal home row: title + "More >" that opens the full category page, and at most
 * [HOME_ROW_LIMIT] cards (the rest is reachable through "More >"). Card width comes from
 * [HomeRowSpec] so tablets/TV show more, smaller posters per row.
 */
@Composable
fun HomeRowSection(
    kind: HomeRowKind,
    movies: List<Movie>,
    onOpenDetail: (CatalogType, Int) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = movies.take(HOME_ROW_LIMIT)
    if (visible.isEmpty()) return
    val rowCardWidth = HomeRowSpec.forDevice(LocalDeviceType.current).cardWidthDp

    Column(modifier = modifier.padding(top = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ROW_HORIZONTAL_PADDING_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(kind.titleRes),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onMoreClick) {
                Text(text = stringResource(R.string.action_more))
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = ROW_HORIZONTAL_PADDING_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(ROW_SPACING_DP.dp),
        ) {
            items(
                items = visible,
                key = { movie -> "${movie.type.apiValue}_${movie.id}" },
            ) { movie ->
                MovieCard(
                    movie = movie,
                    onClick = { onOpenDetail(movie.type, movie.id) },
                    modifier = Modifier.width(rowCardWidth.dp),
                )
            }
        }
    }
}

internal val HomeRowKind.titleRes: Int
    get() = when (this) {
        HomeRowKind.YEAR_2026 -> R.string.home_row_year_2026
        HomeRowKind.LATEST_MOVIES -> R.string.home_row_latest_movies
        HomeRowKind.LATEST_SERIES -> R.string.home_row_latest_series
        HomeRowKind.ANIMATION -> R.string.home_row_animation
    }
