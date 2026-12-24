package com.example.v_movie.ui.category

import com.example.v_movie.core.device.DeviceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryGridSpecTest {

    @Test
    fun `grid columns grow from phone to tablet to TV`() {
        assertEquals(3, CategoryGridSpec.COLUMNS)
        assertEquals(3, CategoryGridSpec.forDevice(DeviceType.PHONE).columns)
        assertEquals(4, CategoryGridSpec.forDevice(DeviceType.TABLET).columns)
        assertEquals(5, CategoryGridSpec.forDevice(DeviceType.TV).columns)
    }

    @Test
    fun `spacing grows with the form factor to keep cards and focus readable`() {
        val phone = CategoryGridSpec.forDevice(DeviceType.PHONE)
        val tablet = CategoryGridSpec.forDevice(DeviceType.TABLET)
        val tv = CategoryGridSpec.forDevice(DeviceType.TV)

        assertTrue(phone.spacingDp > 0)
        assertTrue(phone.spacingDp < tablet.spacingDp)
        assertTrue(tablet.spacingDp < tv.spacingDp)
    }

    @Test
    fun `large screens cap the grid width to avoid stretched columns`() {
        assertEquals(null, CategoryGridSpec.forDevice(DeviceType.PHONE).maxWidthDp)
        assertTrue((CategoryGridSpec.forDevice(DeviceType.TABLET).maxWidthDp ?: 0) > 0)
        assertTrue((CategoryGridSpec.forDevice(DeviceType.TV).maxWidthDp ?: 0) > 0)
        assertTrue(
            (CategoryGridSpec.forDevice(DeviceType.TV).maxWidthDp ?: 0) >=
                (CategoryGridSpec.forDevice(DeviceType.TABLET).maxWidthDp ?: 0),
        )
    }
}
