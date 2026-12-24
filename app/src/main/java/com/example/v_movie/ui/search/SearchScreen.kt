package com.example.v_movie.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.v_movie.core.ui.component.ErrorState
import com.example.v_movie.core.ui.component.LoadingState
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.ui.home.MovieCard
import com.example.v_movie.ui.navigation.RefreshController

private const val GRID_SPACING_DP = 12

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenDetail: (CatalogType, Int) -> Unit,
    onOpenDrawer: () -> Unit,
    refreshController: RefreshController,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cellSize = cellSizeFor(rememberDeviceType())
    var refreshRequested by remember { mutableStateOf(false) }

    // Drawer "Refresh" entry re-runs the current search (if any) and reports completion once the
    // search really finished, so the root snackbar never confirms a search that did not run.
    val refreshCount by refreshController.requests.collectAsStateWithLifecycle()
    LaunchedEffect(refreshCount) {
        if (refreshController.consumePending() != null) {
            if (state.query.isBlank()) {
                // Nothing to reload (no query typed yet): finish the drawer refresh right away.
                refreshController.notifyRefreshCompleted()
            } else {
                refreshRequested = true
                viewModel.onRetry()
            }
        }
    }
    LaunchedEffect(state.isLoading, refreshRequested) {
        if (refreshRequested && !state.isLoading) {
            refreshRequested = false
            refreshController.notifyRefreshCompleted()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.search_title)) },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(
                            painter = painterResource(R.drawable.ic_menu),
                            contentDescription = stringResource(R.string.menu_open),
                        )
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                singleLine = true,
                placeholder = { Text(text = stringResource(R.string.search_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> LoadingState()

                    state.error -> ErrorState(onRetry = viewModel::onRetry)

                    state.results.isNotEmpty() -> SearchResults(
                        movies = state.results,
                        cellSize = cellSize,
                        onOpenDetail = onOpenDetail,
                    )

                    state.hasSearched -> Message(text = stringResource(R.string.search_empty))

                    state.isIdle -> Message(text = stringResource(R.string.search_idle))
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    movies: List<Movie>,
    cellSize: Dp,
    onOpenDetail: (CatalogType, Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = cellSize),
        contentPadding = PaddingValues(GRID_SPACING_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
        verticalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(items = movies, key = { movie -> "${movie.type.apiValue}_${movie.id}" }) { movie ->
            MovieCard(
                movie = movie,
                onClick = { onOpenDetail(movie.type, movie.id) },
            )
        }
    }
}

@Composable
private fun Message(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun cellSizeFor(deviceType: DeviceType): Dp = when (deviceType) {
    DeviceType.PHONE -> 120.dp
    DeviceType.TABLET -> 150.dp
    DeviceType.TV -> 160.dp
}
