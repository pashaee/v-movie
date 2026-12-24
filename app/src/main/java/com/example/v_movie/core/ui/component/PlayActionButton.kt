package com.example.v_movie.core.ui.component

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Button as TvButton
import androidx.tv.material3.Text as TvText
import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.device.LocalDeviceType

/**
 * Primary play/source button: on Android TV it uses the tv-material3 Button (focus scale,
 * glow border and D-Pad handling built in), on phone/tablet it stays a Material 3 outlined button.
 */
@Composable
fun PlayActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalDeviceType.current == DeviceType.TV) {
        TvButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            TvText(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
