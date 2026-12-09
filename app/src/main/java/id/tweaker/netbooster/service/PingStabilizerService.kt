package id.tweaker.netbooster.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import id.tweaker.netbooster.MainActivity
import id.tweaker.netbooster.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.random.Random
import kotlin.system.measureNanoTime

/**
 * Foreground service mitigating cellular RRC idle state demotions and Wi-Fi power-save polling.
 *
 * Acquires [WifiManager.WIFI_MODE_FULL_LOW_LATENCY] on API 29+ (falling back to
 * `WIFI_MODE_FULL_HIGH_PERF` on API 26-28) and dispatches lightweight `IPTOS_LOWDELAY`
 * TCP probes at a configurable interval to prevent 150-400ms radio wake-up spikes.
 */
class PingStabilizerService : Service() {

    companion object {
        const val ACTION_START = "id.tweaker.netbooster.action.START_STABILIZER"
        const val ACTION_STOP = "id.tweaker.netbooster.action.STOP_STABILIZER"

        const val EXTRA_TARGET_HOST = "extra_target_host"
        const val EXTRA_INTERVAL_MS = "extra_interval_ms"

        private const val NOTIFICATION_ID = 1002
        private const val CHANNEL_ID = "tweaker_ping_stabilizer_channel"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning

        private val _latestLatencyMs = MutableStateFlow<Long?>(null)
        val latestLatencyMs: StateFlow<Long?> = _latestLatencyMs

        private val _heartbeatCount = MutableStateFlow(0L)
        val heartbeatCount: StateFlow<Long> = _heartbeatCount
    }

    private var serviceScope: CoroutineScope? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopStabilizer()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val targetHost = intent?.getStringExtra(EXTRA_TARGET_HOST) ?: "1.1.1.1"
                val intervalMs = intent?.getLongExtra(EXTRA_INTERVAL_MS, 1500L)?.coerceIn(800L, 8000L) ?: 1500L
                startForegroundWithNotification(targetHost, intervalMs)
                startLowLatencyLoop(targetHost, intervalMs)
                return START_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun startLowLatencyLoop(targetHost: String, intervalMs: Long) {
        stopStabilizer()
        acquireLowLatencyWifiLock()

        _isRunning.value = true
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope

        scope.launch {
            while (isActive && _isRunning.value) {
                val physicalNet = findPhysicalNetwork()
                val rtt = sendPhysicalUdpHeartbeat(targetHost, physicalNet)
                    ?: sendPhysicalTcpHeartbeat(targetHost, physicalNet)
                if (rtt != null) {
                    _latestLatencyMs.value = rtt
                    _heartbeatCount.value = _heartbeatCount.value + 1L
                } else {
                    _latestLatencyMs.value = null
                }
                delay(intervalMs)
            }
        }
    }

    private fun findPhysicalNetwork(): Network? {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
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

    private fun sendPhysicalUdpHeartbeat(targetHost: String, physicalNet: Network?): Long? {
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            socket.soTimeout = 1400
            socket.trafficClass = 0x10 // IPTOS_LOWDELAY
            physicalNet?.bindSocket(socket)

            val txHi = Random.nextInt(1, 255).toByte()
            val txLo = Random.nextInt(1, 255).toByte()
            val query = byteArrayOf(
                txHi, txLo, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                0x07, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(),
                'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
                0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
                0x00, 0x00, 0x01, 0x00, 0x01
            )
            val addr = InetAddress.getByName(targetHost)
            val out = DatagramPacket(query, query.size, addr, 53)
            val inBuf = ByteArray(256)
            val inPkt = DatagramPacket(inBuf, inBuf.size)
            val rttNs = measureNanoTime {
                socket.send(out)
                socket.receive(inPkt)
            }
            if (inPkt.length >= 12 && inBuf[0] == txHi && inBuf[1] == txLo) {
                (rttNs / 1_000_000L).coerceAtLeast(1L)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            socket?.close()
        }
    }

    private fun sendPhysicalTcpHeartbeat(targetHost: String, physicalNet: Network?): Long? {
        return try {
            var rttNs = 0L
            val sock = physicalNet?.socketFactory?.createSocket() ?: Socket()
            sock.use { socket ->
                socket.tcpNoDelay = true
                socket.keepAlive = true
                socket.trafficClass = 0x10
                rttNs = measureNanoTime {
                    socket.connect(InetSocketAddress(targetHost, 443), 1400)
                }
            }
            (rttNs / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        }
    }

    private fun acquireLowLatencyWifiLock() {
        try {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wifiManager.createWifiLock(lockMode, "TweakerNetBooster::LowLatencyLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
        }
    }

    private fun startForegroundWithNotification(targetHost: String, intervalMs: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.stabilizer_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, PingStabilizerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle(getString(R.string.stabilizer_notif_title))
            .setContentText(getString(R.string.stabilizer_notif_body, intervalMs, targetHost))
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

    private fun stopStabilizer() {
        _isRunning.value = false
        serviceScope?.cancel()
        serviceScope = null
        try {
            if (wifiLock?.isHeld == true) {
                wifiLock?.release()
            }
        } catch (_: Exception) {
        }
        wifiLock = null
    }

    override fun onDestroy() {
        stopStabilizer()
        super.onDestroy()
    }
}
