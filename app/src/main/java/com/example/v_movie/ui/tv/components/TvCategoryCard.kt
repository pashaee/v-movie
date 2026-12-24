package com.example.v_movie.ui.tv.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.domain.model.TvCategory

private const val FOCUSED_SCALE = 1.05f
private val ICON_SIZE = 38.dp

/**
 * Category card of the TV tab: a large icon with the category title underneath.
 * Focusable + clickable so it works with touch and with Android TV D-Pad focus.
 */
@Composable
fun TvCategoryCard(
    category: TvCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) FOCUSED_SCALE else 1f,
        label = "tv_category_focus_scale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isFocused) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            // Single focus/pointer target (clickable provides focus); the observer sits before it.
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(category.iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(ICON_SIZE),
        )
        Text(
            text = stringResource(category.titleRes),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/** Title of a TV category (all UI texts live in the string resources). */
internal val TvCategory.titleRes: Int
    get() = when (this) {
        TvCategory.PERSIAN -> R.string.tv_category_persian
        TvCategory.IRIB -> R.string.tv_category_irib
        TvCategory.NEWS -> R.string.tv_category_news
        TvCategory.MOVIES -> R.string.tv_category_movies
        TvCategory.SPORTS -> R.string.tv_category_sports
        TvCategory.MUSIC -> R.string.tv_category_music
        TvCategory.ENTERTAINMENT -> R.string.tv_category_entertainment
        TvCategory.KIDS -> R.string.tv_category_kids
        TvCategory.DOCUMENTARY -> R.string.tv_category_documentary
    }

/** Icon of a TV category. */
internal val TvCategory.iconRes: Int
    get() = when (this) {
        TvCategory.PERSIAN -> R.drawable.ic_tv_persian
        TvCategory.IRIB -> R.drawable.ic_tv_irib
        TvCategory.NEWS -> R.drawable.ic_tv_news
        TvCategory.MOVIES -> R.drawable.ic_tv_movies
        TvCategory.SPORTS -> R.drawable.ic_tv_sports
        TvCategory.MUSIC -> R.drawable.ic_tv_music
        TvCategory.ENTERTAINMENT -> R.drawable.ic_tv_entertainment
        TvCategory.KIDS -> R.drawable.ic_tv_kids
        TvCategory.DOCUMENTARY -> R.drawable.ic_tv_documentary
    }
