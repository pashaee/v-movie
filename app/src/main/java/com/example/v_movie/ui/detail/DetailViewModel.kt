package com.example.v_movie.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.usecase.GetMediaDetailUseCase
import com.example.v_movie.domain.usecase.GetSeasonsUseCase
import com.example.v_movie.domain.usecase.ToggleFavoriteUseCase
import com.example.v_movie.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val getMediaDetail: GetMediaDetailUseCase,
    private val getSeasons: GetSeasonsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val mediaType: CatalogType = CatalogType.fromApi(savedStateHandle.get<String>(Routes.ARG_TYPE))
    private val mediaId: Int = savedStateHandle.get<Int>(Routes.ARG_ID) ?: INVALID_ID

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        loadDetail()
        observeFavorite()
    }

    fun onToggleFavorite() {
        val detail = _uiState.value.detail ?: return
        viewModelScope.launch {
            toggleFavorite(detail, favorite = !_uiState.value.isFavorite)
        }
    }

    fun onSeasonSelected(index: Int) {
        _uiState.update { it.copy(selectedSeasonIndex = index) }
    }

    fun onRetrySeasons() {
        loadSeasons(forceRefresh = true)
    }

    private fun loadDetail() {
        viewModelScope.launch {
            val detail = getMediaDetail(mediaId, mediaType)
            _uiState.update { it.copy(isLoading = false, detail = detail) }
            if (detail?.isSeries == true) {
                loadSeasons(forceRefresh = false)
            }
        }
    }

    private fun observeFavorite() {
        viewModelScope.launch {
            toggleFavorite.observeIsFavorite(FavoriteMedia.mediaKey(mediaType, mediaId))
                .collect { isFavorite -> _uiState.update { it.copy(isFavorite = isFavorite) } }
        }
    }

    private fun loadSeasons(forceRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSeasons = true, seasonsError = false) }
            getSeasons(mediaId, forceRefresh).fold(
                onSuccess = { seasons ->
                    _uiState.update {
                        it.copy(
                            seasons = seasons,
                            isLoadingSeasons = false,
                            seasonsError = false,
                            selectedSeasonIndex = 0,
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingSeasons = false, seasonsError = true) }
                },
            )
        }
    }

    private companion object {
        const val INVALID_ID = -1
    }
}
