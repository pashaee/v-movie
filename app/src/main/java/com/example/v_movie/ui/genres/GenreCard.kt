package com.example.v_movie.ui.genres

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.GenreIcon
import com.example.v_movie.domain.model.GenreIconRules

private const val FOCUSED_SCALE = 1.05f
private val ICON_SIZE = 40.dp

/** Drawable shown inside a genre card, derived from the genre title. */
internal val GenreIcon.drawableRes: Int
    get() = when (this) {
        GenreIcon.DOCUMENTARY -> R.drawable.ic_genre_documentary
        GenreIcon.CRIME -> R.drawable.ic_genre_crime
        GenreIcon.SPORTS -> R.drawable.ic_tv_sports
        GenreIcon.ACTION -> R.drawable.ic_genre_action
        GenreIcon.COMEDY -> R.drawable.ic_genre_comedy
        GenreIcon.DRAMA -> R.drawable.ic_genre_drama
        GenreIcon.SCI_FI -> R.drawable.ic_genre_scifi
        GenreIcon.HORROR -> R.drawable.ic_genre_horror
        GenreIcon.ANIMATION -> R.drawable.ic_genre_animation
        GenreIcon.FAMILY -> R.drawable.ic_tv_kids
        GenreIcon.MUSIC -> R.drawable.ic_tv_music
        GenreIcon.NEWS -> R.drawable.ic_tv_news
        GenreIcon.GENERIC -> R.drawable.ic_genre_generic
    }

/**
 * Genre card of the "categories" page: an icon with the genre title underneath.
 * Focusable + clickable so it works with touch and Android TV D-Pad focus.
 */
@Composable
fun GenreCard(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) FOCUSED_SCALE else 1f,
        label = "genre_card_focus_scale",
    )
    val iconRes = remember(genre.title) { GenreIconRules.iconFor(genre.title).drawableRes }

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
            .padding(horizontal = 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(ICON_SIZE),
        )
        Text(
            text = genre.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}
