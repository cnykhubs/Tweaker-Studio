package id.tweaker.netbooster.engine

import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ByteSegment(
    val index: Int,
    val startByte: Long,
    val endByte: Long
) {
    val length: Long get() = (endByte - startByte) + 1L
}

data class RemoteResourceProbe(
    val finalUrl: String,
    val fileName: String,
    val contentLength: Long,
    val acceptsRanges: Boolean,
    val etagOrLastModified: String?
)

data class SegmentProgressSnapshot(
    val segmentIndex: Int,
    val downloadedBytes: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class DownloadTelemetry(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedMbps: Double,
    val activeStreams: Int,
    val segments: List<SegmentProgressSnapshot>
)

/**
 * Multi-connection HTTP/HTTPS segmented download engine (RFC 7233 `Range` requests)
 * with enlarged 256 KiB `SO_RCVBUF` TCP window scaling and exponential backoff auto-resume.
 */
object SegmentedDownloadPlanner {

    private const val MIN_SEGMENT_SIZE_BYTES = 256 * 1024L // 256 KiB floor per stream

    /**
     * Splits [contentLength] into [requestedStreams] contiguous inclusive byte ranges.
     * Falls back to a single stream when [contentLength] is unknown (`<= 0`) or [acceptsRanges] is false.
     */
    fun planSegments(
        contentLength: Long,
        acceptsRanges: Boolean,
        requestedStreams: Int
    ): List<ByteSegment> {
        val safeStreams = requestedStreams.coerceIn(1, 16)
        if (!acceptsRanges || contentLength <= 0L || safeStreams == 1) {
            return listOf(
                ByteSegment(
                    index = 0,
                    startByte = 0L,
                    endByte = if (contentLength > 0L) contentLength - 1L else -1L
                )
            )
        }

        val maxViableStreams = (contentLength / MIN_SEGMENT_SIZE_BYTES).toInt().coerceAtLeast(1)
        val streamCount = minOf(safeStreams, maxViableStreams)
        val baseChunk = contentLength / streamCount
        val remainder = contentLength % streamCount

        val segments = ArrayList<ByteSegment>(streamCount)
        var cursor = 0L
        for (i in 0 until streamCount) {
            val extra = if (i < remainder) 1L else 0L
            val segLen = baseChunk + extra
            val end = cursor + segLen - 1L
            segments.add(ByteSegment(index = i, startByte = cursor, endByte = end))
            cursor = end + 1L
        }
        return segments
    }

    /**
     * Resolves a clean filename from `Content-Disposition` header or URL path.
     */
    fun resolveFileName(url: String, contentDisposition: String?): String {
        if (!contentDisposition.isNullOrBlank()) {
            val utf8Match = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE)
                .find(contentDisposition)?.groupValues?.getOrNull(1)
            val plainMatch = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
                .find(contentDisposition)?.groupValues?.getOrNull(1)
            val candidate = (utf8Match ?: plainMatch)?.trim()
            if (!candidate.isNullOrBlank()) {
                return sanitizeFileName(candidate)
            }
        }
        val pathSegment = try {
            URL(url).path.substringAfterLast('/').substringBefore('?')
        } catch (_: Exception) {
            ""
        }
        return sanitizeFileName(pathSegment.ifBlank { "tweaker_download_${System.currentTimeMillis()}.bin" })
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(120).ifBlank { "download.bin" }
    }
}

class HighThroughputSocketFactory(
    private val delegate: SSLSocketFactory = SSLSocketFactory.getDefault() as SSLSocketFactory,
    private val recvBufferBytes: Int = 256 * 1024
) : SSLSocketFactory() {

    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

    private fun tune(socket: Socket): Socket {
        try {
            socket.receiveBufferSize = recvBufferBytes
            socket.tcpNoDelay = true
            socket.keepAlive = true
            // DSCP AF11 / Throughput class (0x08 = IPTOS_THROUGHPUT)
            socket.trafficClass = 0x08
        } catch (_: Exception) {
        }
        return socket
    }

    override fun createSocket(s: Socket?, host: String?, port: Int, autoClose: Boolean): Socket =
        tune(delegate.createSocket(s, host, port, autoClose))

    override fun createSocket(host: String?, port: Int): Socket =
        tune(delegate.createSocket(host, port))

    override fun createSocket(host: String?, port: Int, localHost: java.net.InetAddress?, localPort: Int): Socket =
        tune(delegate.createSocket(host, port, localHost, localPort))

    override fun createSocket(host: java.net.InetAddress?, port: Int): Socket =
        tune(delegate.createSocket(host, port))

    override fun createSocket(address: java.net.InetAddress?, port: Int, localAddress: java.net.InetAddress?, localPort: Int): Socket =
        tune(delegate.createSocket(address, port, localAddress, localPort))
}

class ParallelDownloadEngine {

    private val highThroughputTlsFactory = HighThroughputSocketFactory()

    /**
     * Probes the target URL with `Range: bytes=0-0` (more reliable across CDNs than `HEAD`,
     * which some signed object-storage URLs reject with 403).
     */
    suspend fun probeResource(targetUrl: String): RemoteResourceProbe = withContext(Dispatchers.IO) {
        val conn = openTunedConnection(targetUrl).apply {
            requestMethod = "GET"
            setRequestProperty("Range", "bytes=0-0")
            setRequestProperty("Accept-Encoding", "identity")
        }
        try {
            val code = conn.responseCode
            val finalUrl = conn.url.toString()
            val disposition = conn.getHeaderField("Content-Disposition")
            val etag = conn.getHeaderField("ETag") ?: conn.getHeaderField("Last-Modified")
            val contentRange = conn.getHeaderField("Content-Range")
            val acceptRangesHeader = conn.getHeaderField("Accept-Ranges")

            val totalLength: Long
            val supportsRange: Boolean

            if (code == HttpURLConnection.HTTP_PARTIAL && contentRange != null && contentRange.contains('/')) {
                val totalPart = contentRange.substringAfterLast('/').trim()
                totalLength = totalPart.toLongOrNull() ?: -1L
                supportsRange = totalLength > 0L
            } else {
                totalLength = conn.contentLengthLong
                supportsRange = acceptRangesHeader?.equals("bytes", ignoreCase = true) == true && totalLength > 0L
            }

            try {
                conn.inputStream?.close()
            } catch (_: Exception) {
            }

            RemoteResourceProbe(
                finalUrl = finalUrl,
                fileName = SegmentedDownloadPlanner.resolveFileName(finalUrl, disposition),
                contentLength = totalLength,
                acceptsRanges = supportsRange,
                etagOrLastModified = etag
            )
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Executes a parallel multi-stream download into [destinationFile], automatically retrying
     * stalled or dropped TCP connections from the exact byte offset where each worker stopped.
     */
    suspend fun downloadToFile(
        probe: RemoteResourceProbe,
        destinationFile: File,
        streamCount: Int,
        onProgress: (DownloadTelemetry) -> Unit
    ): File = withContext(Dispatchers.IO) {
        destinationFile.parentFile?.mkdirs()

        val segments = SegmentedDownloadPlanner.planSegments(
            contentLength = probe.contentLength,
            acceptsRanges = probe.acceptsRanges,
            requestedStreams = streamCount
        )

        if (probe.contentLength > 0L) {
            RandomAccessFile(destinationFile, "rw").use { raf ->
                raf.setLength(probe.contentLength)
            }
        }

        val perSegmentDownloaded = Array(segments.size) { AtomicLong(0L) }
        val totalDownloaded = AtomicLong(0L)
        val startNs = System.nanoTime()

        coroutineScope {
            val reporterJob = launch {
                while (isActive) {
                    val bytesNow = totalDownloaded.get()
                    val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    val mbps = (bytesNow * 8.0) / (elapsedSec * 1_000_000.0)
                    val snapshots = segments.mapIndexed { idx, seg ->
                        SegmentProgressSnapshot(
                            segmentIndex = idx,
                            downloadedBytes = perSegmentDownloaded[idx].get(),
                            totalBytes = if (seg.endByte >= 0L) seg.length else -1L
                        )
                    }
                    onProgress(
                        DownloadTelemetry(
                            downloadedBytes = bytesNow,
                            totalBytes = probe.contentLength,
                            speedMbps = mbps,
                            activeStreams = segments.size,
                            segments = snapshots
                        )
                    )
                    delay(200L)
                }
            }

            try {
                segments.map { segment ->
                    async(Dispatchers.IO) {
                        downloadSingleSegmentWithRetry(
                            url = probe.finalUrl,
                            etag = probe.etagOrLastModified,
                            destinationFile = destinationFile,
                            segment = segment,
                            multiPart = segments.size > 1 || probe.acceptsRanges,
                            segmentCounter = perSegmentDownloaded[segment.index],
                            totalCounter = totalDownloaded
                        )
                    }
                }.awaitAll()
            } finally {
                reporterJob.cancel()
            }

            val finalBytes = totalDownloaded.get()
            val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            val avgMbps = (finalBytes * 8.0) / (totalSec * 1_000_000.0)
            onProgress(
                DownloadTelemetry(
                    downloadedBytes = finalBytes,
                    totalBytes = if (probe.contentLength > 0L) probe.contentLength else finalBytes,
                    speedMbps = avgMbps,
                    activeStreams = segments.size,
                    segments = segments.mapIndexed { idx, seg ->
                        val dl = perSegmentDownloaded[idx].get()
                        SegmentProgressSnapshot(idx, dl, if (seg.endByte >= 0L) seg.length else dl)
                    }
                )
            )
        }

        destinationFile
    }

    private suspend fun downloadSingleSegmentWithRetry(
        url: String,
        etag: String?,
        destinationFile: File,
        segment: ByteSegment,
        multiPart: Boolean,
        segmentCounter: AtomicLong,
        totalCounter: AtomicLong
    ) {
        var attempt = 0
        val maxRetries = 4

        while (true) {
            val alreadyRead = segmentCounter.get()
            if (segment.endByte >= 0L && alreadyRead >= segment.length) {
                return
            }

            val resumeStart = segment.startByte + alreadyRead
            try {
                val conn = openTunedConnection(url).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept-Encoding", "identity")
                    if (multiPart && segment.endByte >= 0L) {
                        setRequestProperty("Range", "bytes=$resumeStart-${segment.endByte}")
                        if (!etag.isNullOrBlank() && alreadyRead > 0L) {
                            setRequestProperty("If-Range", etag)
                        }
                    }
                }

                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("HTTP $code")
                    }

                    RandomAccessFile(destinationFile, "rw").use { raf ->
                        val writeOffset = if (code == HttpURLConnection.HTTP_PARTIAL) {
                            resumeStart
                        } else {
                            // Server ignored `Range` and returned HTTP 200 full body from byte 0:
                            // reset previously counted bytes for this segment before writing.
                            val prior = segmentCounter.getAndSet(0L)
                            if (prior > 0L) totalCounter.addAndGet(-prior)
                            0L
                        }
                        raf.seek(writeOffset)
                        val buffer = ByteArray(64 * 1024)
                        conn.inputStream.use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                raf.write(buffer, 0, read)
                                segmentCounter.addAndGet(read.toLong())
                                totalCounter.addAndGet(read.toLong())
                            }
                        }
                    }
                    return
                } finally {
                    conn.disconnect()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                attempt++
                if (attempt > maxRetries || (!multiPart && segmentCounter.get() > 0L)) {
                    throw e
                }
                // Exponential backoff (400ms, 800ms, 1600ms, 3200ms) for cellular handovers / signal dips
                delay(400L * (1L shl (attempt - 1)))
            }
        }
    }

    private fun openTunedConnection(targetUrl: String): HttpURLConnection {
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 8000
            readTimeout = 12000
            useCaches = false
            setRequestProperty("User-Agent", "TweakerNetBooster/1.2 (Android; MultiStream-Range)")
            setRequestProperty("Connection", "keep-alive")
        }
        if (conn is HttpsURLConnection) {
            conn.sslSocketFactory = highThroughputTlsFactory
        }
        return conn
    }
}
