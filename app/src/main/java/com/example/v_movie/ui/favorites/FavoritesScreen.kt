package com.example.v_movie.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.v_movie.R
import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.device.rememberDeviceType
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.ui.home.MovieCard

private const val GRID_SPACING_DP = 12

/**
 * Light favorites page reachable from the side drawer (heart entry).
 * The list is read straight from Room via [FavoritesViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onOpenDetail: (CatalogType, Int) -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val cellSize = cellSizeFor(rememberDeviceType())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.section_favorites)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_home),
                            contentDescription = stringResource(R.string.action_home),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (favorites.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.favorites_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = cellSize),
                    contentPadding = PaddingValues(GRID_SPACING_DP.dp),
                    horizontalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
                    verticalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = favorites,
                        key = { favorite -> favorite.mediaKey },
                    ) { favorite ->
                        MovieCard(
                            movie = favorite.toMovie(),
                            onClick = { onOpenDetail(favorite.type, favorite.id) },
                        )
                    }
                }
            }
        }
    }
}

private fun FavoriteMedia.toMovie(): Movie = Movie(
    id = id,
    title = title,
    posterUrl = posterUrl,
    coverUrl = null,
    year = year,
    imdb = imdb,
    genres = emptyList(),
    streamUrl = null,
    type = type,
)

private fun cellSizeFor(deviceType: DeviceType): Dp = when (deviceType) {
    DeviceType.PHONE -> 120.dp
    DeviceType.TABLET -> 150.dp
    DeviceType.TV -> 160.dp
}
