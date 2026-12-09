package id.tweaker.netbooster.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import androidx.core.app.NotificationCompat
import id.tweaker.netbooster.MainActivity
import id.tweaker.netbooster.R
import id.tweaker.netbooster.net.AdBlockEngine
import id.tweaker.netbooster.net.Ipv4UdpCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Split-route local DNS and MTU service backed by [VpnService].
 *
 * Design verified against AOSP `VpnService.Builder` and production Android DNS changers
 * (Jigsaw Intra / Nebulo / DNS66):
 * 1. Uses RFC 5737 TEST-NET-1 (`192.0.2.2/32`) for the virtual TUN address to avoid colliding
 *    with `10.x.x.x` or `192.168.x.x` LAN/cellular subnets.
 * 2. Calls `allowFamily(OsConstants.AF_INET)` and `allowFamily(OsConstants.AF_INET6)` without
 *    adding a default route (`0.0.0.0/0` or `::/0`), ensuring native IPv6 connectivity is never
 *    blackholed while `/32` host routes capture DNS lookups only.
 * 3. Binds protected upstream UDP sockets (`protect(socket)`) and validates DNS transaction IDs
 *    plus full IPv4 + RFC 768 UDP pseudo-header checksums before writing back to TUN.
 */
class TweakerDnsVpnService : VpnService() {

    companion object {
        const val ACTION_START = "id.tweaker.netbooster.action.START_DNS_VPN"
        const val ACTION_STOP = "id.tweaker.netbooster.action.STOP_DNS_VPN"

        const val EXTRA_PRIMARY_DNS = "extra_primary_dns"
        const val EXTRA_SECONDARY_DNS = "extra_secondary_dns"
        const val EXTRA_PROVIDER_NAME = "extra_provider_name"
        const val EXTRA_MTU = "extra_mtu"
        const val EXTRA_ADBLOCK_ENABLED = "extra_adblock_enabled"
        const val EXTRA_SHOPEE_REDIRECT_LOCK = "extra_shopee_redirect_lock"

        private const val TUN_VIRTUAL_IPV4 = "192.0.2.2"
        private const val TUN_VIRTUAL_IPV6 = "2001:db8:2::2"

        /**
         * Primary/secondary IPv6 DNS routes captured onto the TUN interface so Android's
         * Happy Eyeballs dual-stack resolver (`netd` / `dnsproxyd`) cannot bypass local DNS
         * ad-filtering via carrier IPv6 resolvers.
         */
        private val CAPTURED_IPV6_DNS_SERVERS = listOf(
            "2606:4700:4700::1111",
            "2606:4700:4700::1001",
            "2001:4860:4860::8888",
            "2001:4860:4860::8844",
            "2620:fe::fe",
            "2620:119:35::35"
        )

        /**
         * Well-known public DNS resolver IPs captured onto the TUN interface so apps/WebViews
         * that hardcode direct UDP/53 queries to `8.8.8.8`, `1.1.1.1`, `9.9.9.9`, or OpenDNS
         * (bypassing the Android system DNS table) still pass through [AdBlockEngine] while
         * outgoing protected sockets bypass TUN cleanly via `protect(socket)`.
         */
        private val HARDCODED_DNS_INTERCEPT_IPS = listOf(
            "1.1.1.1",
            "1.0.0.1",
            "8.8.8.8",
            "8.8.4.4",
            "9.9.9.9",
            "149.112.112.112",
            "208.67.222.222",
            "208.67.220.220"
        )

        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "tweaker_dns_vpn_channel"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning

        private val _activeDnsSummary = MutableStateFlow<String?>(null)
        val activeDnsSummary: StateFlow<String?> = _activeDnsSummary

        private val _queriesAccelerated = MutableStateFlow(0L)
        val queriesAccelerated: StateFlow<Long> = _queriesAccelerated

        private val _adsBlockedCount = MutableStateFlow(0L)
        val adsBlockedCount: StateFlow<Long> = _adsBlockedCount

        private val _loadedBlockRules = MutableStateFlow(0)
        val loadedBlockRules: StateFlow<Int> = _loadedBlockRules
    }

    private var vpnInterface: ParcelFileDescriptor? = null
    private var serviceScope: CoroutineScope? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val primaryDns = intent?.getStringExtra(EXTRA_PRIMARY_DNS) ?: "94.140.14.14"
                val secondaryDns = intent?.getStringExtra(EXTRA_SECONDARY_DNS) ?: "94.140.15.15"
                val providerName = intent?.getStringExtra(EXTRA_PROVIDER_NAME) ?: "AdGuard DNS Shield"
                val mtu = intent?.getIntExtra(EXTRA_MTU, 1472)?.coerceIn(1280, 1500) ?: 1472
                val adBlockEnabled = intent?.getBooleanExtra(EXTRA_ADBLOCK_ENABLED, true) ?: true
                val shopeeRedirectLock = intent?.getBooleanExtra(EXTRA_SHOPEE_REDIRECT_LOCK, false) ?: false

                startForegroundWithNotification(providerName, primaryDns, mtu)
                establishLocalDnsTunnel(
                    primaryDns = primaryDns,
                    secondaryDns = secondaryDns,
                    providerName = providerName,
                    mtu = mtu,
                    adBlockEnabled = adBlockEnabled,
                    shopeeRedirectLock = shopeeRedirectLock
                )
                return START_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun establishLocalDnsTunnel(
        primaryDns: String,
        secondaryDns: String,
        providerName: String,
        mtu: Int,
        adBlockEnabled: Boolean,
        shopeeRedirectLock: Boolean
    ) {
        stopTunnel()

        try {
            val builder = Builder()
                .setSession("Tweaker NetBooster ($providerName)")
                .setMtu(mtu)
                .addAddress(TUN_VIRTUAL_IPV4, 32)
                .addAddress(TUN_VIRTUAL_IPV6, 128)
                .allowFamily(OsConstants.AF_INET)
                .allowFamily(OsConstants.AF_INET6)
                .addDnsServer(primaryDns)
                .addRoute(primaryDns, 32)

            if (secondaryDns.isNotBlank() && secondaryDns != primaryDns) {
                builder.addDnsServer(secondaryDns)
                builder.addRoute(secondaryDns, 32)
            }

            // Capture IPv6 DNS lookups onto TUN as well so dual-stack apps cannot leak ad queries
            // over carrier or hardcoded IPv6 resolvers while keeping non-DNS IPv6 traffic direct.
            builder.addDnsServer(CAPTURED_IPV6_DNS_SERVERS[0])
            builder.addDnsServer(CAPTURED_IPV6_DNS_SERVERS[1])
            for (v6Dns in CAPTURED_IPV6_DNS_SERVERS) {
                builder.addRoute(v6Dns, 128)
            }

            // Exclude our own UID so internal benchmark, telemetry, and parallel download sockets
            // always use the physical network directly without entering the TUN loop.
            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {
            }

            // Route dedicated Shopee ad-delivery subnet (`119.28.32.0/24` = shopeeads.com) and
            // hardcoded public DNS IPs (`8.8.8.8`, `1.1.1.1`, etc.) into TUN so apps cannot bypass
            // local ad-blocking via hardcoded DNS sockets or direct ad-server IPs.
            if (adBlockEnabled) {
                val alreadyRouted = hashSetOf(primaryDns, secondaryDns)
                for (dnsIp in HARDCODED_DNS_INTERCEPT_IPS) {
                    if (alreadyRouted.add(dnsIp)) {
                        builder.addRoute(dnsIp, 32)
                    }
                }
                for ((net, prefix) in AdBlockEngine.shopeeAdBlackholeCidrs) {
                    builder.addRoute(net, prefix)
                }
                if (shopeeRedirectLock) {
                    for ((net, prefix) in AdBlockEngine.strictShopeeEcosystemCidrs) {
                        builder.addRoute(net, prefix)
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }

            vpnInterface = builder.establish()
            if (vpnInterface != null) {
                _isRunning.value = true
                val shieldTag = when {
                    adBlockEnabled && shopeeRedirectLock -> " | AdShield + ShopeeLock"
                    adBlockEnabled -> " | AdShield ON"
                    else -> ""
                }
                _activeDnsSummary.value = "$providerName ($primaryDns) | MTU $mtu$shieldTag"
                startDnsPacketForwarder(
                    pfd = vpnInterface!!,
                    primaryUpstreamDns = primaryUpstreamDnsOrFallback(primaryDns),
                    secondaryUpstreamDns = secondaryDns,
                    adBlockEnabled = adBlockEnabled,
                    shopeeRedirectLock = shopeeRedirectLock
                )
            } else {
                _isRunning.value = false
            }
        } catch (_: Exception) {
            _isRunning.value = false
            stopSelf()
        }
    }

    private fun primaryUpstreamDnsOrFallback(dns: String): String =
        dns.ifBlank { "94.140.14.14" }

    private fun startDnsPacketForwarder(
        pfd: ParcelFileDescriptor,
        primaryUpstreamDns: String,
        secondaryUpstreamDns: String,
        adBlockEnabled: Boolean,
        shopeeRedirectLock: Boolean
    ) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope
        val dnsConcurrencyGate = Semaphore(64)

        scope.launch {
            if (adBlockEnabled) {
                val count = AdBlockEngine.ensureUniversalBlocklistLoaded(applicationContext)
                _loadedBlockRules.value = count
            }
            val inputStream = FileInputStream(pfd.fileDescriptor)
            val outputStream = FileOutputStream(pfd.fileDescriptor)
            val packetBuffer = ByteArray(32767)

            try {
                while (_isRunning.value) {
                    val length = inputStream.read(packetBuffer)
                    if (length <= 28) continue

                    val ipVersion = (packetBuffer[0].toInt() ushr 4) and 0x0F

                    if (ipVersion == 4) {
                        val protocol = packetBuffer[9].toInt() and 0xFF

                        // Immediately reject TCP SYN connections targeting blackholed ad IPs or
                        // DNS-over-TLS (port 853) / DoH (port 443) on intercepted hardcoded DNS IPs
                        // so browsers/SDKs fall back cleanly to filtered UDP/53.
                        if (protocol == Ipv4UdpCodec.PROTOCOL_TCP && adBlockEnabled) {
                            val ipHeaderLen = (packetBuffer[0].toInt() and 0x0F) * 4
                            if (length >= ipHeaderLen + 20) {
                                val tcpFlags = packetBuffer[ipHeaderLen + 13].toInt() and 0xFF
                                val isSynOnly = (tcpFlags and 0x02) != 0 && (tcpFlags and 0x04) == 0
                                if (isSynOnly) {
                                    val rst = Ipv4UdpCodec.buildIpv4TcpRstFromInboundSyn(packetBuffer, length)
                                    if (rst != null) {
                                        synchronized(outputStream) {
                                            outputStream.write(rst)
                                            outputStream.flush()
                                        }
                                        val dstOctet0 = packetBuffer[16].toInt() and 0xFF
                                        if (dstOctet0 != 1 && dstOctet0 != 8 && dstOctet0 != 9 && dstOctet0 != 149 && dstOctet0 != 208) {
                                            _adsBlockedCount.value = _adsBlockedCount.value + 1L
                                        }
                                    }
                                }
                            }
                            continue
                        }

                        if (protocol != Ipv4UdpCodec.PROTOCOL_UDP) continue

                        val ipHeaderLen = (packetBuffer[0].toInt() and 0x0F) * 4
                        if (ipHeaderLen < 20 || length <= ipHeaderLen + 8) continue

                        val fragOffsetAndFlags = ((packetBuffer[6].toInt() and 0x3F) shl 8) or
                            (packetBuffer[7].toInt() and 0xFF)
                        if (fragOffsetAndFlags != 0) continue

                        val srcIp = packetBuffer.copyOfRange(12, 16)
                        val dstIp = packetBuffer.copyOfRange(16, 20)

                        val srcPort = ((packetBuffer[ipHeaderLen].toInt() and 0xFF) shl 8) or
                            (packetBuffer[ipHeaderLen + 1].toInt() and 0xFF)
                        val dstPort = ((packetBuffer[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or
                            (packetBuffer[ipHeaderLen + 3].toInt() and 0xFF)

                        if (dstPort != 53) continue

                        val udpPayloadOffset = ipHeaderLen + 8
                        if (length - udpPayloadOffset < 12) continue
                        val dnsPayload = packetBuffer.copyOfRange(udpPayloadOffset, length)

                        if (dnsConcurrencyGate.tryAcquire()) {
                            launch {
                                try {
                                    handleDnsDatagram(
                                        isIpv6 = false,
                                        dnsPayload = dnsPayload,
                                        srcIp = srcIp,
                                        dstIp = dstIp,
                                        srcPort = srcPort,
                                        dstPort = dstPort,
                                        primaryUpstreamDns = primaryUpstreamDns,
                                        secondaryUpstreamDns = secondaryUpstreamDns,
                                        adBlockEnabled = adBlockEnabled,
                                        shopeeRedirectLock = shopeeRedirectLock,
                                        tunOutput = outputStream
                                    )
                                } finally {
                                    dnsConcurrencyGate.release()
                                }
                            }
                        }
                    } else if (ipVersion == 6 && length > Ipv4UdpCodec.IPV6_HEADER_LEN + 8) {
                        val nextHeader = packetBuffer[6].toInt() and 0xFF

                        // Reject IPv6 TCP SYN (e.g., DoT/853 or DoH/443 on captured IPv6 DNS IPs)
                        // immediately with TCP RST so Android netd falls back to UDP/53 without delay.
                        if (nextHeader == Ipv4UdpCodec.PROTOCOL_TCP) {
                            if (length >= Ipv4UdpCodec.IPV6_HEADER_LEN + 20) {
                                val tcpFlags = packetBuffer[Ipv4UdpCodec.IPV6_HEADER_LEN + 13].toInt() and 0xFF
                                val isSynOnly = (tcpFlags and 0x02) != 0 && (tcpFlags and 0x04) == 0
                                if (isSynOnly) {
                                    val rst6 = Ipv4UdpCodec.buildIpv6TcpRstFromInboundSyn(packetBuffer, length)
                                    if (rst6 != null) {
                                        synchronized(outputStream) {
                                            outputStream.write(rst6)
                                            outputStream.flush()
                                        }
                                    }
                                }
                            }
                            continue
                        }

                        if (nextHeader != Ipv4UdpCodec.PROTOCOL_UDP) continue

                        val srcIp6 = packetBuffer.copyOfRange(8, 24)
                        val dstIp6 = packetBuffer.copyOfRange(24, 40)

                        val udpOffset = Ipv4UdpCodec.IPV6_HEADER_LEN
                        val srcPort = ((packetBuffer[udpOffset].toInt() and 0xFF) shl 8) or
                            (packetBuffer[udpOffset + 1].toInt() and 0xFF)
                        val dstPort = ((packetBuffer[udpOffset].toInt() and 0xFF) shl 8) or
                            (packetBuffer[udpOffset + 3].toInt() and 0xFF)

                        if (dstPort != 53) continue

                        val udpPayloadOffset = udpOffset + 8
                        if (length - udpPayloadOffset < 12) continue
                        val dnsPayload = packetBuffer.copyOfRange(udpPayloadOffset, length)

                        if (dnsConcurrencyGate.tryAcquire()) {
                            launch {
                                try {
                                    handleDnsDatagram(
                                        isIpv6 = true,
                                        dnsPayload = dnsPayload,
                                        srcIp = srcIp6,
                                        dstIp = dstIp6,
                                        srcPort = srcPort,
                                        dstPort = dstPort,
                                        primaryUpstreamDns = primaryUpstreamDns,
                                        secondaryUpstreamDns = secondaryUpstreamDns,
                                        adBlockEnabled = adBlockEnabled,
                                        shopeeRedirectLock = shopeeRedirectLock,
                                        tunOutput = outputStream
                                    )
                                } finally {
                                    dnsConcurrencyGate.release()
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Expected EOF/EBADF when TUN fd closes during teardown
            }
        }
    }

    private fun handleDnsDatagram(
        isIpv6: Boolean,
        dnsPayload: ByteArray,
        srcIp: ByteArray,
        dstIp: ByteArray,
        srcPort: Int,
        dstPort: Int,
        primaryUpstreamDns: String,
        secondaryUpstreamDns: String,
        adBlockEnabled: Boolean,
        shopeeRedirectLock: Boolean,
        tunOutput: FileOutputStream
    ) {
        // 1. Local zero-latency AdShield sinkhole check before touching the network
        if (adBlockEnabled) {
            val blockedReply = AdBlockEngine.interceptDnsQueryIfBlocked(
                queryPayload = dnsPayload,
                blockShopeeRedirectMode = shopeeRedirectLock
            )
            if (blockedReply != null) {
                val packet = if (isIpv6) {
                    Ipv4UdpCodec.buildIpv6UdpPacket(
                        srcIp6 = dstIp,
                        dstIp6 = srcIp,
                        srcPort = dstPort,
                        dstPort = srcPort,
                        payload = blockedReply
                    )
                } else {
                    Ipv4UdpCodec.buildIpv4UdpPacket(
                        srcIp = dstIp,
                        dstIp = srcIp,
                        srcPort = dstPort,
                        dstPort = srcPort,
                        payload = blockedReply
                    )
                }
                try {
                    synchronized(tunOutput) {
                        tunOutput.write(packet)
                        tunOutput.flush()
                    }
                    _adsBlockedCount.value = _adsBlockedCount.value + 1L
                    _queriesAccelerated.value = _queriesAccelerated.value + 1L
                } catch (_: Exception) {
                }
                return
            }
        }

        // 2. Forward allowed query over protected upstream IPv4 socket (works for both IPv4 & IPv6
        // client DNS packets because DNS wire payload is transport-agnostic)
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            if (!protect(socket)) return
            socket.soTimeout = 2500

            val upstreamAddr = InetAddress.getByName(
                if (secondaryUpstreamDns.isNotBlank() && dstIp.last() == 1.toByte()) {
                    secondaryUpstreamDns
                } else {
                    primaryUpstreamDns
                }
            )

            socket.connect(upstreamAddr, 53)
            val outPacket = DatagramPacket(dnsPayload, dnsPayload.size)
            socket.send(outPacket)

            val respBuf = ByteArray(4096)
            val inPacket = DatagramPacket(respBuf, respBuf.size)
            socket.receive(inPacket)

            val replyPayload = respBuf.copyOfRange(0, inPacket.length)
            if (!Ipv4UdpCodec.isMatchingDnsResponse(dnsPayload, replyPayload)) return

            val responsePacket = if (isIpv6) {
                Ipv4UdpCodec.buildIpv6UdpPacket(
                    srcIp6 = dstIp,
                    dstIp6 = srcIp,
                    srcPort = dstPort,
                    dstPort = srcPort,
                    payload = replyPayload
                )
            } else {
                Ipv4UdpCodec.buildIpv4UdpPacket(
                    srcIp = dstIp,
                    dstIp = srcIp,
                    srcPort = dstPort,
                    dstPort = srcPort,
                    payload = replyPayload
                )
            }

            synchronized(tunOutput) {
                tunOutput.write(responsePacket)
                tunOutput.flush()
            }
            _queriesAccelerated.value = _queriesAccelerated.value + 1L
        } catch (_: Exception) {
            // Drop timed-out individual query without interrupting the TUN loop
        } finally {
            socket?.close()
        }
    }

    private fun startForegroundWithNotification(providerName: String, dnsIp: String, mtu: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            flags
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TweakerDnsVpnService::class.java).apply { action = ACTION_STOP },
            flags
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(getString(R.string.vpn_notif_title, providerName))
            .setContentText(getString(R.string.vpn_notif_body, dnsIp, mtu))
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.vpn_notif_stop), stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopTunnel() {
        _isRunning.value = false
        _activeDnsSummary.value = null
        serviceScope?.cancel()
        serviceScope = null
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        }
        vpnInterface = null
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }
}
