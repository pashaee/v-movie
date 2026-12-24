package com.example.v_movie.ui.navigation

import com.example.v_movie.domain.model.CategoryKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainTabTest {

    @Test
    fun `bottom bar exposes exactly five tabs in order`() {
        assertEquals(
            listOf(
                MainTab.HOME,
                MainTab.MOVIES,
                MainTab.SERIES,
                MainTab.TV,
                MainTab.SEARCH,
            ),
            MainTab.entries,
        )
        assertEquals(5, MainTab.entries.map { it.route }.distinct().size)
    }

    @Test
    fun `every tab route maps back to its own tab`() {
        MainTab.entries.forEach { tab ->
            assertEquals(tab, mainTabForRoute(tab.route))
        }
    }

    @Test
    fun `movies and series use distinct destinations`() {
        assertNotEquals(MainTab.MOVIES.route, MainTab.SERIES.route)
        assertEquals(MainTab.MOVIES, mainTabForRoute(Routes.MOVIES))
        assertEquals(MainTab.SERIES, mainTabForRoute(Routes.SERIES))
    }

    @Test
    fun `series tab does not share the parameterised category pattern`() {
        // Regression guard: previously both tabs navigated to "category/{kind}", so tapping
        // Series was treated as the same destination as Movies and needed several clicks.
        assertEquals("series", MainTab.SERIES.route)
        assertEquals("movies", MainTab.MOVIES.route)
        assertEquals(MainTab.SERIES, mainTabForRoute("series"))
        assertNull(mainTabForRoute(Routes.CATEGORY))
        assertNull(mainTabForRoute(Routes.category(CategoryKind.SERIES)))
        assertNull(mainTabForRoute(Routes.category(CategoryKind.YEAR_2026)))
        assertNull(mainTabForRoute(Routes.category(CategoryKind.ANIMATION)))
    }

    @Test
    fun `pushed screens hide the bottom bar`() {
        assertNull(mainTabForRoute(Routes.DETAIL))
        assertNull(mainTabForRoute(Routes.PLAYER))
        assertNull(mainTabForRoute(Routes.FAVORITES))
        assertNull(mainTabForRoute(null))
    }
}
