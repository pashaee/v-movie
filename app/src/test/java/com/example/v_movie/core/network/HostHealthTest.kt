package com.example.v_movie.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostHealthTest {

    private var now = 1_000L
    private val health = HostHealth(now = { now }, cooldownMs = 60_000L)

    @Test
    fun `healthy hosts keep their original order`() {
        assertEquals(
            listOf("a.example", "b.example", "c.example"),
            health.prioritize(listOf("a.example", "b.example", "c.example")),
        )
        assertFalse(health.isCoolingDown("a.example"))
    }

    @Test
    fun `a failed host is put on cooldown and offered last`() {
        health.markFailed("a.example")

        assertTrue(health.isCoolingDown("a.example"))
        assertEquals(
            listOf("b.example", "c.example", "a.example"),
            health.prioritize(listOf("a.example", "b.example", "c.example")),
        )
    }

    @Test
    fun `cooldown expires after the configured window`() {
        health.markFailed("a.example")
        now += 60_000L + 1L

        assertFalse(health.isCoolingDown("a.example"))
        assertEquals(
            listOf("a.example", "b.example"),
            health.prioritize(listOf("a.example", "b.example")),
        )
    }

    @Test
    fun `marking a host healthy clears its cooldown and ignores case and whitespace`() {
        health.markFailed("a.example")

        health.markHealthy(" A.EXAMPLE ")

        assertFalse(health.isCoolingDown("a.example"))
    }

    @Test
    fun `blank hosts are ignored`() {
        health.markFailed("  ")
        health.markHealthy("")

        assertFalse(health.isCoolingDown(""))
        assertEquals(listOf("a.example"), health.prioritize(listOf("a.example")))
    }
}
