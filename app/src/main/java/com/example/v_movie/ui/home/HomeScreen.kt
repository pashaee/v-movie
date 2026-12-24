package com.example.v_movie.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.v_movie.R
import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.device.LocalDeviceType
import com.example.v_movie.core.ui.component.ErrorState
import com.example.v_movie.core.ui.component.LoadingState
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.domain.model.HomeRowKind
import com.example.v_movie.ui.home.components.HeroCarousel
import com.example.v_movie.ui.home.components.HomeRowSection
import com.example.v_movie.ui.navigation.RefreshController

private const val LOGO_ASPECT_RATIO = 1632f / 512f
private const val LOGO_HEIGHT_PHONE_DP = 34
private const val LOGO_HEIGHT_LARGE_DP = 42
private val HOME_MAX_CONTENT_WIDTH = 1100.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenDetail: (CatalogType, Int) -> Unit,
    onOpenCategory: (CategoryKind) -> Unit,
    onOpenDrawer: () -> Unit,
    refreshController: RefreshController,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var refreshRequested by remember { mutableStateOf(false) }
    val logoHeight = when (LocalDeviceType.current) {
        DeviceType.PHONE -> LOGO_HEIGHT_PHONE_DP
        DeviceType.TABLET, DeviceType.TV -> LOGO_HEIGHT_LARGE_DP
    }

    // Drawer "Refresh" entry: reload the feed and confirm completion to the root snackbar.
    val refreshCount by refreshController.requests.collectAsStateWithLifecycle()
    LaunchedEffect(refreshCount) {
        if (refreshController.consumePending() != null) {
            refreshRequested = true
            viewModel.refresh()
        }
    }
    LaunchedEffect(state.isRefreshing, refreshRequested) {
        if (refreshRequested && !state.isRefreshing) {
            refreshRequested = false
            refreshController.notifyRefreshCompleted()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Image(
                        painter = painterResource(R.drawable.home_logo),
                        contentDescription = stringResource(R.string.home_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .height(logoHeight.dp)
                            .aspectRatio(LOGO_ASPECT_RATIO, matchHeightConstraintsFirst = true),
                    )
                },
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
        // The outer scaffold in VMovieNavHost handles the bottom bar inset; the snackbar
        // host lives there as well so drawer refresh feedback works on every tab.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading -> LoadingState()

                state.error -> ErrorState(onRetry = viewModel::onRetry)

                else -> HomeContent(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onOpenCategory = onOpenCategory,
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onOpenDetail: (CatalogType, Int) -> Unit,
    onOpenCategory: (CategoryKind) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = HOME_MAX_CONTENT_WIDTH)
                .fillMaxWidth()
                .fillMaxHeight(),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            if (state.hero.isNotEmpty()) {
                item(key = "hero") {
                    HeroCarousel(items = state.hero, onOpenDetail = onOpenDetail)
                }
            }

            items(items = state.rows, key = { row -> row.kind.name }) { row ->
                HomeRowSection(
                    kind = row.kind,
                    movies = row.movies,
                    onOpenDetail = onOpenDetail,
                    onMoreClick = { onOpenCategory(row.kind.toCategoryKind()) },
                )
            }
        }
    }
}

private fun HomeRowKind.toCategoryKind(): CategoryKind = when (this) {
    HomeRowKind.YEAR_2026 -> CategoryKind.YEAR_2026
    HomeRowKind.LATEST_MOVIES -> CategoryKind.MOVIES
    HomeRowKind.LATEST_SERIES -> CategoryKind.SERIES
    HomeRowKind.ANIMATION -> CategoryKind.ANIMATION
}
