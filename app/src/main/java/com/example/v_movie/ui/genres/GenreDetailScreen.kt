package com.example.v_movie.ui.genres

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.v_movie.R
import com.example.v_movie.core.device.rememberDeviceType
import com.example.v_movie.core.ui.component.ErrorState
import com.example.v_movie.core.ui.component.LoadingState
import com.example.v_movie.core.ui.component.PlayActionButton
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.GenrePageRules
import com.example.v_movie.domain.model.GenreSortOption
import com.example.v_movie.ui.category.CategoryGridSpec
import com.example.v_movie.ui.home.MovieCard
import com.example.v_movie.ui.home.components.CacheBadge
import com.example.v_movie.ui.home.components.GridFooter
import com.example.v_movie.ui.navigation.RefreshController

private const val LOAD_MORE_THRESHOLD = 6
private const val FOOTER_KEY = "genre_footer"

/**
 * One genre of the categories page: every movie/series of the genre in a three-column grid,
 * newest release first by default, with the two top dropdowns (content type + sort).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreDetailScreen(
    onBack: () -> Unit,
    onOpenDetail: (CatalogType, Int) -> Unit,
    refreshController: RefreshController,
    viewModel: GenreDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deviceType = rememberDeviceType()
    val gridSpec = remember(deviceType) { CategoryGridSpec.forDevice(deviceType) }
    val gridState = rememberLazyGridState()
    var refreshRequested by remember { mutableStateOf(false) }

    // Drawer "Refresh" entry: reload the genre list and report completion to the root snackbar.
    val refreshCount by refreshController.requests.collectAsStateWithLifecycle()
    LaunchedEffect(refreshCount) {
        if (refreshController.consumePending() != null) {
            refreshRequested = true
            viewModel.onRetry()
        }
    }
    LaunchedEffect(state.isLoading, refreshRequested) {
        if (refreshRequested && !state.isLoading) {
            refreshRequested = false
            refreshController.notifyRefreshCompleted()
        }
    }

    val title = viewModel.genreName.ifBlank { stringResource(R.string.genres_title) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            GenreFilterBar(
                state = state,
                onTypeSelected = viewModel::onTypeSelected,
                onSortSelected = viewModel::onSortSelected,
            )
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> LoadingState()

                    state.error -> ErrorState(onRetry = viewModel::onRetry)

                    state.movies.isEmpty() -> GenreEmptyMessage()

                    else -> GenreMovieGrid(
                        state = state,
                        gridState = gridState,
                        gridSpec = gridSpec,
                        onOpenDetail = onOpenDetail,
                        onRetryAppend = viewModel::onRetryAppend,
                    )
                }
            }
        }
    }

    GenreLoadMoreEffect(
        gridState = gridState,
        itemCount = state.movies.size,
        isAppending = state.isAppending,
        onLoadMore = viewModel::onLoadMore,
    )
}

/** Top dropdowns: content type (movies / series) and sort (newest release year / IMDb). */
@Composable
private fun GenreFilterBar(
    state: GenreDetailUiState,
    onTypeSelected: (CatalogType) -> Unit,
    onSortSelected: (GenreSortOption) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GenreFilterMenu(
            options = GenrePageRules.TYPE_OPTIONS,
            selected = state.filters.type,
            label = { type -> catalogTypeLabel(type) },
            onSelect = onTypeSelected,
        )
        GenreFilterMenu(
            options = GenrePageRules.SORT_OPTIONS,
            selected = state.filters.sort,
            label = { sort -> genreSortLabel(sort) },
            onSelect = onSortSelected,
        )
    }
}

/**
 * Dropdown selector styled like the "Available qualities" buttons of the detail screen.
 * Opening the menu moves D-Pad focus to the first item so remote navigation keeps working.
 */
@Composable
private fun <T> GenreFilterMenu(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val firstItemFocus = remember { FocusRequester() }
    Box {
        PlayActionButton(
            label = stringResource(R.string.dropdown_label, label(selected)),
            onClick = { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(text = label(option)) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    modifier = if (index == 0) {
                        Modifier.focusRequester(firstItemFocus)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
    LaunchedEffect(expanded) {
        if (expanded) {
            withFrameNanos { }
            runCatching { firstItemFocus.requestFocus() }
        }
    }
}

@Composable
private fun catalogTypeLabel(type: CatalogType): String = stringResource(
    when (type) {
        CatalogType.MOVIE -> R.string.tab_movies
        CatalogType.SERIES -> R.string.tab_series
    },
)

@Composable
private fun genreSortLabel(sort: GenreSortOption): String = stringResource(
    when (sort) {
        GenreSortOption.NEWEST -> R.string.sort_newest
        GenreSortOption.IMDB -> R.string.sort_imdb
    },
)

@Composable
private fun GenreMovieGrid(
    state: GenreDetailUiState,
    gridState: LazyGridState,
    gridSpec: CategoryGridSpec,
    onOpenDetail: (CatalogType, Int) -> Unit,
    onRetryAppend: () -> Unit,
) {
    val spacing = gridSpec.spacingDp.dp
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.fromCache) {
            CacheBadge(Modifier.align(Alignment.TopStart))
        }
        val gridModifier = if (gridSpec.maxWidthDp != null) {
            Modifier
                .widthIn(max = gridSpec.maxWidthDp.dp)
                .fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(gridSpec.columns),
            contentPadding = PaddingValues(spacing),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
            modifier = Modifier
                .fillMaxHeight()
                .then(gridModifier),
        ) {
            items(
                items = state.movies,
                key = { movie -> "${movie.type.apiValue}_${movie.id}" },
            ) { movie ->
                MovieCard(
                    movie = movie,
                    onClick = { onOpenDetail(movie.type, movie.id) },
                )
            }
            if (state.isAppending || state.appendError) {
                item(key = FOOTER_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    GridFooter(
                        isAppending = state.isAppending,
                        appendError = state.appendError,
                        onRetryAppend = onRetryAppend,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreLoadMoreEffect(
    gridState: LazyGridState,
    itemCount: Int,
    isAppending: Boolean,
    onLoadMore: () -> Unit,
) {
    val shouldLoadMore by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }

    LaunchedEffect(shouldLoadMore, itemCount, isAppending) {
        if (shouldLoadMore && !isAppending) onLoadMore()
    }
}

@Composable
private fun GenreEmptyMessage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.genre_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

