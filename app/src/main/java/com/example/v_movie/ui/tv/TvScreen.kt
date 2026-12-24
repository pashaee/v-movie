package com.example.v_movie.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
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
import com.example.v_movie.core.device.LocalDeviceType
import com.example.v_movie.core.device.rememberDeviceType
import com.example.v_movie.core.ui.component.ErrorState
import com.example.v_movie.core.ui.component.FilterChipRow
import com.example.v_movie.core.ui.component.LoadingState
import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.TvCategory
import com.example.v_movie.ui.home.components.CacheBadge
import com.example.v_movie.ui.navigation.PlayRequest
import com.example.v_movie.ui.navigation.RefreshController
import com.example.v_movie.ui.tv.components.ChannelCard
import com.example.v_movie.ui.tv.components.TvCategoryCard
import com.example.v_movie.ui.tv.components.TvChannelCard
import com.example.v_movie.ui.tv.components.titleRes

private const val GRID_SPACING_DP = 10

@Composable
fun TvScreen(
    onPlay: (PlayRequest) -> Unit,
    onOpenDrawer: () -> Unit,
    onNavigateHome: () -> Unit,
    refreshController: RefreshController,
    viewModel: LiveTvViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var refreshRequested by remember { mutableStateOf(false) }

    // Drawer "Refresh" entry: reload the channel list of the open category.
    val refreshCount by refreshController.requests.collectAsStateWithLifecycle()
    LaunchedEffect(refreshCount) {
        if (refreshController.consumePending() != null) {
            refreshRequested = true
            viewModel.onRefresh()
        }
    }
    LaunchedEffect(state.isRefreshing, refreshRequested) {
        if (refreshRequested && !state.isRefreshing) {
            refreshRequested = false
            refreshController.notifyRefreshCompleted()
        }
    }

    val selectedCategory = state.selectedCategory
    if (selectedCategory == null) {
        TvCategoryGridScreen(
            categories = state.categories,
            onOpenDrawer = onOpenDrawer,
            onCategoryClick = viewModel::onCategorySelected,
        )
    } else {
        // Remote/phone back returns to the category cards; the top bar icon goes Home.
        BackHandler(onBack = viewModel::onCategoryCleared)
        TvChannelListScreen(
            state = state,
            category = selectedCategory,
            onNavigateHome = onNavigateHome,
            onQueryChange = viewModel::onQueryChange,
            onGroupSelected = viewModel::onGroupSelected,
            onRetry = viewModel::onRefresh,
            onPlay = onPlay,
        )
    }
}

/** Nine category cards (icon + title) that lead to the channel list of each playlist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TvCategoryGridScreen(
    categories: List<TvCategory>,
    onOpenDrawer: () -> Unit,
    onCategoryClick: (TvCategory) -> Unit,
) {
    val cellSize = categoryCellSizeFor(rememberDeviceType())
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.tv_title)) },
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
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = cellSize),
            contentPadding = PaddingValues(GRID_SPACING_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
            verticalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .focusGroup(),
        ) {
            items(items = categories, key = { category -> category.id }) { category ->
                TvCategoryCard(
                    category = category,
                    onClick = { onCategoryClick(category) },
                )
            }
        }
    }
}

/** Channel list of the selected category (cache-first, local filter + search, D-Pad grid). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TvChannelListScreen(
    state: TvUiState,
    category: TvCategory,
    onNavigateHome: () -> Unit,
    onQueryChange: (String) -> Unit,
    onGroupSelected: (String?) -> Unit,
    onRetry: () -> Unit,
    onPlay: (PlayRequest) -> Unit,
) {
    val cellSize = cellSizeFor(rememberDeviceType())
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(category.titleRes)) },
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text(text = stringResource(R.string.tv_search_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )

            GroupChips(
                groups = state.groups,
                selectedGroup = state.selectedGroup,
                onGroupSelected = onGroupSelected,
            )

            if (state.fromCache) {
                CacheBadge(Modifier.padding(top = 4.dp))
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> LoadingState()

                    state.error -> ErrorState(onRetry = onRetry)

                    state.channels.isEmpty() -> EmptyMessage(
                        text = stringResource(R.string.tv_empty),
                    )

                    else -> ChannelGrid(
                        channels = state.channels,
                        cellSize = cellSize,
                        onChannelClick = { channel -> onPlay(PlayRequest.fromChannel(channel)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupChips(
    groups: List<String>,
    selectedGroup: String?,
    onGroupSelected: (String?) -> Unit,
) {
    val allLabel = stringResource(R.string.tv_group_all)
    val options = remember(groups, allLabel) { listOf(allLabel) + groups }
    val selected = selectedGroup ?: allLabel

    FilterChipRow(
        options = options,
        selected = selected,
        label = { label -> label },
        onSelect = { label ->
            onGroupSelected(if (label == allLabel) null else label)
        },
    )
}

@Composable
private fun ChannelGrid(
    channels: List<Channel>,
    cellSize: Dp,
    onChannelClick: (Channel) -> Unit,
) {
    val isTv = LocalDeviceType.current == DeviceType.TV
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = cellSize),
        contentPadding = PaddingValues(GRID_SPACING_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
        verticalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
        modifier = Modifier
            .fillMaxSize()
            .focusGroup(),
    ) {
        items(
            items = channels,
            key = { channel -> "${channel.source.apiValue}_${channel.id}" },
        ) { channel ->
            if (isTv) {
                TvChannelCard(
                    channel = channel,
                    onClick = { onChannelClick(channel) },
                )
            } else {
                ChannelCard(
                    channel = channel,
                    onClick = { onChannelClick(channel) },
                )
            }
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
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
    DeviceType.PHONE -> 128.dp
    DeviceType.TABLET -> 136.dp
    DeviceType.TV -> 144.dp
}

private fun categoryCellSizeFor(deviceType: DeviceType): Dp = when (deviceType) {
    DeviceType.PHONE -> 128.dp
    DeviceType.TABLET -> 140.dp
    DeviceType.TV -> 148.dp
}
