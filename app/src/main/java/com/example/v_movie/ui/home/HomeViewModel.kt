package com.example.v_movie.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.usecase.GetHomeFeedUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Home feed state holder: hero carousel + rows (New in 2026 / latest movies / latest series /
 * latest animations / latest anime) and manual refresh from the side drawer.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeFeed: GetHomeFeedUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var feedJob: Job? = null

    init {
        loadFeed(forceGenres = false)
    }

    fun onRetry() = loadFeed(forceGenres = false)

    /**
     * Manual refresh (side drawer "Refresh"): clears caches on the server side by re-fetching
     * the catalog rows and force-refreshing the genre list.
     */
    fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        loadFeed(forceGenres = true)
    }

    private fun loadFeed(forceGenres: Boolean) {
        feedJob?.cancel()
        val hasContent = _uiState.value.rows.isNotEmpty() || _uiState.value.hero.isNotEmpty()
        feedJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !hasContent && !it.isRefreshing,
                    error = false,
                )
            }
            val feed = getHomeFeed(forceGenres)
            _uiState.update { state ->
                val empty = feed.hero.isEmpty() && feed.rows.isEmpty()
                state.copy(
                    hero = feed.hero,
                    rows = feed.rows,
                    isLoading = false,
                    isRefreshing = false,
                    error = empty,
                )
            }
        }
    }
}
