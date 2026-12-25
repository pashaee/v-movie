package com.example.v_movie.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.v_movie.BuildConfig
import com.example.v_movie.R
import com.example.v_movie.core.device.openExternalLink
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.ui.category.CategoryScreen
import com.example.v_movie.ui.detail.DetailScreen
import com.example.v_movie.ui.favorites.FavoritesScreen
import com.example.v_movie.ui.genres.GenreDetailScreen
import com.example.v_movie.ui.genres.GenresScreen
import com.example.v_movie.ui.home.HomeScreen
import com.example.v_movie.ui.home.components.HomeDrawerContent
import com.example.v_movie.ui.player.PlayerScreen
import com.example.v_movie.ui.search.SearchScreen
import com.example.v_movie.ui.tv.TvScreen
import kotlinx.coroutines.launch

@Composable
fun VMovieNavHost(
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = mainTabForRoute(backStackEntry?.destination?.route)

    // Drawer + snackbar + refresh bridge live at navigation level so:
    // - bottom bar taps can close an open drawer immediately,
    // - the drawer stays usable from every main tab,
    // - "Refresh" feedback is shown above the bottom bar.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshController = remember { RefreshController() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var refreshPending by remember { mutableStateOf(false) }
    val refreshStarted = stringResource(R.string.snackbar_refresh_started)
    val refreshDone = stringResource(R.string.snackbar_refresh_done)

    LaunchedEffect(refreshController) {
        refreshController.completed.collect {
            if (refreshPending) {
                refreshPending = false
                snackbarHostState.showSnackbar(refreshDone)
            }
        }
    }

    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val closeDrawer: () -> Unit = { scope.launch { drawerState.close() } }

    Scaffold(
        // The bottom bar handles the navigation-bar inset; top insets stay with each screen.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentTab != null) {
                VMovieBottomBar(
                    currentTab = currentTab,
                    onTabSelected = { tab ->
                        // Close the side drawer immediately before switching tabs.
                        closeDrawer()
                        navController.navigateToTab(tab)
                    },
                )
            }
        },
    ) { innerPadding ->
        ModalNavigationDrawer(
            drawerState = drawerState,
            // Swipe-to-open only on the main tabs (it would fight the back/edge gestures of the
            // detail screens), but an open drawer must always stay closable by swiping.
            gesturesEnabled = currentTab != null || drawerState.isOpen,
            drawerContent = {
                HomeDrawerContent(
                    onTelegramClick = {
                        closeDrawer()
                        openExternalLink(context, BuildConfig.TELEGRAM_CHANNEL_URL)
                    },
                    onFavoritesClick = {
                        closeDrawer()
                        navController.navigate(Routes.FAVORITES)
                    },
                    onCategoriesClick = {
                        closeDrawer()
                        navController.navigate(Routes.GENRES) { launchSingleTop = true }
                    },
                    onRefreshClick = {
                        // Start the refresh first: showSnackbar suspends until the snackbar is
                        // dismissed, so awaiting it would delay the reload by the snackbar timeout.
                        refreshPending = true
                        refreshController.requestRefresh()
                        scope.launch { drawerState.close() }
                        scope.launch { snackbarHostState.showSnackbar(refreshStarted) }
                    },
                )
            },
            // Drawer wraps only the content area, so the bottom bar stays tappable while it is open.
            modifier = Modifier.padding(innerPadding),
        ) {
            VMovieNavGraph(
                navController = navController,
                openDrawer = openDrawer,
                refreshController = refreshController,
            )
        }
    }
}

@Composable
private fun VMovieNavGraph(
    navController: NavHostController,
    openDrawer: () -> Unit,
    refreshController: RefreshController,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(route = Routes.HOME) {
            HomeScreen(
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
                onOpenCategory = { kind -> navController.navigateCategory(kind) },
                onOpenDrawer = openDrawer,
                refreshController = refreshController,
            )
        }

        // Movies / Series tabs are separate destinations (no shared route pattern), so
        // switching between them always navigates on the first click.
        composable(route = Routes.MOVIES) {
            CategoryScreen(
                kind = CategoryKind.MOVIES,
                onBack = null,
                onOpenDrawer = openDrawer,
                refreshController = refreshController,
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
            )
        }

        composable(route = Routes.SERIES) {
            CategoryScreen(
                kind = CategoryKind.SERIES,
                onBack = null,
                onOpenDrawer = openDrawer,
                refreshController = refreshController,
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
            )
        }

        composable(
            route = Routes.CATEGORY,
            arguments = listOf(
                navArgument(Routes.ARG_CATEGORY_KIND) {
                    type = NavType.StringType
                    defaultValue = CategoryKind.YEAR_2026.routeValue
                },
            ),
        ) { entry ->
            val kind = CategoryKind.fromRoute(
                entry.arguments?.getString(Routes.ARG_CATEGORY_KIND),
            )
            CategoryScreen(
                kind = kind,
                onBack = { navController.navigateToHome() },
                onOpenDrawer = null,
                refreshController = refreshController,
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
            )
        }

        composable(route = Routes.TV) {
            TvScreen(
                onPlay = { request -> navController.navigate(Routes.player(request)) },
                onOpenDrawer = openDrawer,
                onNavigateHome = { navController.navigateToHome() },
                refreshController = refreshController,
            )
        }

        composable(route = Routes.SEARCH) {
            SearchScreen(
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
                onOpenDrawer = openDrawer,
                refreshController = refreshController,
            )
        }

        composable(route = Routes.FAVORITES) {
            FavoritesScreen(
                onBack = { navController.navigateToHome() },
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
            )
        }

        composable(route = Routes.GENRES) {
            GenresScreen(
                onBack = { navController.navigateToHome() },
                onOpenGenre = { genreId, genreName ->
                    navController.navigate(Routes.genre(genreId, genreName))
                },
            )
        }

        composable(
            route = Routes.GENRE,
            arguments = listOf(
                navArgument(Routes.ARG_GENRE_ID) { type = NavType.IntType },
                navArgument(Routes.ARG_GENRE_NAME) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) {
            GenreDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenDetail = { type, id -> navController.navigate(Routes.detail(type, id)) },
                refreshController = refreshController,
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument(Routes.ARG_TYPE) {
                    type = NavType.StringType
                    defaultValue = "movie"
                },
                navArgument(Routes.ARG_ID) { type = NavType.IntType },
            ),
        ) {
            DetailScreen(
                onNavigateHome = { navController.navigateToHome() },
                onPlay = { request -> navController.navigate(Routes.player(request)) },
            )
        }

        composable(route = Routes.PLAYER, arguments = playerArguments()) {
            PlayerScreen(
                onBack = { navController.popBackStack() },
                onHome = { navController.navigateToHome() },
            )
        }
    }
}

/**
 * "More >" from a home row: Movies/Series open their tab destinations, the year/animation
 * rows open a pushed category page (bottom bar hidden, back returns to Home).
 */
private fun NavHostController.navigateCategory(kind: CategoryKind) {
    when (kind) {
        CategoryKind.MOVIES -> navigate(Routes.MOVIES)
        CategoryKind.SERIES -> navigate(Routes.SERIES)
        else -> navigate(Routes.category(kind))
    }
}

private fun NavHostController.navigateToHome() {
    navigate(Routes.HOME) {
        popUpTo(Routes.HOME) { inclusive = false }
        launchSingleTop = true
        restoreState = true
    }
}

private fun playerArguments() = listOf(
    navArgument(Routes.ARG_URL) {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    },
    navArgument(Routes.ARG_TITLE) {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    },
    navArgument(Routes.ARG_KEY) {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    },
    navArgument(Routes.ARG_TYPE) {
        type = NavType.StringType
        defaultValue = "movie"
    },
    navArgument(Routes.ARG_MEDIA_ID) {
        type = NavType.IntType
        defaultValue = Routes.NO_MEDIA_ID
    },
    navArgument(Routes.ARG_EPISODE_ID) {
        type = NavType.IntType
        defaultValue = Routes.NO_EPISODE
    },
    navArgument(Routes.ARG_EPISODE_TITLE) {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    },
    navArgument(Routes.ARG_LIVE) {
        type = NavType.StringType
        defaultValue = "false"
    },
)

/**
 * Tab navigation keeps a single copy of each tab on the back stack and restores its state
 * (scroll position / loaded pages) when the user comes back. Every tab has its own route,
 * so switching tabs never collapses into a no-op "single top" navigation.
 */
private fun NavHostController.navigateToTab(tab: MainTab) {
    navigate(tab.route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
