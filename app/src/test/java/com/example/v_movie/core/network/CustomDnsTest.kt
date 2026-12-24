package com.example.v_movie.core.network

import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress

class CustomDnsTest {

    private val systemAddress: InetAddress = InetAddress.getByAddress(byteArrayOf(10, 0, 0, 1))
    private val customAddress: InetAddress = InetAddress.getByAddress(byteArrayOf(1, 2, 3, 4))
    private val server: InetAddress = InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8))

    @Test
    fun `query packet contains header, labels, type A and class IN`() {
        val query = DnsMessage.buildQuery("example.com", id = 0x1234)

        assertEquals(0x12, query[0].toInt() and 0xFF)
        assertEquals(0x34, query[1].toInt() and 0xFF)
        assertEquals(0x01, query[2].toInt() and 0xFF) // recursion desired flag high byte
        assertEquals(0x01, query[5].toInt() and 0xFF) // QDCOUNT = 1
        assertEquals(7, query[12].toInt()) // first label length "example"
        assertEquals(3, query[20].toInt()) // second label length "com"
        assertEquals(0, query[24].toInt()) // root label terminator
        assertEquals(1, query[26].toInt()) // QTYPE A low byte
        assertEquals(1, query[28].toInt()) // QCLASS IN low byte
        assertEquals(29, query.size)
    }

    @Test
    fun `parser extracts A record addresses from a compressed response`() {
        val response = responseWithAddresses(id = 0x1234, addresses = listOf(byteArrayOf(1, 2, 3, 4)))

        val parsed = DnsMessage.parseAddresses(response, expectedId = 0x1234)

        assertEquals(listOf(customAddress), parsed)
    }

    @Test
    fun `parser ignores responses with mismatched id or error rcode`() {
        val response = responseWithAddresses(id = 0x1234, addresses = listOf(byteArrayOf(1, 2, 3, 4)))

        assertTrue(DnsMessage.parseAddresses(response, expectedId = 0x9999).isEmpty())
        assertTrue(
            DnsMessage.parseAddresses(
                responseWithAddresses(id = 0x1234, addresses = emptyList(), rcode = 3),
                expectedId = 0x1234,
            ).isEmpty(),
        )
        assertTrue(DnsMessage.parseAddresses(byteArrayOf(1, 2), 0x1234).isEmpty())
    }

    @Test
    fun `custom resolver result is used and system dns is not called`() {
        var systemCalls = 0
        val dns = CustomDns(
            servers = listOf(server),
            system = Dns { systemCalls++; listOf(systemAddress) },
            udpQuery = { _, _, _ -> listOf(customAddress) },
        )

        assertEquals(listOf(customAddress), dns.lookup("example.com"))
        assertEquals(0, systemCalls)
    }

    @Test
    fun `failing resolver falls back to system dns`() {
        var systemCalls = 0
        val dns = CustomDns(
            servers = listOf(server),
            system = Dns { systemCalls++; listOf(systemAddress) },
            udpQuery = { _, _, _ -> throw IOException("udp blocked") },
        )

        assertEquals(listOf(systemAddress), dns.lookup("example.com"))
        assertEquals(1, systemCalls)
    }

    @Test
    fun `empty resolver answer falls back to system dns`() {
        val dns = CustomDns(
            servers = listOf(server),
            system = Dns { listOf(systemAddress) },
            udpQuery = { _, _, _ -> emptyList() },
        )

        assertEquals(listOf(systemAddress), dns.lookup("example.com"))
    }

    @Test
    fun `no custom servers goes straight to system dns`() {
        val dns = CustomDns(
            servers = emptyList(),
            system = Dns { listOf(systemAddress) },
            udpQuery = { _, _, _ -> error("must not be called") },
        )

        assertEquals(listOf(systemAddress), dns.lookup("example.com"))
    }

    @Test
    fun `default resolver uses cloudflare then google`() {
        assertEquals(listOf("1.1.1.1", "8.8.8.8"), CustomDns.DEFAULT_SERVERS)
        assertEquals("1.1.1.1", CustomDns.PRIMARY_SERVER)
        assertEquals("8.8.8.8", CustomDns.SECONDARY_SERVER)
        assertTrue(CustomDns.DEFAULT_TIMEOUT_MS in 1..3_000)
        assertEquals(2, CustomDns.default().let { CustomDns.DEFAULT_SERVERS.size })
    }

    /** Builds a DNS answer packet with one question and [addresses] A records using a pointer. */
    private fun responseWithAddresses(
        id: Int,
        addresses: List<ByteArray>,
        rcode: Int = 0,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        out.write((id shr 8) and 0xFF)
        out.write(id and 0xFF)
        out.write(0x81) // response + recursion available
        out.write(0x80 or (rcode and 0x0F))
        out.write(0); out.write(1) // QDCOUNT
        out.write(0); out.write(addresses.size) // ANCOUNT
        out.write(0); out.write(0)
        out.write(0); out.write(0)
        // Question: example.com A IN
        for (label in listOf("example", "com")) {
            val bytes = label.toByteArray()
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        out.write(0); out.write(1)
        out.write(0); out.write(1)
        // Answers with name pointer 0xC00C -> offset 12
        for (address in addresses) {
            out.write(0xC0); out.write(0x0C)
            out.write(0); out.write(1) // TYPE A
            out.write(0); out.write(1) // CLASS IN
            out.write(0); out.write(0); out.write(0); out.write(60) // TTL
            out.write(0); out.write(address.size) // RDLENGTH
            out.write(address)
        }
        return out.toByteArray()
    }
}
