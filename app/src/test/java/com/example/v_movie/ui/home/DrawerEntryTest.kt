package com.example.v_movie.ui.home

import com.example.v_movie.ui.home.components.DrawerEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerEntryTest {

    @Test
    fun `drawer order is favorites, categories, telegram, refresh`() {
        assertEquals(
            listOf(DrawerEntry.FAVORITES, DrawerEntry.CATEGORIES, DrawerEntry.TELEGRAM, DrawerEntry.REFRESH),
            DrawerEntry.entries,
        )
    }
}
