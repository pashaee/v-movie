package com.example.v_movie.ui.genres

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.v_movie.R
import com.example.v_movie.core.ui.component.ErrorState
import com.example.v_movie.core.ui.component.LoadingState

/** Three genre cards per row, as requested for the categories page. */
private const val GENRE_COLUMNS = 3
private const val GRID_SPACING_DP = 10

/**
 * "Categories" page opened from the side drawer: every genre of `genre/all` as a card
 * (icon + title), three per row. Tapping a card opens [GenreDetailScreen].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenresScreen(
    onBack: () -> Unit,
    onOpenGenre: (genreId: Int, genreName: String) -> Unit,
    viewModel: GenresViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.genres_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_home),
                            contentDescription = stringResource(R.string.action_home),
                        )
                    }
                },
            )
        },
        // The outer scaffold in VMovieNavHost handles the bottom bar inset.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(innerPadding))

            state.error -> ErrorState(onRetry = viewModel::onRetry, modifier = Modifier.padding(innerPadding))

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(GENRE_COLUMNS),
                contentPadding = PaddingValues(GRID_SPACING_DP.dp),
                horizontalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
                verticalArrangement = Arrangement.spacedBy(GRID_SPACING_DP.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .focusGroup(),
            ) {
                items(items = state.genres, key = { genre -> genre.id }) { genre ->
                    GenreCard(
                        genre = genre,
                        onClick = { onOpenGenre(genre.id, genre.title) },
                    )
                }
            }
        }
    }
}
