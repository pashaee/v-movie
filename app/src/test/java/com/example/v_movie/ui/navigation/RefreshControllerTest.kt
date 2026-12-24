package com.example.v_movie.ui.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
}
