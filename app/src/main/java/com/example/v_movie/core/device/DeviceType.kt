package com.example.v_movie.core.device

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

enum class DeviceType { PHONE, TABLET, TV }

/**
 * Current form factor provided once at the root of the Compose tree, so components
 * can switch to TV-optimized (tv-material3) controls without re-detecting the device.
 */
val LocalDeviceType = staticCompositionLocalOf { DeviceType.PHONE }

/**
 * Detects the current form factor so one UI can serve phone, tablet and Android TV.
 */
@Composable
fun rememberDeviceType(): DeviceType {
    val context = LocalContext.current
    return remember(context) { detectDeviceType(context) }
}

private fun detectDeviceType(context: Context): DeviceType {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isTv = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    return when {
        isTv -> DeviceType.TV
        context.resources.configuration.smallestScreenWidthDp >= 600 -> DeviceType.TABLET
        else -> DeviceType.PHONE
    }
}

