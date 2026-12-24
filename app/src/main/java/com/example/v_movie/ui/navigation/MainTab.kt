package com.example.v_movie.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.v_movie.R

/**
 * Fixed bottom navigation tabs: Home, Movies, Series, Live TV, Search.
 * Movies/Series reuse the category page (route `category/{kind}`).
 */
enum class MainTab(
    val route: String,
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    HOME(Routes.HOME, R.string.nav_home, R.drawable.ic_tab_home),
    MOVIES(Routes.MOVIES, R.string.nav_movies, R.drawable.ic_tab_movies),
    SERIES(Routes.SERIES, R.string.nav_series, R.drawable.ic_tab_series),
    TV(Routes.TV, R.string.nav_tv, R.drawable.ic_tab_tv),
    SEARCH(Routes.SEARCH, R.string.nav_search, R.drawable.ic_tab_search),
}

/**
 * Maps the current navigation destination to the selected bottom tab.
 * Returns null for pushed screens (detail / player / favorites / "more" category pages)
 * where the bottom bar is hidden.
 */
fun mainTabForRoute(route: String?): MainTab? = when (route) {
    Routes.HOME -> MainTab.HOME
    Routes.MOVIES -> MainTab.MOVIES
    Routes.SERIES -> MainTab.SERIES
    Routes.TV -> MainTab.TV
    Routes.SEARCH -> MainTab.SEARCH
    else -> null
}
