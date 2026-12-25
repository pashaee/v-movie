package com.example.v_movie.ui.home.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.v_movie.R
import com.example.v_movie.core.device.LocalDeviceType
import com.example.v_movie.core.ui.component.RemoteImage
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.ui.home.HeroSpec
import kotlinx.coroutines.delay
import java.util.Locale

private const val HERO_HORIZONTAL_PADDING_DP = 12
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

    // Auto-scroll pauses while the user drags the pager (touch) or a slide holds D-Pad focus (TV),
    // and restarts its delay from scratch once both are released.
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var heroHasFocus by remember { mutableStateOf(false) }

    if (items.size > 1) {
        LaunchedEffect(pagerState, items.size, isDragged, heroHasFocus) {
            if (isDragged || heroHasFocus) return@LaunchedEffect
            while (true) {
                delay(HERO_AUTO_SCROLL_MS)
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    val deviceType = LocalDeviceType.current
    val spec = remember(deviceType) { HeroSpec.forDevice(deviceType) }
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.toFloat()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val slideWidth = (maxWidth - (HERO_HORIZONTAL_PADDING_DP * 2).dp).coerceAtLeast(0.dp)
        val heroHeight = spec.heightDp(slideWidth.value, screenHeightDp).dp
        val posterOnRight = HeroSpec.posterOnRight(deviceType, slideWidth.value)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { heroHasFocus = it.hasFocus },
        ) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = HERO_HORIZONTAL_PADDING_DP.dp),
                pageSpacing = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight),
            ) { page ->
                val movie = items[page]
                HeroSlide(
                    movie = movie,
                    height = heroHeight,
                    slideWidth = slideWidth,
                    posterOnRight = posterOnRight,
                    onClick = { onOpenDetail(movie.type, movie.id) },
                )
            }
            // Indicators live below the card so they never overlap text baked into the artwork.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.Center,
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
}

@Composable
private fun HeroSlide(
    movie: Movie,
    height: Dp,
    slideWidth: Dp,
    posterOnRight: Boolean,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) FOCUSED_SCALE else 1f,
        label = "hero_slide_focus_scale",
    )

    val artworkUrl = HeroSpec.artworkUrl(movie)
    val title = HeroSpec.title(movie)
    val cardBackground = MaterialTheme.colorScheme.surface
    val posterWidth = HeroSpec.posterWidthDp(slideWidth.value, height.value).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(cardBackground)
            // Single focus/pointer target (clickable provides focus); the observer sits before it.
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
    ) {
        // Split layout, always LTR: phone keeps poster-left/text-right, TV and large screens flip
        // to text-left/poster-right so the artwork sits on the natural right edge of the banner.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val poster: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(posterWidth)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        if (artworkUrl != null) {
                            // Full 2:3 poster column: one load, top-anchored so heads are never cut.
                            RemoteImage(
                                url = artworkUrl,
                                contentDescription = stringResource(R.string.poster_description, movie.title),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        // Soft, gradual fade into the dark card background, on the poster edge
                        // that touches the text panel (right edge on phone, left edge on TV).
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colorStops = HeroSpec.fadeStops(posterOnRight)
                                            .map { (position, alpha) ->
                                                position to cardBackground.copy(alpha = alpha)
                                            }
                                            .toTypedArray(),
                                    ),
                                ),
                        )
                    }
                }
                val textPanel: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = if (posterOnRight) 16.dp else 22.dp,
                                end = if (posterOnRight) 22.dp else 16.dp,
                            ),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // English title only: the API has a single `title` field, no Persian line.
                        title?.let { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                textAlign = TextAlign.Start,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        heroMeta(movie)?.let { meta ->
                            Spacer(modifier = Modifier.height(6.dp))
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
                if (posterOnRight) {
                    textPanel()
                    poster()
                } else {
                    poster()
                    textPanel()
                }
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
