package com.example.v_movie.ui.genres

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
 * State holder of the "categories" page opened from the side drawer: loads every genre of
 * `genre/all` (TTL cached in Room) and keeps the grid state.
 */
@HiltViewModel
class GenresViewModel @Inject constructor(
    private val getGenres: GetGenresUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GenresUiState())
    val uiState: StateFlow<GenresUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onRetry() = load()

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, error = false) }
        loadJob = viewModelScope.launch {
            getGenres(forceRefresh = false).fold(
                onSuccess = { genres ->
                    _uiState.update {
                        it.copy(genres = genres, isLoading = false, error = genres.isEmpty())
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoading = false, error = true) }
                },
            )
        }
    }
}
