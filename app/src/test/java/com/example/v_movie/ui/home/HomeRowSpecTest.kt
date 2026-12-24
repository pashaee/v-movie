package com.example.v_movie.ui.home

import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.domain.model.HOME_ROW_LIMIT
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRowSpecTest {

    @Test
    fun `home row cards are compact on tablets and TV`() {
        val phone = HomeRowSpec.forDevice(DeviceType.PHONE).cardWidthDp
        val tablet = HomeRowSpec.forDevice(DeviceType.TABLET).cardWidthDp
        val tv = HomeRowSpec.forDevice(DeviceType.TV).cardWidthDp

        assertTrue(phone in 90..120)
        assertTrue(tablet in 90..120)
        assertTrue(tv in 90..125)
        // Narrower cards than the previous large-screen sizes (140 / 170 dp).
        assertTrue(tablet <= 120)
        assertTrue(tv <= 125)
        assertTrue(tv >= tablet && tablet >= phone)
    }

    @Test
    fun `narrower TV cards fit more of the capped row on one screen`() {
        val cardsVisibleOnTv = 1100 / (HomeRowSpec.forDevice(DeviceType.TV).cardWidthDp + 8)
        assertTrue(cardsVisibleOnTv >= 8)
        assertTrue(HOME_ROW_LIMIT == 10)
    }
}
