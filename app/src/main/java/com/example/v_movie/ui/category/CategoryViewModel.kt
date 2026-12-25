package com.example.v_movie.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.model.CATALOG_PAGE_SIZE
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CategoryFilters
import com.example.v_movie.domain.model.CategoryKind
import com.example.v_movie.domain.model.GenreIds
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.MovieSort
import com.example.v_movie.domain.model.filterItems
import com.example.v_movie.domain.model.findAnimeGenreId
import com.example.v_movie.domain.model.findAnimationGenreId
import com.example.v_movie.domain.model.toCatalogQuery
import com.example.v_movie.domain.usecase.GetCatalogPageUseCase
import com.example.v_movie.domain.usecase.GetGenresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Paginated list page for a [CategoryKind] (Movies / Series tabs and the "More >" pages).
 * Supports dropdown filters ([onSortSelected] / [onGenreSelected]) that rebuild the catalog
 * query (and therefore use a different Room cache key) and reload from page 0.
 */
@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val getCatalogPage: GetCatalogPageUseCase,
    private val getGenres: GetGenresUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryUiState())
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()

    private var kind: CategoryKind? = null
    private var genreIds: GenreIds = GenreIds()
    private var genresLoaded = false
    private var loadJob: Job? = null
    private var appendJob: Job? = null

    /**
     * Called by the screen with its category. Idempotent: repeated calls for the same kind
     * do not reload, a different kind resets filters and the page.
     */
    fun bind(newKind: CategoryKind) {
        if (kind == newKind) return
        kind = newKind
        genreIds = GenreIds()
        _uiState.value = CategoryUiState(kind = newKind, isLoading = true)
        loadFirstPage(loadGenres = true)
    }

    /** Dropdown: sort by newest (created) or IMDb rating. */
    fun onSortSelected(sort: MovieSort) {
        if (kind == null || sort == _uiState.value.sort) return
        _uiState.update { it.copy(sort = sort) }
        loadFirstPage(loadGenres = false)
    }

    /** Dropdown: genre filter (only shown on the Movies / Series lists). */
    fun onGenreSelected(genreId: Int) {
        if (kind == null || genreId == _uiState.value.genreId) return
        _uiState.update { it.copy(genreId = genreId) }
        loadFirstPage(loadGenres = false)
    }

    fun onRetry() {
        if (kind != null) loadFirstPage(loadGenres = !genresLoaded)
    }

    fun onRetryAppend() = appendNextPage()

    fun onLoadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isAppending || state.appendError || state.endReached) return
        if (state.movies.isEmpty()) return
        appendNextPage()
    }

    private fun loadFirstPage(loadGenres: Boolean) {
        val currentKind = kind ?: return
        loadJob?.cancel()
        appendJob?.cancel()
        // Loading flag is set synchronously so screens can reliably detect refresh completion.
        _uiState.update {
            it.copy(
                kind = currentKind,
                isLoading = true,
                isAppending = false,
                appendError = false,
                error = false,
                movies = emptyList(),
                page = 0,
                endReached = false,
                fromCache = false,
            )
        }
        loadJob = viewModelScope.launch {
            if (loadGenres) resolveGenres()
            fetchPage(page = 0, append = false)
        }
    }

    private suspend fun resolveGenres() {
        val genres = getGenres(forceRefresh = false).getOrDefault(emptyList())
        genresLoaded = true
        genreIds = GenreIds(
            animation = findAnimationGenreId(genres),
            anime = findAnimeGenreId(genres),
        )
        _uiState.update { it.copy(genres = genres) }
    }

    private suspend fun fetchPage(page: Int, append: Boolean) {
        val currentKind = kind ?: return
        val state = _uiState.value
        val filters = CategoryFilters(
            sort = state.sort,
            genreId = if (currentKind.supportsGenreMenu) state.genreId else CatalogQuery.NO_GENRE,
        )
        var pageToLoad = page
        var skippedPages = 0
        while (true) {
            val outcome = getCatalogPage(currentKind.toCatalogQuery(pageToLoad, filters, genreIds))
            val result = outcome.getOrNull()
            if (result == null) {
                _uiState.update { current ->
                    when {
                        append -> current.copy(isAppending = false, appendError = true)
                        current.movies.isEmpty() -> current.copy(isLoading = false, error = true)
                        else -> current.copy(isLoading = false)
                    }
                }
                return
            }
            val items = currentKind.filterItems(result.movies)
                .distinctBy { it.uniqueKey() }
            val serverEnd = result.movies.size < CATALOG_PAGE_SIZE
            // A full server page that the client-side filter emptied (e.g. no 2026 item in it)
            // must not look like the end of the list: skip ahead, but only a bounded number of
            // pages so a rare filter can never trigger an endless request loop.
            if (items.isEmpty() && !serverEnd && skippedPages < MAX_FILTERED_PAGE_SKIPS) {
                skippedPages++
                pageToLoad++
                continue
            }
            _uiState.update { current ->
                val merged = if (append) {
                    (current.movies + items).distinctBy { it.uniqueKey() }
                } else {
                    items
                }
                current.copy(
                    movies = merged,
                    page = pageToLoad,
                    isLoading = false,
                    isAppending = false,
                    appendError = false,
                    error = false,
                    fromCache = current.fromCache || result.fromCache,
                    endReached = serverEnd || items.isEmpty(),
                )
            }
            return
        }
    }

    private fun appendNextPage() {
        val nextPage = _uiState.value.page + 1
        appendJob?.cancel()
        appendJob = viewModelScope.launch {
            _uiState.update { it.copy(isAppending = true, appendError = false) }
            fetchPage(page = nextPage, append = true)
        }
    }
}

/** Max consecutive fully-filtered server pages skipped while loading one logical page. */
private const val MAX_FILTERED_PAGE_SKIPS = 4

private fun Movie.uniqueKey(): String = "${type.apiValue}_$id"
