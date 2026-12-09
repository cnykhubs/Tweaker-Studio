package id.tweaker.netbooster

import id.tweaker.netbooster.engine.SegmentedDownloadPlanner
import id.tweaker.netbooster.i18n.AppLanguage
import id.tweaker.netbooster.i18n.Translations
import id.tweaker.netbooster.model.OptimizationProfile
import id.tweaker.netbooster.model.PresetDnsCatalog
import id.tweaker.netbooster.net.AdBlockEngine
import id.tweaker.netbooster.net.Ipv4UdpCodec
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkModelsTest {

    @Test
    fun presetDnsCatalog_containsValidIpv4ProvidersAndTranslations() {
        val providers = PresetDnsCatalog.providers
        assertTrue("Catalog should have at least 4 DNS providers", providers.size >= 4)

        val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        for (provider in providers) {
            assertTrue("Primary DNS must match IPv4: ${provider.primaryDns}", ipv4Regex.matches(provider.primaryDns))
            assertTrue("Secondary DNS must match IPv4: ${provider.secondaryDns}", ipv4Regex.matches(provider.secondaryDns))
            assertTrue("DoH endpoint must be HTTPS", provider.dohEndpoint.startsWith("https://"))
            assertTrue(provider.localizedDescription(AppLanguage.ID).isNotBlank())
            assertTrue(provider.localizedDescription(AppLanguage.EN).isNotBlank())
        }
    }

    @Test
    fun optimizationProfiles_haveValidMtuIntervalsAndLocalizedTitles() {
        for (profile in OptimizationProfile.entries) {
            assertTrue("MTU must be within standard IPv4 bounds", profile.recommendedMtu in 1280..1500)
            assertTrue("Keep-alive interval must be >= 800ms", profile.keepAliveIntervalMs >= 800L)
            val matchingDns = PresetDnsCatalog.providers.any { it.id == profile.preferredDnsId }
            assertTrue("Preferred DNS ID ${profile.preferredDnsId} must exist in catalog", matchingDns)
            assertNotEquals(profile.localizedTitle(AppLanguage.ID), profile.localizedTitle(AppLanguage.EN))
        }
        assertEquals(1472, OptimizationProfile.GAMING.recommendedMtu)
    }

    @Test
    fun appLanguage_resolvesIndonesianLegacyAndModernLocaleCodes() {
        assertEquals(AppLanguage.ID, AppLanguage.fromLocale(Locale("id", "ID")))
        assertEquals(AppLanguage.ID, AppLanguage.fromLocale(Locale("in", "ID")))
        assertEquals(AppLanguage.EN, AppLanguage.fromLocale(Locale.US))
        assertNotEquals(
            Translations.forLanguage(AppLanguage.ID).statusReady,
            Translations.forLanguage(AppLanguage.EN).statusReady
        )
    }

    @Test
    fun ipv4UdpCodec_producesValidHeaderAndNonZeroUdpChecksums() {
        val srcIp = byteArrayOf(1, 1, 1, 1)
        val dstIp = byteArrayOf(192.toByte(), 0, 2, 2)
        val dnsPayload = byteArrayOf(
            0x12, 0x34, 0x81.toByte(), 0x80.toByte(),
            0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00,
            0x07, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte()
        )

        val packet = Ipv4UdpCodec.buildIpv4UdpPacket(
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = 53,
            dstPort = 51423,
            payload = dnsPayload
        )

        // Verify IPv4 header checksum verifies to 0 over the 20-byte header (RFC 1071)
        assertEquals(0, Ipv4UdpCodec.computeOnesComplementChecksum(packet, 0, 20))

        // Verify non-zero RFC 768 UDP checksum was populated at offset 26..27
        val udpCsum = ((packet[26].toInt() and 0xFF) shl 8) or (packet[27].toInt() and 0xFF)
        assertNotEquals(0, udpCsum)

        // Verify payload integrity
        assertArrayEquals(dnsPayload, packet.copyOfRange(28, packet.size))
    }

    @Test
    fun ipv4UdpCodec_validatesDnsTransactionIdAndQrBit() {
        val query = byteArrayOf(0xAB.toByte(), 0xCD.toByte(), 0x01, 0x00, 0, 1, 0, 0, 0, 0, 0, 0)
        val validReply = byteArrayOf(0xAB.toByte(), 0xCD.toByte(), 0x81.toByte(), 0x80.toByte(), 0, 1, 0, 1, 0, 0, 0, 0)
        val wrongTxId = byteArrayOf(0x11, 0x22, 0x81.toByte(), 0x80.toByte(), 0, 1, 0, 1, 0, 0, 0, 0)
        val notResponse = byteArrayOf(0xAB.toByte(), 0xCD.toByte(), 0x01, 0x00, 0, 1, 0, 1, 0, 0, 0, 0)

        assertTrue(Ipv4UdpCodec.isMatchingDnsResponse(query, validReply))
        assertFalse(Ipv4UdpCodec.isMatchingDnsResponse(query, wrongTxId))
        assertFalse(Ipv4UdpCodec.isMatchingDnsResponse(query, notResponse))
    }

    @Test
    fun segmentedDownloadPlanner_splitsExactContiguousByteRangesWithoutGaps() {
        val totalSize = 10_000_003L // intentionally non-divisible prime-like size
        val segments = SegmentedDownloadPlanner.planSegments(
            contentLength = totalSize,
            acceptsRanges = true,
            requestedStreams = 8
        )

        assertEquals(8, segments.size)
        assertEquals(0L, segments.first().startByte)
        assertEquals(totalSize - 1L, segments.last().endByte)

        var expectedNextStart = 0L
        var sumLengths = 0L
        for (seg in segments) {
            assertEquals(expectedNextStart, seg.startByte)
            assertTrue(seg.endByte >= seg.startByte)
            sumLengths += seg.length
            expectedNextStart = seg.endByte + 1L
        }
        assertEquals(totalSize, sumLengths)
    }

    @Test
    fun segmentedDownloadPlanner_fallsBackToSingleStreamWhenRangesUnsupported() {
        val segments = SegmentedDownloadPlanner.planSegments(
            contentLength = 50_000_000L,
            acceptsRanges = false,
            requestedStreams = 16
        )
        assertEquals(1, segments.size)
        assertEquals(0L, segments[0].startByte)
        assertEquals(49_999_999L, segments[0].endByte)
    }

    @Test
    fun adBlockEngine_blocksMobileAdSdksAndPreservesNormalDomains() {
        assertTrue(AdBlockEngine.shouldBlockDomain("googleads.g.doubleclick.net"))
        assertTrue(AdBlockEngine.shouldBlockDomain("sdk.rayjump.com")) // Mintegral / Royal Dream banner SDK
        assertTrue(AdBlockEngine.shouldBlockDomain("api16-access-sg.pangle.io"))
        assertTrue(AdBlockEngine.shouldBlockDomain("mxvp-ad-config.zenmxapps.com")) // MX Player ad config
        assertTrue(AdBlockEngine.shouldBlockDomain("ads.example.org"))

        // Shopee Ads & affiliate redirect domains blocked by default while main shopping stays open
        assertTrue(AdBlockEngine.shouldBlockDomain("shopeeads.com"))
        assertTrue(AdBlockEngine.shouldBlockDomain("shope.ee"))
        assertTrue(AdBlockEngine.shouldBlockDomain("s.shopee.co.id"))
        assertTrue(AdBlockEngine.shouldBlockDomain("mmp.shopee.co.id"))
        assertTrue(AdBlockEngine.shouldBlockDomain("app-advertising.shopee.co.id"))
        assertFalse(AdBlockEngine.shouldBlockDomain("mall.shopee.co.id", blockShopeeRedirectMode = false))
        assertTrue(AdBlockEngine.shouldBlockDomain("mall.shopee.co.id", blockShopeeRedirectMode = true))

        assertFalse(AdBlockEngine.shouldBlockDomain("youtube.com"))
        assertFalse(AdBlockEngine.shouldBlockDomain("cloudflare-dns.com"))
        assertFalse(AdBlockEngine.shouldBlockDomain("github.com"))

        // Verify wire-format DNS A-record sinkhole synthesis
        val blockedQuery = buildDnsQueryPacket("sdk.rayjump.com", qtype = 1)
        val sinkholeReply = AdBlockEngine.interceptDnsQueryIfBlocked(blockedQuery)
        assertNotNull(sinkholeReply)
        assertTrue(Ipv4UdpCodec.isMatchingDnsResponse(blockedQuery, sinkholeReply!!))
        // Last 4 bytes of Type-A sinkhole reply must be 0.0.0.0
        assertArrayEquals(
            byteArrayOf(0, 0, 0, 0),
            sinkholeReply.copyOfRange(sinkholeReply.size - 4, sinkholeReply.size)
        )

        val allowedQuery = buildDnsQueryPacket("www.wikipedia.org", qtype = 1)
        assertNull(AdBlockEngine.interceptDnsQueryIfBlocked(allowedQuery))

        // Load bundled 62k+ universal blocklist asset and verify broad coverage + safe allowlist
        val candidates = listOf(
            File("src/main/assets/adshield_domains.txt"),
            File("app/src/main/assets/adshield_domains.txt")
        )
        val assetFile = candidates.firstOrNull { it.exists() }
        assertNotNull("Bundled universal adshield_domains.txt must exist", assetFile)
        val loadedRules = FileInputStream(assetFile!!).use { AdBlockEngine.loadUniversalStream(it) }
        assertTrue("Expected > 50,000 universal rules, got $loadedRules", loadedRules > 50_000)

        assertTrue(AdBlockEngine.shouldBlockDomain("cfs.uzone.id"))
        assertTrue(AdBlockEngine.shouldBlockDomain("ads.telkomsel.com"))
        assertTrue(AdBlockEngine.shouldBlockDomain("88togel.com"))
        assertFalse(AdBlockEngine.shouldBlockDomain("whatsapp.net"))
        assertFalse(AdBlockEngine.shouldBlockDomain("play.googleapis.com"))
        assertFalse(AdBlockEngine.shouldBlockDomain("tokopedia.com"))

        // Custom user blocklist test
        AdBlockEngine.setCustomBlockedDomains(listOf("https://iklanbandel.example/banner"))
        assertTrue(AdBlockEngine.shouldBlockDomain("sub.iklanbandel.example"))
        AdBlockEngine.setCustomBlockedDomains(emptyList())
    }

    @Test
    fun ipv6UdpCodec_buildsValid40ByteHeaderAndMandatoryChecksum() {
        val srcIp6 = ByteArray(16).apply { this[0] = 0x26; this[1] = 0x06; this[15] = 0x11 }
        val dstIp6 = ByteArray(16).apply { this[0] = 0x20; this[1] = 0x01; this[15] = 0x02 }
        val payload = buildDnsQueryPacket("pagead2.googlesyndication.com", qtype = 28)

        val packet = Ipv4UdpCodec.buildIpv6UdpPacket(
            srcIp6 = srcIp6,
            dstIp6 = dstIp6,
            srcPort = 53,
            dstPort = 49152,
            payload = payload
        )

        assertEquals(40 + 8 + payload.size, packet.size)
        assertEquals(6, (packet[0].toInt() ushr 4) and 0x0F)
        assertEquals(Ipv4UdpCodec.PROTOCOL_UDP, packet[6].toInt() and 0xFF)
        val udpChecksum = ((packet[46].toInt() and 0xFF) shl 8) or (packet[47].toInt() and 0xFF)
        assertNotEquals(0, udpChecksum)
    }

    @Test
    fun tcpRstBuilders_generateValidIpv4AndIpv6ResetAckSegments() {
        // Construct minimal 40-byte IPv4 TCP SYN to port 853 (DoT)
        val syn4 = ByteArray(40).apply {
            this[0] = 0x45
            this[9] = 6 // TCP
            this[12] = 192.toByte(); this[13] = 0; this[14] = 2; this[15] = 2
            this[16] = 8; this[17] = 8; this[18] = 8; this[19] = 8
            this[20] = 0xC0.toByte(); this[21] = 0x01 // srcPort 49153
            this[22] = 0x03; this[23] = 0x55 // dstPort 853
            this[27] = 0x0A // seq = 10
            this[32] = 0x50 // data offset 5
            this[33] = 0x02 // SYN
        }
        val rst4 = Ipv4UdpCodec.buildIpv4TcpRstFromInboundSyn(syn4, syn4.size)
        assertNotNull(rst4)
        assertEquals(40, rst4!!.size)
        assertEquals(0, Ipv4UdpCodec.computeOnesComplementChecksum(rst4, 0, 20))
        assertEquals(0x14, rst4[33].toInt() and 0xFF) // RST | ACK
        assertEquals(11, rst4[31].toInt() and 0xFF) // ack = seq + 1

        // Construct minimal 60-byte IPv6 TCP SYN to port 853
        val syn6 = ByteArray(60).apply {
            this[0] = 0x60
            this[6] = 6 // Next Header = TCP
            this[8] = 0x20; this[9] = 0x01; this[23] = 0x02
            this[24] = 0x26; this[25] = 0x06; this[39] = 0x11
            this[40] = 0xC0.toByte(); this[41] = 0x02
            this[42] = 0x03; this[43] = 0x55
            this[47] = 0x20 // seq = 32
            this[52] = 0x50
            this[53] = 0x02 // SYN
        }
        val rst6 = Ipv4UdpCodec.buildIpv6TcpRstFromInboundSyn(syn6, syn6.size)
        assertNotNull(rst6)
        assertEquals(60, rst6!!.size)
        assertEquals(6, (rst6[0].toInt() ushr 4) and 0x0F)
        assertEquals(0x14, rst6[53].toInt() and 0xFF) // RST | ACK
        assertEquals(33, rst6[51].toInt() and 0xFF) // ack = seq + 1
    }

    private fun buildDnsQueryPacket(domain: String, qtype: Int): ByteArray {
        val out = ByteArrayOutputStream()
        // Header: ID=0x4242, Flags=0x0100 (RD=1), QDCOUNT=1
        out.write(byteArrayOf(0x42, 0x42, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00))
        for (label in domain.split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00) // Root terminator
        out.write((qtype ushr 8) and 0xFF)
        out.write(qtype and 0xFF)
        out.write(0x00)
        out.write(0x01) // QCLASS IN
        return out.toByteArray()
    }
}
