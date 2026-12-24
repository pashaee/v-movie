package com.example.v_movie.ui.navigation

import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Tiny bridge between the side drawer "Refresh" entry and the currently visible tab:
 * the drawer bumps [requests]; the active screen reloads its data and calls
 * [notifyRefreshCompleted] so the root snackbar can confirm completion.
 */
@Stable
class RefreshController {

    private val _requests = MutableStateFlow(0)
    val requests: StateFlow<Int> = _requests.asStateFlow()

    // replay = 1 so a completion emitted while the root collector is not attached
    // (for example during a recomposition) is still delivered once.
    private val _completed = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    val completed: SharedFlow<Unit> = _completed.asSharedFlow()

    fun requestRefresh() {
        _requests.update { it + 1 }
    }

    fun notifyRefreshCompleted() {
        _completed.tryEmit(Unit)
    }
}
