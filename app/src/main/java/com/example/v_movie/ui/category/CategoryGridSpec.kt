package com.example.v_movie.ui.category

import com.example.v_movie.core.device.DeviceType

/**
 * Layout of the catalog grid (Movies / Series tabs, the "More >" category pages and the genre
 * pages): three columns on phones, four on tablets and five on Android TV, with spacing and a
 * width cap adjusted per form factor so posters, badges and the D-Pad focus scale never overlap
 * and large screens don't blow up the card size.
 */
data class CategoryGridSpec(
    val columns: Int,
    val spacingDp: Int,
    /** Caps the grid width on large tablets / TV so columns never stretch edge to edge. */
    val maxWidthDp: Int?,
) {
    companion object {
        /** Phone column count (the minimum used by every form factor). */
        const val COLUMNS = 3

        fun forDevice(deviceType: DeviceType): CategoryGridSpec = when (deviceType) {
            DeviceType.PHONE -> CategoryGridSpec(columns = COLUMNS, spacingDp = 8, maxWidthDp = null)
            DeviceType.TABLET -> CategoryGridSpec(columns = 4, spacingDp = 10, maxWidthDp = 1000)
            DeviceType.TV -> CategoryGridSpec(columns = 5, spacingDp = 12, maxWidthDp = 1200)
        }
    }
}
