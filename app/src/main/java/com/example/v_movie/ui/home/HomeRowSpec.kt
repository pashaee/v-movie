package com.example.v_movie.ui.home

import com.example.v_movie.core.device.DeviceType

/**
 * Sizing of the cards in a horizontal home row. Tablets and Android TV use narrower cards than
 * before, so posters look balanced instead of oversized and more of them fit on one screen
 * (the feed logic still caps every row at `HOME_ROW_LIMIT` items).
 */
data class HomeRowSpec(val cardWidthDp: Int) {
    companion object {
        fun forDevice(deviceType: DeviceType): HomeRowSpec = when (deviceType) {
            DeviceType.PHONE -> HomeRowSpec(cardWidthDp = 104)
            DeviceType.TABLET -> HomeRowSpec(cardWidthDp = 108)
            DeviceType.TV -> HomeRowSpec(cardWidthDp = 116)
        }
    }
}
