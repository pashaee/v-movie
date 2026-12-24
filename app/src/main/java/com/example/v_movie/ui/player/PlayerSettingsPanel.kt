package com.example.v_movie.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.v_movie.R

private val PanelBackground = Color(0xE6000000)
private val PanelBorder = Color.White.copy(alpha = 0.16f)
private val ItemFocused = Color(0xFF2B2B33)
private val ItemSelected = Color(0xFF3B4A6B)
private const val PANEL_WIDTH_DP = 300
private const val PANEL_MAX_HEIGHT_DP = 340

/**
 * Settings entry of the player overlay: a single gear button that opens the compact panel
 * with the brightness and subtitle controls (touch + Android TV D-Pad).
 */
@Composable
fun PlayerSettingsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            // Single focus/pointer target (clickable provides focus); the observer sits before it.
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = if (focused) ItemFocused else Color(0x99000000),
        contentColor = Color.White,
        border = BorderStroke(1.dp, if (focused) Color.White else PanelBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = stringResource(R.string.player_settings_open),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.player_settings),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}


/**
 * Compact player settings panel: screen brightness quick steps and the subtitle section
 * (size presets, the text tracks reported by Media3 and turning subtitles off).
 */
@Composable
fun PlayerSettingsPanel(
    brightness: Float,
    subtitleSize: SubtitleSize,
    subtitleSelection: SubtitleTrackSelection,
    subtitleOptions: List<SubtitleTrackOption>,
    onBrightnessDecrease: () -> Unit,
    onBrightnessIncrease: () -> Unit,
    onSubtitleSizeSelected: (SubtitleSize) -> Unit,
    onSubtitleSelected: (SubtitleTrackSelection) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstItemFocus = remember { FocusRequester() }
    val selectedOptionId = SubtitleTrackRules.optionId(subtitleSelection)
    // Moves the D-Pad focus into the panel as soon as it opens (TV remotes).
    LaunchedEffect(Unit) {
        runCatching { firstItemFocus.requestFocus() }
    }

    Surface(
        modifier = modifier.width(PANEL_WIDTH_DP.dp),
        shape = RoundedCornerShape(16.dp),
        color = PanelBackground,
        contentColor = Color.White,
        border = BorderStroke(1.dp, PanelBorder),
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .focusGroup()
                .heightIn(max = PANEL_MAX_HEIGHT_DP.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.player_settings),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                PanelOption(
                    text = stringResource(R.string.action_close),
                    selected = false,
                    onClick = onClose,
                    modifier = Modifier.width(PANEL_CLOSE_WIDTH_DP.dp),
                )
            }

            // Brightness quick steps.
            PanelSectionLabel(text = stringResource(R.string.player_settings_brightness))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelOption(
                    text = BRIGHTNESS_DOWN,
                    selected = false,
                    onClick = onBrightnessDecrease,
                    modifier = Modifier.width(PANEL_STEP_WIDTH_DP.dp),
                )
                Text(
                    text = stringResource(
                        R.string.player_brightness_value,
                        PlayerControlRules.brightnessPercent(brightness),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                PanelOption(
                    text = BRIGHTNESS_UP,
                    selected = false,
                    onClick = onBrightnessIncrease,
                    focusRequester = firstItemFocus,
                    modifier = Modifier.width(PANEL_STEP_WIDTH_DP.dp),
                )
            }

            // Subtitle size presets.
            PanelSectionLabel(text = stringResource(R.string.subtitle_size))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SubtitleSize.entries.forEach { size ->
                    PanelOption(
                        text = subtitleSizeLabel(size),
                        selected = size == subtitleSize,
                        onClick = { onSubtitleSizeSelected(size) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Available subtitle tracks reported by Media3 + automatic/off.
            PanelSectionLabel(text = stringResource(R.string.subtitle_tracks))
            PanelOption(
                text = stringResource(R.string.subtitle_auto),
                selected = selectedOptionId == SubtitleTrackRules.AUTO_ID,
                onClick = { onSubtitleSelected(SubtitleTrackSelection.Automatic) },
            )
            subtitleOptions.forEachIndexed { index, option ->
                PanelOption(
                    text = option.label.ifBlank {
                        stringResource(R.string.subtitle_track_unknown, index + 1)
                    },
                    selected = selectedOptionId == option.id,
                    onClick = { onSubtitleSelected(option.selection) },
                )
            }
            PanelOption(
                text = stringResource(R.string.subtitle_off),
                selected = selectedOptionId == SubtitleTrackRules.OFF_ID,
                onClick = { onSubtitleSelected(SubtitleTrackSelection.Off) },
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PanelSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun PanelOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val focusModifier = focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(focusModifier)
            // Single focus/pointer target (clickable provides focus); the observer sits before it.
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = when {
            focused -> ItemFocused
            selected -> ItemSelected
            else -> Color.Transparent
        },
        contentColor = Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                focused -> Color.White
                selected -> Color.White.copy(alpha = 0.55f)
                else -> Color.Transparent
            },
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun subtitleSizeLabel(size: SubtitleSize): String = stringResource(
    when (size) {
        SubtitleSize.SMALL -> R.string.subtitle_small
        SubtitleSize.MEDIUM -> R.string.subtitle_medium
        SubtitleSize.LARGE -> R.string.subtitle_large
    },
)

private const val BRIGHTNESS_DOWN = "\u2212"
private const val BRIGHTNESS_UP = "+"
private const val PANEL_STEP_WIDTH_DP = 56
private const val PANEL_CLOSE_WIDTH_DP = 76
