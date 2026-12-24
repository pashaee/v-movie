package com.example.v_movie.ui.genres

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.model.CATALOG_PAGE_SIZE
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.GenrePageFilters
import com.example.v_movie.domain.model.GenrePageRules
import com.example.v_movie.domain.model.GenreSortOption
import com.example.v_movie.domain.usecase.GetCatalogPageUseCase
import com.example.v_movie.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Paginated list of one genre ("category detail"): every movie or series of the genre,
 * ordered by release year (newest first) by default or by IMDb rating, with a content-type
 * switch (movies / series) at the top of the page.
 */
@HiltViewModel
class GenreDetailViewModel @Inject constructor(
    private val getCatalogPage: GetCatalogPageUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val genreId: Int = savedStateHandle.get<Int>(Routes.ARG_GENRE_ID) ?: INVALID_GENRE
    val genreName: String = savedStateHandle.get<String>(Routes.ARG_GENRE_NAME).orEmpty()

    private val _uiState = MutableStateFlow(GenreDetailUiState())
    val uiState: StateFlow<GenreDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var appendJob: Job? = null

    init {
        loadFirstPage()
    }

    /** Dropdown 1: movies or series. */
    fun onTypeSelected(type: CatalogType) {
        if (type == _uiState.value.filters.type) return
        _uiState.update { it.copy(filters = it.filters.copy(type = type)) }
        loadFirstPage()
    }

    /** Dropdown 2: newest release year (default) or IMDb rating. */
    fun onSortSelected(sort: GenreSortOption) {
        if (sort == _uiState.value.filters.sort) return
        _uiState.update { it.copy(filters = it.filters.copy(sort = sort)) }
        loadFirstPage()
    }

    fun onRetry() = loadFirstPage()

    fun onRetryAppend() = appendNextPage()

    fun onLoadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isAppending || state.appendError || state.endReached) return
        if (state.movies.isEmpty()) return
        appendNextPage()
    }

    private fun loadFirstPage() {
        loadJob?.cancel()
        appendJob?.cancel()
        _uiState.update {
            it.copy(
                movies = emptyList(),
                page = 0,
                isLoading = true,
                isAppending = false,
                appendError = false,
                error = false,
                endReached = false,
                fromCache = false,
            )
        }
        loadJob = viewModelScope.launch { fetchPage(page = 0, append = false) }
    }

    private fun appendNextPage() {
        val nextPage = _uiState.value.page + 1
        appendJob?.cancel()
        appendJob = viewModelScope.launch {
            _uiState.update { it.copy(isAppending = true, appendError = false) }
            fetchPage(page = nextPage, append = true)
        }
    }

    private suspend fun fetchPage(page: Int, append: Boolean) {
        val filters = _uiState.value.filters
        val query = GenrePageRules.query(genreId = genreId, page = page, filters = filters)
        getCatalogPage(query).fold(
            onSuccess = { result ->
                _uiState.update { current ->
                    val merged = if (append) current.movies + result.movies else result.movies
                    val ordered = GenrePageRules.order(merged, filters.sort)
                        .distinctBy { movie -> "${movie.type.apiValue}_${movie.id}" }
                    current.copy(
                        movies = ordered,
                        page = page,
                        isLoading = false,
                        isAppending = false,
                        appendError = false,
                        error = false,
                        fromCache = current.fromCache || result.fromCache,
                        endReached = result.movies.size < CATALOG_PAGE_SIZE,
                    )
                }
            },
            onFailure = {
                _uiState.update { current ->
                    when {
                        append -> current.copy(isAppending = false, appendError = true)
                        current.movies.isEmpty() -> current.copy(isLoading = false, error = true)
                        else -> current.copy(isLoading = false)
                    }
                }
            },
        )
    }

    private companion object {
        const val INVALID_GENRE = -1
    }
}
