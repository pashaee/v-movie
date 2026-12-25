package com.example.v_movie.ui.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.ChannelSource
import com.example.v_movie.domain.model.TvCategory
import com.example.v_movie.domain.model.groupNames
import com.example.v_movie.domain.model.isPersianSpeaking
import com.example.v_movie.domain.model.mergeChannels
import com.example.v_movie.domain.usecase.GetCachedChannelsUseCase
import com.example.v_movie.domain.usecase.GetChannelsUseCase
import com.example.v_movie.domain.usecase.SearchChannelsUseCase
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
 * Live TV state holder. Starts on the nine category cards; picking a card loads the M3U
 * playlist of that category (cache-first, per-category Room cache) merged with API search
 * channels, plus quick local filtering by name and group.
 */
@HiltViewModel
class LiveTvViewModel @Inject constructor(
    private val getChannels: GetChannelsUseCase,
    private val getCachedChannels: GetCachedChannelsUseCase,
    private val searchChannels: SearchChannelsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TvUiState())
    val uiState: StateFlow<TvUiState> = _uiState.asStateFlow()

    private var playlistChannels: List<Channel> = emptyList()
    private var remoteChannels: List<Channel> = emptyList()
    private var channelsJob: Job? = null
    private var searchJob: Job? = null

    /** Category card tapped: show the channel list of that category. */
    fun onCategorySelected(category: TvCategory) {
        if (_uiState.value.selectedCategory == category) return
        channelsJob?.cancel()
        searchJob?.cancel()
        playlistChannels = emptyList()
        remoteChannels = emptyList()
        _uiState.update {
            it.copy(
                selectedCategory = category,
                channels = emptyList(),
                totalCount = 0,
                groups = emptyList(),
                selectedGroup = null,
                query = "",
                isLoading = true,
                isRefreshing = false,
                isRemoteSearching = false,
                fromCache = false,
                error = false,
            )
        }
        paintCachedChannels(category)
        loadChannels(category, forceRefresh = false)
    }

    /** Back from the channel list: returns to the nine category cards. */
    fun onCategoryCleared() {
        channelsJob?.cancel()
        searchJob?.cancel()
        playlistChannels = emptyList()
        remoteChannels = emptyList()
        _uiState.update {
            it.copy(
                selectedCategory = null,
                channels = emptyList(),
                totalCount = 0,
                groups = emptyList(),
                selectedGroup = null,
                query = "",
                isLoading = false,
                isRefreshing = false,
                isRemoteSearching = false,
                fromCache = false,
                error = false,
            )
        }
    }

    fun onQueryChange(query: String) {
        if (_uiState.value.selectedCategory == null) return
        _uiState.update { it.copy(query = query) }
        // Results of the previous query must never be shown for the new one.
        remoteChannels = emptyList()
        publishVisibleChannels()
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(isRemoteSearching = false) }
            return
        }
        val category = _uiState.value.selectedCategory ?: return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            _uiState.update { it.copy(isRemoteSearching = true) }
            searchChannels(query).onSuccess { channels ->
                if (_uiState.value.selectedCategory == category) remoteChannels = channels
            }.onFailure {
                remoteChannels = emptyList()
            }
            _uiState.update { it.copy(isRemoteSearching = false) }
            publishVisibleChannels()
        }
    }

    fun onGroupSelected(group: String?) {
        _uiState.update { it.copy(selectedGroup = group) }
        publishVisibleChannels()
    }

    fun onRefresh() {
        val category = _uiState.value.selectedCategory
        if (category == null) {
            // On the category grid there is nothing to reload; finish the drawer refresh.
            _uiState.update { it.copy(isRefreshing = false) }
            return
        }
        // Synchronous flag so the drawer refresh snackbar can detect completion.
        _uiState.update { it.copy(isRefreshing = true) }
        loadChannels(category, forceRefresh = true)
        val query = _uiState.value.query
        if (query.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                searchChannels(query).onSuccess { channels ->
                    if (_uiState.value.selectedCategory == category) remoteChannels = channels
                }.onFailure {
                    remoteChannels = emptyList()
                }
                publishVisibleChannels()
            }
        }
    }

    private fun paintCachedChannels(category: TvCategory) {
        viewModelScope.launch {
            val cached = getCachedChannels(category)
            if (cached.isNotEmpty() && _uiState.value.selectedCategory == category &&
                playlistChannels.isEmpty()
            ) {
                playlistChannels = cached
                _uiState.update { it.copy(isLoading = false, fromCache = true, error = false) }
                publishVisibleChannels()
            }
        }
    }

    private fun loadChannels(category: TvCategory, forceRefresh: Boolean) {
        channelsJob?.cancel()
        channelsJob = viewModelScope.launch {
            if (playlistChannels.isEmpty()) {
                _uiState.update { it.copy(isLoading = true, error = false) }
            }
            getChannels(category, forceRefresh).fold(
                onSuccess = { list ->
                    if (_uiState.value.selectedCategory != category) return@fold
                    playlistChannels = list.channels
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            fromCache = list.fromCache,
                            error = false,
                        )
                    }
                    publishVisibleChannels()
                },
                onFailure = {
                    if (_uiState.value.selectedCategory != category) return@fold
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = state.channels.isEmpty(),
                        )
                    }
                },
            )
        }
    }

    private fun publishVisibleChannels() {
        val state = _uiState.value
        // API search is language agnostic: inside the Persian category only Persian-speaking
        // search results may appear next to the (already Persian) playlist.
        val remote = if (state.selectedCategory == TvCategory.PERSIAN) {
            remoteChannels.filter { it.isPersianSpeaking() }
        } else {
            remoteChannels
        }
        val merged = mergeChannels(remote, playlistChannels)
        val query = state.query.trim()
        // Combined `A;B` groups become separate chips; the selection must always be one of them.
        val groups = playlistChannels
            .flatMap { it.groupNames() }
            .distinct()
            .sorted()
            .take(MAX_GROUP_CHIPS)
        val selectedGroup = state.selectedGroup?.takeIf { it in groups }
        val visible = merged.filter { channel ->
            val matchesGroup = selectedGroup == null || selectedGroup in channel.groupNames()
            val matchesQuery = query.isEmpty() ||
                channel.source == ChannelSource.SEARCH ||
                channel.name.contains(query, ignoreCase = true) ||
                channel.groupNames().any { it.contains(query, ignoreCase = true) }
            matchesGroup && matchesQuery
        }

        _uiState.update {
            it.copy(
                channels = visible,
                totalCount = merged.size,
                groups = groups,
                selectedGroup = selectedGroup,
            )
        }
    }

    internal companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
        const val MAX_GROUP_CHIPS = 30
    }
}
