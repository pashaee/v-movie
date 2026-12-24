package com.example.v_movie.ui.category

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
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.MovieSort
import com.example.v_movie.ui.home.MovieCard
import com.example.v_movie.ui.home.components.CacheBadge
import com.example.v_movie.ui.home.components.GridFooter
import com.example.v_movie.ui.navigation.RefreshController

private const val LOAD_MORE_THRESHOLD = 6
private const val FOOTER_KEY = "category_footer"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    kind: CategoryKind,
    onBack: (() -> Unit)?,
    onOpenDrawer: (() -> Unit)?,
    refreshController: RefreshController,
    onOpenDetail: (CatalogType, Int) -> Unit,
    viewModel: CategoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deviceType = rememberDeviceType()
    val gridSpec = remember(deviceType) { CategoryGridSpec.forDevice(deviceType) }
    val gridState = rememberLazyGridState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(kind) { viewModel.bind(kind) }

    // Drawer "Refresh" entry: reload the current list and report completion to the root snackbar.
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(state.kind.titleRes)) },
                navigationIcon = {
                    when {
                        onBack != null -> IconButton(onClick = onBack) {
                            Icon(
                                painter = painterResource(R.drawable.ic_home),
                                contentDescription = stringResource(R.string.action_home),
                            )
                        }

                        onOpenDrawer != null -> IconButton(onClick = onOpenDrawer) {
                            Icon(
                                painter = painterResource(R.drawable.ic_menu),
                                contentDescription = stringResource(R.string.menu_open),
                            )
                        }
                    }
                },
            )
        },
        // The outer scaffold in VMovieNavHost handles the bottom bar inset.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            CategoryFilterBar(
                kind = kind,
                state = state,
                onSortSelected = viewModel::onSortSelected,
                onGenreSelected = viewModel::onGenreSelected,
            )
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> LoadingState()

                    state.error -> ErrorState(onRetry = viewModel::onRetry)

                    state.movies.isEmpty() -> EmptyMessage()

                    else -> MovieGrid(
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

    LoadMoreEffect(
        gridState = gridState,
        itemCount = state.movies.size,
        isAppending = state.isAppending,
        onLoadMore = viewModel::onLoadMore,
    )
}

@Composable
private fun CategoryFilterBar(
    kind: CategoryKind,
    state: CategoryUiState,
    onSortSelected: (MovieSort) -> Unit,
    onGenreSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterMenu(
            options = SORT_OPTIONS,
            selected = if (state.sort == MovieSort.IMDB) MovieSort.IMDB else MovieSort.CREATED,
            label = { sort -> sortLabel(sort) },
            onSelect = onSortSelected,
        )

        if (kind.supportsGenreMenu) {
            val allLabel = stringResource(R.string.genre_all)
            val genreOptions = remember(state.genres, allLabel) {
                listOf(Genre(id = CatalogQuery.NO_GENRE, title = allLabel)) + state.genres
            }
            val selectedGenre = genreOptions.firstOrNull { it.id == state.genreId }
                ?: genreOptions.first()
            FilterMenu(
                options = genreOptions,
                selected = selectedGenre,
                label = { genre -> genre.title },
                onSelect = { genre -> onGenreSelected(genre.id) },
            )
        }
    }
}

/**
 * Dropdown selector styled exactly like the "Available qualities" buttons of the detail
 * screen (tv-material3 Button on Android TV, Material 3 outlined button elsewhere).
 * Opening the menu moves D-Pad focus to the first item so remote navigation keeps working.
 */
@Composable
private fun <T> FilterMenu(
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
private fun sortLabel(sort: MovieSort): String = stringResource(
    when (sort) {
        MovieSort.IMDB -> R.string.sort_imdb
        MovieSort.YEAR -> R.string.sort_year
        MovieSort.CREATED -> R.string.sort_created
    },
)

private val SORT_OPTIONS = listOf(MovieSort.CREATED, MovieSort.IMDB)

@Composable
private fun MovieGrid(
    state: CategoryUiState,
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
private fun LoadMoreEffect(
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
private fun EmptyMessage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.home_empty),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private val CategoryKind.titleRes: Int
    get() = when (this) {
        CategoryKind.YEAR_2026 -> R.string.home_row_year_2026
        CategoryKind.MOVIES -> R.string.tab_movies
        CategoryKind.SERIES -> R.string.tab_series
        CategoryKind.ANIMATION -> R.string.home_row_animation
        CategoryKind.ANIME -> R.string.home_row_anime
    }
