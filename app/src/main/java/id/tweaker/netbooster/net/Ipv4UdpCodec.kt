package id.tweaker.netbooster.net

import java.nio.ByteBuffer

/**
 * Pure-JVM IPv4/UDP packet builder and RFC 1071 / RFC 768 checksum calculator
 * used by the local split-route TUN DNS forwarder.
 */
object Ipv4UdpCodec {

    const val IPV4_HEADER_LEN = 20
    const val UDP_HEADER_LEN = 8
    const val PROTOCOL_UDP = 17

    /**
     * Computes the 16-bit ones'-complement checksum over [data] from [offset] for [length] bytes.
     */
    fun computeOnesComplementChecksum(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        var sum = 0
        var i = offset
        val endEven = offset + (length and 0xFFFE)
        while (i < endEven) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if ((length and 1) != 0) {
            sum += (data[endEven].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    /**
     * Computes the RFC 768 UDP checksum including the 12-byte IPv4 pseudo-header.
     * Per RFC 768, if the calculated checksum folds to `0x0000`, `0xFFFF` (`CSUM_MANGLED_0`)
     * is returned because `0x0000` denotes an unchecksummed datagram.
     */
    fun computeUdpIpv4Checksum(
        srcIp: ByteArray,
        dstIp: ByteArray,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray
    ): Int {
        val udpLen = UDP_HEADER_LEN + payload.size
        var sum = 0

        // IPv4 pseudo-header: srcIp (4B), dstIp (4B), zero + protocol (2B), UDP length (2B)
        for (i in 0 until 4 step 2) {
            sum += ((srcIp[i].toInt() and 0xFF) shl 8) or (srcIp[i + 1].toInt() and 0xFF)
            sum += ((dstIp[i].toInt() and 0xFF) shl 8) or (dstIp[i + 1].toInt() and 0xFF)
        }
        sum += PROTOCOL_UDP
        sum += udpLen

        // UDP header fields (checksum treated as 0 during calculation)
        sum += srcPort and 0xFFFF
        sum += dstPort and 0xFFFF
        sum += udpLen

        // UDP payload
        var idx = 0
        val evenEnd = payload.size and 0xFFFE
        while (idx < evenEnd) {
            sum += ((payload[idx].toInt() and 0xFF) shl 8) or (payload[idx + 1].toInt() and 0xFF)
            idx += 2
        }
        if ((payload.size and 1) != 0) {
            sum += (payload[evenEnd].toInt() and 0xFF) shl 8
        }

        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val checksum = sum.inv() and 0xFFFF
        return if (checksum == 0) 0xFFFF else checksum
    }

    /**
     * Builds a complete IPv4 + UDP response packet with verified IPv4 and UDP checksums.
     */
    fun buildIpv4UdpPacket(
        srcIp: ByteArray,
        dstIp: ByteArray,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray
    ): ByteArray {
        require(srcIp.size == 4 && dstIp.size == 4) { "IPv4 addresses must be 4 bytes" }
        val udpLen = UDP_HEADER_LEN + payload.size
        val totalLen = IPV4_HEADER_LEN + udpLen
        val buffer = ByteBuffer.allocate(totalLen)

        // IPv4 header (20 bytes, IHL = 5)
        buffer.put(0x45.toByte())
        buffer.put(0x10.toByte()) // DSCP low-delay
        buffer.putShort(totalLen.toShort())
        buffer.putShort(0.toShort())
        buffer.putShort(0x4000.toShort()) // Don't Fragment
        buffer.put(64.toByte()) // TTL
        buffer.put(PROTOCOL_UDP.toByte())
        buffer.putShort(0.toShort()) // Checksum placeholder
        buffer.put(srcIp)
        buffer.put(dstIp)

        val raw = buffer.array()
        val ipChecksum = computeOnesComplementChecksum(raw, 0, IPV4_HEADER_LEN)
        buffer.putShort(10, ipChecksum.toShort())

        val udpChecksum = computeUdpIpv4Checksum(srcIp, dstIp, srcPort, dstPort, payload)
        buffer.putShort(srcPort.toShort())
        buffer.putShort(dstPort.toShort())
        buffer.putShort(udpLen.toShort())
        buffer.putShort(udpChecksum.toShort())
        buffer.put(payload)

        return raw
    }

    const val IPV6_HEADER_LEN = 40

    /**
     * Computes the mandatory RFC 2460 / RFC 8200 §8.1 UDP-over-IPv6 checksum including the
     * 40-byte IPv6 pseudo-header. Unlike IPv4, UDP checksums are strictly mandatory in IPv6.
     */
    fun computeUdpIpv6Checksum(
        srcIp6: ByteArray,
        dstIp6: ByteArray,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray
    ): Int {
        require(srcIp6.size == 16 && dstIp6.size == 16) { "IPv6 addresses must be 16 bytes" }
        val udpLen = UDP_HEADER_LEN + payload.size
        var sum = 0

        for (i in 0 until 16 step 2) {
            sum += ((srcIp6[i].toInt() and 0xFF) shl 8) or (srcIp6[i + 1].toInt() and 0xFF)
            sum += ((dstIp6[i].toInt() and 0xFF) shl 8) or (dstIp6[i + 1].toInt() and 0xFF)
        }
        // 32-bit Upper-Layer Packet Length + Next Header (17 = UDP)
        sum += (udpLen ushr 16) and 0xFFFF
        sum += udpLen and 0xFFFF
        sum += PROTOCOL_UDP

        // UDP header fields
        sum += srcPort and 0xFFFF
        sum += dstPort and 0xFFFF
        sum += udpLen

        var idx = 0
        val evenEnd = payload.size and 0xFFFE
        while (idx < evenEnd) {
            sum += ((payload[idx].toInt() and 0xFF) shl 8) or (payload[idx + 1].toInt() and 0xFF)
            idx += 2
        }
        if ((payload.size and 1) != 0) {
            sum += (payload[evenEnd].toInt() and 0xFF) shl 8
        }

        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val checksum = sum.inv() and 0xFFFF
        return if (checksum == 0) 0xFFFF else checksum
    }

    /**
     * Builds a complete 40-byte IPv6 + 8-byte UDP response packet with RFC 8200 UDP checksum.
     */
    fun buildIpv6UdpPacket(
        srcIp6: ByteArray,
        dstIp6: ByteArray,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray
    ): ByteArray {
        require(srcIp6.size == 16 && dstIp6.size == 16) { "IPv6 addresses must be 16 bytes" }
        val udpLen = UDP_HEADER_LEN + payload.size
        val totalLen = IPV6_HEADER_LEN + udpLen
        val buffer = ByteBuffer.allocate(totalLen)

        // Version (6) + Traffic Class (0) + Flow Label (0)
        buffer.putInt(0x60000000)
        buffer.putShort(udpLen.toShort())
        buffer.put(PROTOCOL_UDP.toByte()) // Next Header = UDP (17)
        buffer.put(64.toByte()) // Hop Limit
        buffer.put(srcIp6)
        buffer.put(dstIp6)

        val udpChecksum = computeUdpIpv6Checksum(srcIp6, dstIp6, srcPort, dstPort, payload)
        buffer.putShort(srcPort.toShort())
        buffer.putShort(dstPort.toShort())
        buffer.putShort(udpLen.toShort())
        buffer.putShort(udpChecksum.toShort())
        buffer.put(payload)

        return buffer.array()
    }

    const val PROTOCOL_TCP = 6

    /**
     * Builds a minimal 40-byte IPv4 + TCP `RST,ACK` packet in response to a captured outbound
     * IPv4 TCP `SYN` targeting a blackholed ad-server subnet. Returning `RST,ACK` forces the
     * client socket to fail immediately (`ECONNREFUSED`) instead of stalling on SYN retransmits.
     */
    fun buildIpv4TcpRstFromInboundSyn(synPacket: ByteArray, length: Int): ByteArray? {
        if (length < 40) return null
        val ipHeaderLen = (synPacket[0].toInt() and 0x0F) * 4
        if (ipHeaderLen < 20 || length < ipHeaderLen + 20) return null

        val srcIp = synPacket.copyOfRange(12, 16)
        val dstIp = synPacket.copyOfRange(16, 20)
        val srcPort = ((synPacket[ipHeaderLen].toInt() and 0xFF) shl 8) or
            (synPacket[ipHeaderLen + 1].toInt() and 0xFF)
        val dstPort = ((synPacket[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or
            (synPacket[ipHeaderLen + 3].toInt() and 0xFF)

        val clientSeq = ByteBuffer.wrap(synPacket, ipHeaderLen + 4, 4).int
        val ackNum = clientSeq + 1

        val totalLen = 40 // 20B IPv4 + 20B TCP
        val buf = ByteBuffer.allocate(totalLen)

        // IPv4 header (swap dstIp -> src, srcIp -> dst)
        buf.put(0x45.toByte())
        buf.put(0x00.toByte())
        buf.putShort(totalLen.toShort())
        buf.putShort(0.toShort())
        buf.putShort(0x4000.toShort())
        buf.put(64.toByte())
        buf.put(PROTOCOL_TCP.toByte())
        buf.putShort(0.toShort())
        buf.put(dstIp)
        buf.put(srcIp)

        val raw = buf.array()
        val ipChecksum = computeOnesComplementChecksum(raw, 0, IPV4_HEADER_LEN)
        buf.putShort(10, ipChecksum.toShort())

        // TCP header (20 bytes, Data Offset = 5, Flags = RST | ACK = 0x14)
        buf.putShort(dstPort.toShort())
        buf.putShort(srcPort.toShort())
        buf.putInt(0) // Seq = 0
        buf.putInt(ackNum)
        buf.put(0x50.toByte()) // Data offset 5 words (20B)
        buf.put(0x14.toByte()) // RST (0x04) | ACK (0x10)
        buf.putShort(0.toShort()) // Window = 0
        buf.putShort(0.toShort()) // Checksum placeholder
        buf.putShort(0.toShort()) // Urgent pointer = 0

        // Compute TCP pseudo-header + segment checksum
        var sum = 0
        for (i in 0 until 4 step 2) {
            sum += ((dstIp[i].toInt() and 0xFF) shl 8) or (dstIp[i + 1].toInt() and 0xFF)
            sum += ((srcIp[i].toInt() and 0xFF) shl 8) or (srcIp[i + 1].toInt() and 0xFF)
        }
        sum += PROTOCOL_TCP
        sum += 20 // TCP header length
        var idx = 20
        while (idx < 40) {
            sum += ((raw[idx].toInt() and 0xFF) shl 8) or (raw[idx + 1].toInt() and 0xFF)
            idx += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val tcpCsum = sum.inv() and 0xFFFF
        buf.putShort(36, tcpCsum.toShort())

        return raw
    }

    /**
     * Builds a 60-byte IPv6 + TCP `RST,ACK` packet in response to a captured outbound IPv6 TCP
     * `SYN` on TUN (e.g., DNS-over-TLS port 853 or DoH port 443 to an intercepted IPv6 resolver)
     * so dual-stack resolvers fail fast (`ECONNREFUSED`) instead of stalling on 15s SYN timeouts.
     */
    fun buildIpv6TcpRstFromInboundSyn(synPacket: ByteArray, length: Int): ByteArray? {
        if (length < IPV6_HEADER_LEN + 20) return null
        val srcIp6 = synPacket.copyOfRange(8, 24)
        val dstIp6 = synPacket.copyOfRange(24, 40)

        val tcpOffset = IPV6_HEADER_LEN
        val srcPort = ((synPacket[tcpOffset].toInt() and 0xFF) shl 8) or
            (synPacket[tcpOffset + 1].toInt() and 0xFF)
        val dstPort = ((synPacket[tcpOffset + 2].toInt() and 0xFF) shl 8) or
            (synPacket[tcpOffset + 3].toInt() and 0xFF)

        val clientSeq = ByteBuffer.wrap(synPacket, tcpOffset + 4, 4).int
        val ackNum = clientSeq + 1

        val tcpLen = 20
        val totalLen = IPV6_HEADER_LEN + tcpLen
        val buf = ByteBuffer.allocate(totalLen)

        buf.putInt(0x60000000)
        buf.putShort(tcpLen.toShort())
        buf.put(PROTOCOL_TCP.toByte())
        buf.put(64.toByte())
        buf.put(dstIp6)
        buf.put(srcIp6)

        buf.putShort(dstPort.toShort())
        buf.putShort(srcPort.toShort())
        buf.putInt(0)
        buf.putInt(ackNum)
        buf.put(0x50.toByte())
        buf.put(0x14.toByte())
        buf.putShort(0.toShort())
        buf.putShort(0.toShort())
        buf.putShort(0.toShort())

        val raw = buf.array()
        var sum = 0
        for (i in 0 until 16 step 2) {
            sum += ((dstIp6[i].toInt() and 0xFF) shl 8) or (dstIp6[i + 1].toInt() and 0xFF)
            sum += ((srcIp6[i].toInt() and 0xFF) shl 8) or (srcIp6[i + 1].toInt() and 0xFF)
        }
        sum += tcpLen
        sum += PROTOCOL_TCP
        var idx = IPV6_HEADER_LEN
        while (idx < totalLen) {
            sum += ((raw[idx].toInt() and 0xFF) shl 8) or (raw[idx + 1].toInt() and 0xFF)
            idx += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val tcpCsum = sum.inv() and 0xFFFF
        buf.putShort(IPV6_HEADER_LEN + 16, tcpCsum.toShort())

        return raw
    }

    /**
     * Validates that [response] is a well-formed DNS reply matching [query]'s 16-bit Transaction ID
     * and carries the QR=1 response bit (RFC 1035 §4.1.1).
     */
    fun isMatchingDnsResponse(query: ByteArray, response: ByteArray): Boolean {
        if (query.size < 12 || response.size < 12) return false
        val sameTxId = query[0] == response[0] && query[1] == response[1]
        val isResponseBitSet = (response[2].toInt() and 0x80) != 0
        return sameTxId && isResponseBitSet
    }
}
