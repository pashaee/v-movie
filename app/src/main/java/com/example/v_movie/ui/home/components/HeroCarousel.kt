package com.example.v_movie.ui.home.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.core.ui.component.RemoteImage
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Movie
import kotlinx.coroutines.delay
import java.util.Locale

private const val HERO_HEIGHT_RATIO = 0.38f
private const val HERO_HEIGHT_MIN_DP = 180
private const val HERO_HEIGHT_MAX_DP = 300
private const val HERO_AUTO_SCROLL_MS = 5_000L
private const val FOCUSED_SCALE = 1.02f

/**
 * Auto-sliding hero carousel of the newest high-rated movies/series.
 * Tapping a slide opens the detail screen directly.
 */
@Composable
fun HeroCarousel(
    items: List<Movie>,
    onOpenDetail: (CatalogType, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })

    if (items.size > 1) {
        LaunchedEffect(pagerState, items.size) {
            while (true) {
                delay(HERO_AUTO_SCROLL_MS)
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroHeight = (maxWidth * HERO_HEIGHT_RATIO)
            .coerceIn(HERO_HEIGHT_MIN_DP.dp, HERO_HEIGHT_MAX_DP.dp)
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            pageSpacing = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight),
        ) { page ->
            val movie = items[page]
            HeroSlide(
                movie = movie,
                height = heroHeight,
                onClick = { onOpenDetail(movie.type, movie.id) },
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(items.size) { index ->
                val selected = index == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (selected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                        ),
                )
            }
        }
    }
}

@Composable
private fun HeroSlide(
    movie: Movie,
    height: Dp,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) FOCUSED_SCALE else 1f,
        label = "hero_slide_focus_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            // Single focus/pointer target (clickable provides focus); the observer sits before it.
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
    ) {
        RemoteImage(
            url = movie.coverUrl ?: movie.posterUrl,
            contentDescription = stringResource(R.string.poster_description, movie.title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Dark bottom gradient keeps the title readable over bright covers.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 14.dp, bottom = 22.dp),
        ) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            heroMeta(movie)?.let { meta ->
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun heroMeta(movie: Movie): String? = when {
    movie.year != null && movie.imdb != null -> stringResource(
        R.string.movie_meta,
        movie.year.toString(),
        String.format(Locale.US, "%.1f", movie.imdb),
    )
    movie.year != null -> movie.year.toString()
    movie.imdb != null -> String.format(Locale.US, "%.1f", movie.imdb)
    else -> null
}
