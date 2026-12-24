package com.example.v_movie.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip as TvFilterChip
import androidx.tv.material3.Text as TvText
import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.device.LocalDeviceType

private const val FOCUSED_CHIP_SCALE = 1.08f
private const val CHIP_SPACING_DP = 8
private const val CHIP_ROW_PADDING_DP = 12

/**
 * Horizontal single-choice chip row used for sort / genre / country / group filters.
 * Android TV uses the tv-material3 chip (focus scale + glow + D-Pad handling built in);
 * phone/tablet keep the Material 3 chip with a manual focus scale so remote-style focus
 * still reads clearly on hybrid devices.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun <T> FilterChipRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalDeviceType.current == DeviceType.TV
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .focusGroup(),
        contentPadding = PaddingValues(horizontal = CHIP_ROW_PADDING_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(CHIP_SPACING_DP.dp),
    ) {
        items(options) { option ->
            if (isTv) {
                TvFilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    content = {
                        TvText(
                            text = label(option),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            } else {
                FocusableFilterChip(
                    selected = option == selected,
                    label = label(option),
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@Composable
private fun FocusableFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) FOCUSED_CHIP_SCALE else 1f,
        label = "filter_chip_focus_scale",
    )

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { isFocused = it.isFocused },
    )
}
