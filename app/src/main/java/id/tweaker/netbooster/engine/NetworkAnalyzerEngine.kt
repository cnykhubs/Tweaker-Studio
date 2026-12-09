package id.tweaker.netbooster.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import id.tweaker.netbooster.model.DnsProvider
import id.tweaker.netbooster.model.NetworkSignalSnapshot
import id.tweaker.netbooster.model.TransportKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.math.abs
import kotlin.random.Random
import kotlin.system.measureNanoTime

/**
 * Handles active TCP RTT probing, concurrent DNS resolver benchmarking,
 * rolling jitter calculation, and platform radio link telemetry.
 */
class NetworkAnalyzerEngine(private val context: Context) {

    /**
     * Resolves the physical underlying [Network] (Wi-Fi / Cellular / Ethernet) explicitly
     * excluding `TRANSPORT_VPN` (`NOT_VPN`) so latency probes and link diagnostics always
     * measure the real physical radio interface rather than hitting the local TUN loop.
     */
    fun findUnderlyingPhysicalNetwork(): Network? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null

        val active = cm.activeNetwork
        if (active != null) {
            val caps = cm.getNetworkCapabilities(active)
            if (caps != null && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                return active
            }
        }

        @Suppress("DEPRECATION")
        for (net in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(net) ?: continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            ) {
                return net
            }
        }
        return null
    }

    /**
     * Sends a real wire-format RFC 1035 UDP/53 `A` query (`example.com`) bound directly to the
     * physical underlying [Network] and measures true DNS round-trip resolution latency, falling
     * back to physical-bound TCP/443 SYN-ACK RTT if the carrier intercepts UDP/53.
     */
    suspend fun measureRealDnsRttMs(host: String, timeoutMs: Int = 1500): Long? =
        withContext(Dispatchers.IO) {
            val physicalNet = findUnderlyingPhysicalNetwork()
            val udpRtt = measureUdp53QueryMs(host, physicalNet, timeoutMs)
            if (udpRtt != null) return@withContext udpRtt
            measurePhysicalTcpRttMs(host, 443, physicalNet, timeoutMs)
                ?: measurePhysicalTcpRttMs(host, 53, physicalNet, timeoutMs)
        }

    private fun measureUdp53QueryMs(host: String, physicalNet: Network?, timeoutMs: Int): Long? {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            socket.soTimeout = timeoutMs
            socket.trafficClass = 0x10 // IPTOS_LOWDELAY
            physicalNet?.bindSocket(socket)

            val txIdHi = Random.nextInt(1, 255).toByte()
            val txIdLo = Random.nextInt(1, 255).toByte()
            // Minimal 29-byte RFC 1035 query for `example.com.` IN A
            val query = byteArrayOf(
                txIdHi, txIdLo, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x07, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(),
                'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
                0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
                0x00, 0x00, 0x01, 0x00, 0x01
            )
            val targetAddr = InetAddress.getByName(host)
            val outPkt = DatagramPacket(query, query.size, targetAddr, 53)
            val inBuf = ByteArray(512)
            val inPkt = DatagramPacket(inBuf, inBuf.size)

            val elapsedNs = measureNanoTime {
                socket.send(outPkt)
                socket.receive(inPkt)
            }
            if (inPkt.length >= 12 && inBuf[0] == txIdHi && inBuf[1] == txIdLo && (inBuf[2].toInt() and 0x80) != 0) {
                (elapsedNs / 1_000_000L).coerceAtLeast(1L)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            socket?.close()
        }
    }

    private fun measurePhysicalTcpRttMs(
        host: String,
        port: Int,
        physicalNet: Network?,
        timeoutMs: Int
    ): Long? {
        return try {
            var elapsedNs = 0L
            val sock = physicalNet?.socketFactory?.createSocket() ?: Socket()
            sock.use { socket ->
                socket.tcpNoDelay = true
                socket.trafficClass = 0x10
                elapsedNs = measureNanoTime {
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
            }
            (elapsedNs / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Backwards-compatible latency probe entry point routed through [measureRealDnsRttMs].
     */
    suspend fun measureTcpLatencyMs(host: String, port: Int = 53, timeoutMs: Int = 1800): Long? =
        if (port == 53) {
            measureRealDnsRttMs(host, timeoutMs)
        } else {
            withContext(Dispatchers.IO) {
                measurePhysicalTcpRttMs(host, port, findUnderlyingPhysicalNetwork(), timeoutMs)
            }
        }

    /**
     * Probes all candidate resolvers concurrently (3 real UDP/53 + physical TCP fallback samples
     * per upstream, median RTT) bound directly to the physical interface so active VPN routes
     * never distort benchmark rankings.
     */
    suspend fun benchmarkDnsProviders(providers: List<DnsProvider>): List<DnsProvider> =
        coroutineScope {
            providers.map { provider ->
                async(Dispatchers.IO) {
                    val samples = mutableListOf<Long>()
                    repeat(3) {
                        val ping = measureRealDnsRttMs(provider.primaryDns, 1400)
                        if (ping != null) samples.add(ping)
                    }
                    val median = if (samples.isNotEmpty()) samples.sorted()[samples.size / 2] else null
                    provider.copy(lastLatencyMs = median)
                }
            }.awaitAll().sortedBy { it.lastLatencyMs ?: Long.MAX_VALUE }
        }

    fun calculateJitter(latencies: List<Long>): Double {
        if (latencies.size < 2) return 0.0
        var diffSum = 0.0
        for (i in 1 until latencies.size) {
            diffSum += abs(latencies[i] - latencies[i - 1]).toDouble()
        }
        return diffSum / (latencies.size - 1)
    }

    fun readSignalSnapshot(): NetworkSignalSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkSignalSnapshot(transportKind = TransportKind.UNAVAILABLE)

        val physicalNet = findUnderlyingPhysicalNetwork() ?: cm.activeNetwork
            ?: return NetworkSignalSnapshot(transportKind = TransportKind.OFFLINE)
        val caps = cm.getNetworkCapabilities(physicalNet)
            ?: return NetworkSignalSnapshot(transportKind = TransportKind.LIMITED)
        val linkProps: LinkProperties? = cm.getLinkProperties(physicalNet)

        val localIp = linkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }
            ?.address?.hostAddress ?: "-"

        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val downKbps = caps.linkDownstreamBandwidthKbps
        val upKbps = caps.linkUpstreamBandwidthKbps

        var rssi: Int? = null
        var linkSpeed: Int? = null
        val kind: TransportKind
        val netName: String

        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                kind = TransportKind.WIFI
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val info = wifiManager?.connectionInfo
                rssi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.signalStrength != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                    caps.signalStrength
                } else {
                    info?.rssi
                }
                linkSpeed = info?.linkSpeed?.takeIf { it > 0 }
                netName = linkProps?.interfaceName ?: "wlan0"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                kind = TransportKind.CELLULAR
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.signalStrength != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                    rssi = caps.signalStrength
                }
                netName = linkProps?.interfaceName ?: "rmnet_data"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                kind = TransportKind.ETHERNET
                netName = linkProps?.interfaceName ?: "eth0"
            }
            else -> {
                kind = TransportKind.OTHER
                netName = linkProps?.interfaceName ?: "-"
            }
        }

        val privateDnsHost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && linkProps?.isPrivateDnsActive == true) {
            linkProps.privateDnsServerName ?: "Opportunistic DoT"
        } else {
            null
        }

        return NetworkSignalSnapshot(
            transportKind = kind,
            networkName = netName,
            downstreamKbps = downKbps,
            upstreamKbps = upKbps,
            rssiDbm = rssi,
            linkSpeedMbps = linkSpeed,
            localIp = localIp,
            privateDnsHost = privateDnsHost,
            isValidated = isValidated
        )
    }

    suspend fun runDownloadSpeedTest(
        bytesToDownload: Int = 5_000_000,
        onProgress: (Float, Double) -> Unit
    ): Double = withContext(Dispatchers.IO) {
        val endpoint = "https://speed.cloudflare.com/__down?bytes=$bytesToDownload"
        val conn = (URL(endpoint).openConnection() as HttpsURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 10000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val startNs = System.nanoTime()
            var totalBytes = 0L
            val buffer = ByteArray(16 * 1024)
            val stream: InputStream = conn.inputStream
            stream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                    val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    val currentMbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
                    val progress = (totalBytes.toFloat() / bytesToDownload.toFloat()).coerceIn(0f, 1f)
                    onProgress(progress, currentMbps)
                }
            }
            val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            (totalBytes * 8.0) / (totalSec * 1_000_000.0)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun runUploadSpeedTest(
        bytesToUpload: Int = 1_500_000,
        onProgress: (Float, Double) -> Unit
    ): Double = withContext(Dispatchers.IO) {
        val endpoint = "https://speed.cloudflare.com/__up"
        val conn = (URL(endpoint).openConnection() as HttpsURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5000
            readTimeout = 10000
            setFixedLengthStreamingMode(bytesToUpload)
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            val payloadChunk = ByteArray(16 * 1024) { 0x5A }
            val startNs = System.nanoTime()
            var sentBytes = 0
            conn.outputStream.use { out ->
                while (sentBytes < bytesToUpload) {
                    val toWrite = minOf(payloadChunk.size, bytesToUpload - sentBytes)
                    out.write(payloadChunk, 0, toWrite)
                    sentBytes += toWrite
                    val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    val currentMbps = (sentBytes * 8.0) / (elapsedSec * 1_000_000.0)
                    onProgress(sentBytes.toFloat() / bytesToUpload.toFloat(), currentMbps)
                }
                out.flush()
            }
            conn.responseCode
            val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            (sentBytes * 8.0) / (totalSec * 1_000_000.0)
        } finally {
            conn.disconnect()
        }
    }
}
