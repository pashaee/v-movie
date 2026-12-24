package com.example.v_movie.ui.home.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.v_movie.R

private val TelegramBlue = Color(0xFF229ED9)
private val CategoriesIndigo = Color(0xFF5C6BC0)
private val FavoritesTeal = Color(0xFF26C6DA)
private val RefreshAmber = Color(0xFFFFB300)
private val OnAccent = Color(0xFF1B1B1F)
private const val FOCUSED_SCALE = 1.03f

/** Side drawer entries in their fixed display order. */
enum class DrawerEntry { FAVORITES, CATEGORIES, TELEGRAM, REFRESH }

/**
 * Side drawer content: exactly four entries in a fixed order â€” "Favorites" (heart icon),
 * "Categories" (the genre grid), the blue Telegram card and the amber refresh action.
 * No login/account/subscription entries on purpose.
 */
@Composable
fun HomeDrawerContent(
    onTelegramClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onCategoriesClick: () -> Unit,
    onRefreshClick: () -> Unit,
) {
    ModalDrawerSheet {
        Spacer(Modifier.height(16.dp))

        DrawerEntry.entries.forEachIndexed { index, entry ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            when (entry) {
                DrawerEntry.FAVORITES -> DrawerEntryCard(
                    title = stringResource(R.string.section_favorites),
                    iconRes = R.drawable.ic_favorite,
                    background = FavoritesTeal,
                    contentColor = OnAccent,
                    iconSize = 28,
                    onClick = onFavoritesClick,
                )

                DrawerEntry.CATEGORIES -> DrawerEntryCard(
                    title = stringResource(R.string.menu_categories),
                    iconRes = R.drawable.ic_categories,
                    background = CategoriesIndigo,
                    contentColor = Color.White,
                    iconSize = 28,
                    onClick = onCategoriesClick,
                )

                DrawerEntry.TELEGRAM -> DrawerEntryCard(
                    title = stringResource(R.string.menu_telegram_title),
                    iconRes = R.drawable.ic_telegram,
                    background = TelegramBlue,
                    contentColor = Color.White,
                    iconSize = 32,
                    onClick = onTelegramClick,
                )

                DrawerEntry.REFRESH -> DrawerEntryCard(
                    title = stringResource(R.string.action_refresh),
                    iconRes = R.drawable.ic_refresh,
                    background = RefreshAmber,
                    contentColor = OnAccent,
                    iconSize = 28,
                    onClick = onRefreshClick,
                )
            }
        }
    }
}

@Composable
private fun DrawerEntryCard(
    title: String,
    @DrawableRes iconRes: Int,
    background: Color,
    contentColor: Color,
    iconSize: Int,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) FOCUSED_SCALE else 1f,
        label = "drawer_entry_focus_scale",
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = background,
        contentColor = contentColor,
        border = BorderStroke(2.dp, if (focused) Color.White else Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // Single focus/pointer target (clickable provides focus); the observer sits before it.
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
