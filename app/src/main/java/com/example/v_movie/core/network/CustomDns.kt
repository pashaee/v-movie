package com.example.v_movie.core.network

import okhttp3.Dns
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Lightweight [Dns] that resolves A records directly against fast public resolvers
 * (Cloudflare 1.1.1.1 and Google 8.8.8.8) over UDP with a short timeout, then falls back
 * to [Dns.SYSTEM] when every custom resolver fails or the network blocks UDP/53.
 */
class CustomDns(
    private val servers: List<InetAddress>,
    private val timeoutMs: Int = DEFAULT_TIMEOUT_MS,
    private val system: Dns = Dns.SYSTEM,
    private val udpQuery: (InetAddress, String, Int) -> List<InetAddress> = { server, host, timeout ->
        queryUdp(server, host, timeout)
    },
) : Dns {

    override fun lookup(hostname: String): List<InetAddress> {
        for (server in servers) {
            val resolved = runCatching { udpQuery(server, hostname, timeoutMs) }
                .getOrDefault(emptyList())
            if (resolved.isNotEmpty()) return resolved
        }
        return system.lookup(hostname)
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 1_200
        const val DNS_PORT = 53
        private const val MAX_RESPONSE_BYTES = 512

        /** Preferred resolvers: Cloudflare 1.1.1.1 first, then Google 8.8.8.8. */
        const val PRIMARY_SERVER = "1.1.1.1"
        const val SECONDARY_SERVER = "8.8.8.8"

        /** Ordered custom resolvers used by [default]. */
        val DEFAULT_SERVERS: List<String> = listOf(PRIMARY_SERVER, SECONDARY_SERVER)

        fun default(): CustomDns = CustomDns(
            servers = DEFAULT_SERVERS.map { InetAddress.getByName(it) },
        )

        private fun queryUdp(server: InetAddress, hostname: String, timeoutMs: Int): List<InetAddress> {
            val id = (System.nanoTime() and 0xFFFF).toInt()
            val request = DnsMessage.buildQuery(hostname, id)
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                socket.send(DatagramPacket(request, request.size, server, DNS_PORT))
                val buffer = ByteArray(MAX_RESPONSE_BYTES)
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)
                return DnsMessage.parseAddresses(buffer.copyOf(response.length), id)
            }
        }
    }
}
