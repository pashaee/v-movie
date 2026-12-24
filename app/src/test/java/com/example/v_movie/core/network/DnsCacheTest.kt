package com.example.v_movie.core.network

import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.net.InetAddress

class DnsCacheTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val firstAddress = InetAddress.getByName("10.0.0.1")
    private val secondAddress = InetAddress.getByName("10.0.0.2")
    private val staleAddress = InetAddress.getByName("10.9.9.9")

    @Test
    fun `fresh memory entry answers without calling the upstream resolver`() {
        var upstreamCalls = 0
        var now = 1_000L
        val dns = CachedDns(
            upstream = Dns { upstreamCalls++; listOf(firstAddress) },
            now = { now },
        )

        assertEquals(listOf(firstAddress), dns.lookup("example.com"))
        assertEquals(listOf(firstAddress), dns.lookup("EXAMPLE.com"))
        assertEquals(1, upstreamCalls)

        now += 1_000L
        assertEquals(listOf(firstAddress), dns.lookup("example.com"))
        assertEquals(1, upstreamCalls)
    }

    @Test
    fun `expired memory entry is resolved again and refreshed`() {
        var upstreamCalls = 0
        var now = 1_000L
        val dns = CachedDns(
            upstream = Dns {
                upstreamCalls += 1
                if (upstreamCalls == 1) listOf(firstAddress) else listOf(secondAddress)
            },
            now = { now },
            ttlMs = 1_000L,
        )

        assertEquals(listOf(firstAddress), dns.lookup("example.com"))
        now += 2_000L
        assertEquals(listOf(secondAddress), dns.lookup("example.com"))
        assertEquals(2, upstreamCalls)
    }

    @Test
    fun `failed upstream serves the stale entry inside the stale window`() {
        var now = 1_000L
        var fail = false
        val dns = CachedDns(
            upstream = Dns {
                if (fail) throw IOException("dns blocked")
                listOf(staleAddress)
            },
            now = { now },
            ttlMs = 1_000L,
            maxStaleMs = 10_000L,
        )

        assertEquals(listOf(staleAddress), dns.lookup("example.com"))
        fail = true
        now += 5_000L
        assertEquals(listOf(staleAddress), dns.lookup("example.com"))
    }

    @Test
    fun `failed upstream without a usable stale entry propagates the error`() {
        var now = 1_000L
        var fail = false
        val dns = CachedDns(
            upstream = Dns {
                if (fail) throw IOException("dns blocked")
                listOf(staleAddress)
            },
            now = { now },
            ttlMs = 1_000L,
            maxStaleMs = 1_000L,
        )

        dns.lookup("example.com")
        fail = true
        now += 60_000L
        var thrown = false
        try {
            dns.lookup("example.com")
        } catch (expected: IOException) {
            thrown = true
        }
        assertTrue(thrown)
    }

    @Test
    fun `disk cache survives a new instance and is promoted to memory`() {
        val file = temporaryFolder.newFile("dns_cache.txt")
        var now = 1_000L
        val first = CachedDns(
            upstream = Dns { listOf(firstAddress) },
            disk = DnsDiskStore(file),
            now = { now },
        )
        first.lookup("example.com")

        var upstreamCalls = 0
        val second = CachedDns(
            upstream = Dns { upstreamCalls++; listOf(secondAddress) },
            disk = DnsDiskStore(file),
            now = { now },
        )
        assertEquals(listOf(firstAddress), second.lookup("example.com"))
        assertEquals(0, upstreamCalls)
    }

    @Test
    fun `memory cache is bounded and evicts the least recently used host`() {
        var upstreamCalls = 0
        val dns = CachedDns(
            upstream = Dns { upstreamCalls++; listOf(firstAddress) },
            maxEntries = 2,
        )
        dns.lookup("a.example")
        dns.lookup("b.example")
        // Touch "a" again so "b" becomes the least recently used entry.
        dns.lookup("a.example")
        dns.lookup("c.example")
        assertEquals(3, upstreamCalls)

        dns.lookup("a.example")
        assertEquals(3, upstreamCalls)
        dns.lookup("b.example")
        assertEquals(4, upstreamCalls)
    }

    @Test
    fun `disk cache keeps the entries with the furthest expiry`() {
        val store = DnsDiskStore(temporaryFolder.newFile("bounded.txt"), maxEntries = 2)
        store.write(DnsCacheEntry("a.example", listOf("1.1.1.1"), expiresAt = 100L))
        store.write(DnsCacheEntry("b.example", listOf("1.1.1.1"), expiresAt = 300L))
        store.write(DnsCacheEntry("c.example", listOf("1.1.1.1"), expiresAt = 200L))

        assertEquals(null, store.read("a.example"))
        assertEquals("c.example", store.read("c.example")?.host)
        assertTrue(store.read("b.example") != null)
    }

    @Test
    fun `stale disk entry is used when the upstream fails after a restart`() {
        val file = temporaryFolder.newFile("stale.txt")
        var now = 1_000L
        CachedDns(
            upstream = Dns { listOf(firstAddress) },
            disk = DnsDiskStore(file),
            now = { now },
            ttlMs = 1_000L,
        ).lookup("example.com")

        now += 5_000L
        val restarted = CachedDns(
            upstream = Dns { throw IOException("offline") },
            disk = DnsDiskStore(file),
            now = { now },
            ttlMs = 1_000L,
            maxStaleMs = 60_000L,
        )
        assertEquals(listOf(firstAddress), restarted.lookup("example.com"))
    }

    @Test
    fun `clear drops the memory entries so the next lookup resolves again`() {
        var upstreamCalls = 0
        val dns = CachedDns(upstream = Dns { upstreamCalls++; listOf(firstAddress) })

        assertEquals(listOf(firstAddress), dns.lookup("example.com"))
        assertEquals(1, upstreamCalls)

        dns.clear()

        assertEquals(listOf(firstAddress), dns.lookup("example.com"))
        assertEquals(2, upstreamCalls)
    }
}
