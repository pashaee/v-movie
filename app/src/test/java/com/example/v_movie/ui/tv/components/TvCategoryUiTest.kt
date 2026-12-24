package com.example.v_movie.ui.tv.components

import com.example.v_movie.R
import com.example.v_movie.domain.model.TvCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TvCategoryUiTest {

    @Test
    fun `every tv category has its own title and icon resource`() {
        val titles = TvCategory.ordered.map { it.titleRes }
        val icons = TvCategory.ordered.map { it.iconRes }

        assertEquals(TvCategory.ordered.size, titles.toSet().size)
        assertEquals(TvCategory.ordered.size, icons.toSet().size)
        assertTrue(icons.none { it == 0 })
    }

    @Test
    fun `persian playlist keeps the fas url and the short persian label`() {
        assertEquals("https://iptv-org.github.io/iptv/languages/fas.m3u", TvCategory.PERSIAN.playlistUrl)
        assertEquals(R.string.tv_category_persian, TvCategory.PERSIAN.titleRes)
    }

    @Test
    fun `sports, entertainment, kids and movies use their dedicated icons`() {
        assertEquals(R.drawable.ic_tv_sports, TvCategory.SPORTS.iconRes)
        assertEquals(R.drawable.ic_tv_entertainment, TvCategory.ENTERTAINMENT.iconRes)
        assertEquals(R.drawable.ic_tv_kids, TvCategory.KIDS.iconRes)
        assertEquals(R.drawable.ic_tv_movies, TvCategory.MOVIES.iconRes)
    }
}
