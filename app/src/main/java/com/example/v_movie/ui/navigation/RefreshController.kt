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
 *
 * A request is served exactly once through [consumePending]: every screen calls it from a
 * `LaunchedEffect` keyed on [requests], so entering another tab afterwards (the new screen is
 * composed with the same counter value) never triggers an extra reload, while consecutive
 * drawer taps are all served in order.
 */
@Stable
class RefreshController {

    private val _requests = MutableStateFlow(0)
    val requests: StateFlow<Int> = _requests.asStateFlow()

    // replay = 1 so a completion emitted while the root collector is not attached
    // (for example during a recomposition) is still delivered once.
    private val _completed = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    val completed: SharedFlow<Unit> = _completed.asSharedFlow()

    private val lock = Any()
    private var consumedRequests = 0

    fun requestRefresh() {
        _requests.update { it + 1 }
    }

    /**
     * Returns the id of the newest unhandled refresh request and marks it as handled, or `null`
     * when there is nothing left to do: no request was ever issued, or the request was already
     * served by the screen that was visible when the user tapped "Refresh".
     */
    fun consumePending(): Int? = synchronized(lock) {
        val latest = _requests.value
        if (latest > consumedRequests) {
            consumedRequests = latest
            latest
        } else {
            null
        }
    }

    fun notifyRefreshCompleted() {
        _completed.tryEmit(Unit)
    }
}
