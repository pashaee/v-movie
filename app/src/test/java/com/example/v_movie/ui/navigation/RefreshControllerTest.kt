package com.example.v_movie.ui.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshControllerTest {

    @Test
    fun `request refresh increments the counter for every drawer tap`() {
        val controller = RefreshController()

        assertEquals(0, controller.requests.value)
        controller.requestRefresh()
        controller.requestRefresh()

        assertEquals(2, controller.requests.value)
    }

    @Test
    fun `completed notification emits an event to the root snackbar`() = runTest {
        val controller = RefreshController()
        val awaiting = async { controller.completed.first() }

        controller.notifyRefreshCompleted()

        awaiting.await()
    }

    @Test
    fun `request and completion do not interfere with each other`() = runTest {
        val controller = RefreshController()
        val awaiting = async { controller.completed.first() }

        controller.requestRefresh()
        controller.notifyRefreshCompleted()

        awaiting.await()
        assertEquals(1, controller.requests.value)
    }

    @Test
    fun `a refresh request is consumed exactly once by the visible screen`() {
        val controller = RefreshController()

        assertNull(controller.consumePending())

        controller.requestRefresh()

        assertEquals(1, controller.consumePending())
        assertNull(controller.consumePending())
    }

    @Test
    fun `switching to another tab after a refresh never consumes the same request again`() {
        val controller = RefreshController()

        // The tab that was visible when the user tapped "Refresh" serves the request.
        controller.requestRefresh()
        assertEquals(1, controller.consumePending())

        // Home -> Movies: the new screen is composed with the same counter value, so it must
        // not reload its data again.
        assertNull(controller.consumePending())
        assertNull(controller.consumePending())
    }

    @Test
    fun `consecutive drawer taps are all served in order`() {
        val controller = RefreshController()

        controller.requestRefresh()
        controller.requestRefresh()
        controller.requestRefresh()

        assertEquals(3, controller.consumePending())
        assertNull(controller.consumePending())
    }

    @Test
    fun `a later refresh is served again after the previous one was consumed`() {
        val controller = RefreshController()

        controller.requestRefresh()
        assertEquals(1, controller.consumePending())

        controller.requestRefresh()
        assertEquals(2, controller.consumePending())
        assertNull(controller.consumePending())
    }
}
