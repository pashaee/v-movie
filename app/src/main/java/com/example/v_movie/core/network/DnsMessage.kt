package com.example.v_movie.core.network

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress

/**
 * Minimal DNS wire-format encoder/decoder used by [CustomDns]:
 * builds an A-record query and extracts IPv4 addresses from the answer section.
 * Kept free of Android APIs so it can be unit tested on the JVM.
 */
object DnsMessage {

    private const val HEADER_SIZE = 12
    private const val FLAG_RECURSION_DESIRED = 0x0100
    private const val TYPE_A = 1
    private const val CLASS_IN = 1
    private const val RCODE_MASK = 0x0F
    private const val POINTER_MASK = 0xC0

    fun buildQuery(hostname: String, id: Int): ByteArray {
        val out = ByteArrayOutputStream()
        // Header: id, flags (standard query + recursion desired), QDCOUNT=1.
        writeShort(out, id and 0xFFFF)
        writeShort(out, FLAG_RECURSION_DESIRED)
        writeShort(out, 1)
        writeShort(out, 0)
        writeShort(out, 0)
        writeShort(out, 0)

        for (label in hostname.trim('.').split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            if (bytes.isEmpty() || bytes.size > 63) throw IOException("Invalid DNS label: $label")
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        writeShort(out, TYPE_A)
        writeShort(out, CLASS_IN)
        return out.toByteArray()
    }

    /**
     * Parses A records from a DNS response. Returns an empty list when the response does not
     * match [expectedId], has a non-zero RCODE or contains no IPv4 answers.
     */
    fun parseAddresses(response: ByteArray, expectedId: Int): List<InetAddress> {
        if (response.size < HEADER_SIZE) return emptyList()
        val id = readShort(response, 0)
        if (id != (expectedId and 0xFFFF)) return emptyList()

        val flags = readShort(response, 2)
        if (flags and RCODE_MASK != 0) return emptyList()

        val questionCount = readShort(response, 4)
        val answerCount = readShort(response, 6)
        var offset = HEADER_SIZE

        repeat(questionCount) {
            offset = skipName(response, offset)
            offset += 4 // QTYPE + QCLASS
            if (offset > response.size) return emptyList()
        }

        val addresses = ArrayList<InetAddress>()
        repeat(answerCount) {
            if (offset >= response.size) return addresses
            offset = skipName(response, offset)
            if (offset + 10 > response.size) return addresses
            val type = readShort(response, offset)
            val clazz = readShort(response, offset + 2)
            val dataLength = readShort(response, offset + 8)
            offset += 10
            if (offset + dataLength > response.size) return addresses
            if (type == TYPE_A && clazz == CLASS_IN && dataLength == 4) {
                val ip = response.copyOfRange(offset, offset + 4)
                addresses += InetAddress.getByAddress(ip)
            }
            offset += dataLength
        }
        return addresses
    }

    private fun skipName(data: ByteArray, start: Int): Int {
        var offset = start
        while (offset < data.size) {
            val length = data[offset].toInt() and 0xFF
            when {
                length == 0 -> return offset + 1
                length and POINTER_MASK == POINTER_MASK -> return offset + 2
                else -> offset += 1 + length
            }
        }
        return offset
    }

    private fun writeShort(out: ByteArrayOutputStream, value: Int) {
        out.write((value shr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun readShort(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
}
