package com.example.v_movie.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.usecase.SearchCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Debounced catalog search (movies + series).
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchCatalog: SearchCatalogUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()

        if (query.isBlank()) {
            _uiState.update {
                it.copy(results = emptyList(), isLoading = false, error = false, hasSearched = false)
            }
            return
        }

        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            runSearch(query)
        }
    }

    fun onRetry() {
        val query = _uiState.value.query
        if (query.isBlank()) return
        searchJob?.cancel()
        // Loading flag is set synchronously so the screen can reliably detect refresh completion.
        _uiState.update { it.copy(isLoading = true, error = false) }
        searchJob = viewModelScope.launch { runSearch(query) }
    }

    private suspend fun runSearch(query: String) {
        _uiState.update { it.copy(isLoading = true, error = false) }
        searchCatalog(query).fold(
            onSuccess = { movies ->
                _uiState.update {
                    it.copy(
                        results = movies,
                        isLoading = false,
                        error = false,
                        hasSearched = true,
                    )
                }
            },
            onFailure = {
                _uiState.update {
                    it.copy(results = emptyList(), isLoading = false, error = true, hasSearched = true)
                }
            },
        )
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 400L
    }
}
