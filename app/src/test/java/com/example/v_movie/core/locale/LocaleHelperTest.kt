package com.example.v_movie.core.locale

import android.content.res.Configuration
import org.junit.Assert.assertEquals
import org.junit.Test

class LocaleHelperTest {

    @Test
    fun `a light system configuration is forced into night mode`() {
        val light = Configuration.UI_MODE_NIGHT_NO
        assertEquals(Configuration.UI_MODE_NIGHT_YES, LocaleHelper.forceNightUiMode(light))
    }

    @Test
    fun `forcing night mode keeps the ui mode type bits`() {
        val tvLight = Configuration.UI_MODE_TYPE_TELEVISION or Configuration.UI_MODE_NIGHT_NO
        val forced = LocaleHelper.forceNightUiMode(tvLight)

        assertEquals(Configuration.UI_MODE_TYPE_TELEVISION, forced and Configuration.UI_MODE_TYPE_MASK)
        assertEquals(Configuration.UI_MODE_NIGHT_YES, forced and Configuration.UI_MODE_NIGHT_MASK)
    }

    @Test
    fun `an already dark configuration stays dark`() {
        val dark = Configuration.UI_MODE_TYPE_NORMAL or Configuration.UI_MODE_NIGHT_YES
        assertEquals(dark, LocaleHelper.forceNightUiMode(dark))
    }
}
