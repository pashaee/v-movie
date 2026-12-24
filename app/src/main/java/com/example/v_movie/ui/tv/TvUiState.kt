package com.example.v_movie.ui.tv

import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.TvCategory

/**
 * State of the TV tab. [selectedCategory] == null shows the nine category cards of
 * [TvCategory]; once a card is chosen the channel list of that category (cache, filter and
 * search) is shown.
 */
data class TvUiState(
    val categories: List<TvCategory> = TvCategory.ordered,
    val selectedCategory: TvCategory? = null,
    val channels: List<Channel> = emptyList(),
    val totalCount: Int = 0,
    val groups: List<String> = emptyList(),
    val selectedGroup: String? = null,
    val query: String = "",
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isRemoteSearching: Boolean = false,
    val fromCache: Boolean = false,
    val error: Boolean = false,
)
