package id.tweaker.netbooster.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.os.PowerManager
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import id.tweaker.netbooster.MainActivity
import id.tweaker.netbooster.R
import id.tweaker.netbooster.engine.ParallelDownloadEngine
import id.tweaker.netbooster.engine.SegmentProgressSnapshot
import java.io.File
import java.io.FileInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TurboDownloadPhase {
    IDLE, PROBING, DOWNLOADING, COMPLETED, FAILED, CANCELLED
}

data class TurboDownloadState(
    val phase: TurboDownloadPhase = TurboDownloadPhase.IDLE,
    val url: String = "",
    val fileName: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedMbps: Double = 0.0,
    val activeStreams: Int = 8,
    val supportsRange: Boolean = true,
    val segments: List<SegmentProgressSnapshot> = emptyList(),
    val savedLocation: String? = null,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Foreground multi-stream HTTP/HTTPS download accelerator (`foregroundServiceType="dataSync"`).
 *
 * Holds a partial CPU [PowerManager.WakeLock] and low-latency [WifiManager.WifiLock] for the
 * duration of the transfer so screen-off Doze transitions do not throttle TCP receive windows.
 * Exports completed files to the public `Downloads/TweakerBoost` directory via [MediaStore] on API 29+.
 */
class TurboDownloadService : Service() {

    companion object {
        const val ACTION_START_DOWNLOAD = "id.tweaker.netbooster.action.START_TURBO_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "id.tweaker.netbooster.action.CANCEL_TURBO_DOWNLOAD"

        const val EXTRA_URL = "extra_download_url"
        const val EXTRA_STREAM_COUNT = "extra_stream_count"

        private const val NOTIFICATION_ID = 1003
        private const val CHANNEL_ID = "tweaker_turbo_download_channel"

        private val _state = MutableStateFlow(TurboDownloadState())
        val state: StateFlow<TurboDownloadState> = _state.asStateFlow()
    }

    private val engine = ParallelDownloadEngine()
    private var serviceScope: CoroutineScope? = null
    private var activeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_DOWNLOAD -> {
                activeJob?.cancel()
                _state.update { it.copy(phase = TurboDownloadPhase.CANCELLED) }
                releaseLocks()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_DOWNLOAD -> {
                val targetUrl = intent.getStringExtra(EXTRA_URL)?.trim().orEmpty()
                val streamCount = intent.getIntExtra(EXTRA_STREAM_COUNT, 8).coerceIn(1, 16)
                if (targetUrl.isBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundProgress("Preparing...", 0, 0.0, streamCount)
                launchAcceleratedDownload(targetUrl, streamCount)
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ (API 35) 6-hour dataSync FGS quota callback: gracefully cancel and release locks
        activeJob?.cancel()
        releaseLocks()
        stopSelf()
    }

    private fun launchAcceleratedDownload(url: String, streamCount: Int) {
        activeJob?.cancel()
        if (serviceScope == null) {
            serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        }

        acquireTransferLocks()

        activeJob = serviceScope?.launch {
            val stagingDir = File(cacheDir, "turbo_staging").apply { mkdirs() }
            var stagingFile: File? = null

            try {
                _state.value = TurboDownloadState(
                    phase = TurboDownloadPhase.PROBING,
                    url = url,
                    activeStreams = streamCount
                )

                val probe = engine.probeResource(url)
                stagingFile = File(stagingDir, probe.fileName)

                _state.update {
                    it.copy(
                        phase = TurboDownloadPhase.DOWNLOADING,
                        fileName = probe.fileName,
                        totalBytes = probe.contentLength,
                        supportsRange = probe.acceptsRanges
                    )
                }

                var lastNotifMs = 0L
                engine.downloadToFile(
                    probe = probe,
                    destinationFile = stagingFile,
                    streamCount = streamCount
                ) { telemetry ->
                    _state.update { prev ->
                        prev.copy(
                            downloadedBytes = telemetry.downloadedBytes,
                            totalBytes = telemetry.totalBytes,
                            speedMbps = telemetry.speedMbps,
                            activeStreams = telemetry.activeStreams,
                            segments = telemetry.segments
                        )
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastNotifMs >= 650L) {
                        lastNotifMs = now
                        val pct = if (telemetry.totalBytes > 0L) {
                            ((telemetry.downloadedBytes * 100L) / telemetry.totalBytes).toInt().coerceIn(0, 100)
                        } else 0
                        updateNotification(probe.fileName, pct, telemetry.speedMbps, telemetry.activeStreams)
                    }
                }

                val exportedPath = exportToPublicDownloads(stagingFile, probe.fileName)
                stagingFile.delete()

                _state.update {
                    it.copy(
                        phase = TurboDownloadPhase.COMPLETED,
                        savedLocation = exportedPath
                    )
                }
            } catch (e: Exception) {
                stagingFile?.delete()
                if (_state.value.phase != TurboDownloadPhase.CANCELLED) {
                    _state.update {
                        it.copy(
                            phase = TurboDownloadPhase.FAILED,
                            errorMessage = e.message ?: "Transfer interrupted"
                        )
                    }
                }
            } finally {
                releaseLocks()
                stopSelf()
            }
        }
    }

    private fun exportToPublicDownloads(sourceFile: File, fileName: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = applicationContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TweakerBoost")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return "Downloads/TweakerBoost/$fileName"
            }
        }

        val fallbackDir = File(
            getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir,
            "TweakerBoost"
        ).apply { mkdirs() }
        val target = File(fallbackDir, fileName)
        sourceFile.copyTo(target, overwrite = true)
        return target.absolutePath
    }

    private fun acquireTransferLocks() {
        releaseLocks()
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TweakerNetBooster::TurboDownloadWake")?.apply {
                setReferenceCounted(false)
                acquire(60 * 60 * 1000L) // 1 hour safety cap
            }
        } catch (_: Exception) {
        }

        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm?.createWifiLock(mode, "TweakerNetBooster::TurboDownloadWifi")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null

        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {
        }
        wifiLock = null
    }

    private fun startForegroundProgress(fileName: String, percent: Int, speedMbps: Double, streams: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.download_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }

        val notification = buildProgressNotification(fileName, percent, speedMbps, streams)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(fileName: String, percent: Int, speedMbps: Double, streams: Int) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(NOTIFICATION_ID, buildProgressNotification(fileName, percent, speedMbps, streams))
    }

    private fun buildProgressNotification(fileName: String, percent: Int, speedMbps: Double, streams: Int): Notification {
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
        val cancelIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, TurboDownloadService::class.java).apply { action = ACTION_CANCEL_DOWNLOAD },
            flags
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.download_notif_title, fileName))
            .setContentText(getString(R.string.download_notif_body, percent, speedMbps, streams))
            .setProgress(100, percent, percent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.vpn_notif_stop), cancelIntent)
            .build()
    }

    override fun onDestroy() {
        activeJob?.cancel()
        serviceScope?.cancel()
        releaseLocks()
        super.onDestroy()
    }
}
