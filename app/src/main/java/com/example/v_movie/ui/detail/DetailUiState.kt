package com.example.v_movie.ui.detail

import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.Season

data class DetailUiState(
    val isLoading: Boolean = true,
    val detail: MediaDetail? = null,
    val isFavorite: Boolean = false,
    val seasons: List<Season> = emptyList(),
    val isLoadingSeasons: Boolean = false,
    val seasonsError: Boolean = false,
    val selectedSeasonIndex: Int = 0,
) {
    val notFound: Boolean get() = !isLoading && detail == null

    val selectedSeason: Season? get() = seasons.getOrNull(selectedSeasonIndex)
}
