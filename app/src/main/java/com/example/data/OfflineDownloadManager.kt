package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Real OkHttp streaming offline video download manager storing MP4 files under filesDir/downloads/.
 * Enforces user Wi-Fi-only preference and exposes real-time progress and exact disk usage.
 */
class OfflineDownloadManager(context: Context) {
    private val appContext = context.applicationContext
    private val downloadsDir = File(appContext.filesDir, "downloads").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val _downloads = MutableStateFlow<Map<String, DownloadRecord>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadRecord>> = _downloads.asStateFlow()

    init {
        scanExistingDownloads()
    }

    private fun isValidMp4File(file: File): Boolean {
        if (!file.exists() || file.length() <= 4096L) return false
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(12)
                val read = input.read(header)
                read >= 8 &&
                    header[4] == 'f'.code.toByte() &&
                    header[5] == 't'.code.toByte() &&
                    header[6] == 'y'.code.toByte() &&
                    header[7] == 'p'.code.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun scanExistingDownloads() {
        val found = mutableMapOf<String, DownloadRecord>()
        (VideoCatalog.videos + VideoCatalog.shorts).forEach { video ->
            val file = videoFile(video.id)
            if (file.exists()) {
                if (isValidMp4File(file)) {
                    found[video.id] = DownloadRecord(
                        videoId = video.id,
                        status = DownloadStatus.COMPLETED,
                        progress = 1f,
                        downloadedBytes = file.length(),
                        totalBytes = file.length(),
                        localPath = file.absolutePath,
                        quality = DownloadQuality.Q720P
                    )
                } else {
                    file.delete()
                }
            }
        }
        _downloads.value = found
    }

    fun videoFile(videoId: String): File {
        val safeName = videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(downloadsDir, "$safeName.mp4")
    }

    fun localFileUriOrNull(videoId: String): String? {
        val record = _downloads.value[videoId]
        if (record?.status == DownloadStatus.COMPLETED && !record.localPath.isNullOrBlank()) {
            val file = File(record.localPath)
            if (isValidMp4File(file)) {
                return file.toURI().toString()
            }
        }
        return null
    }

    fun totalUsedBytes(): Long {
        return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun availableStorageBytes(): Long {
        return try {
            val stat = StatFs(downloadsDir.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    private fun isOnWifi(): Boolean {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun startDownload(
        video: VideoItem,
        quality: DownloadQuality,
        wifiOnly: Boolean
    ) {
        if (activeJobs.containsKey(video.id)) return
        val targetFile = videoFile(video.id)
        if (isValidMp4File(targetFile)) {
            _downloads.update {
                it + (video.id to DownloadRecord(
                    videoId = video.id,
                    status = DownloadStatus.COMPLETED,
                    progress = 1f,
                    downloadedBytes = targetFile.length(),
                    totalBytes = targetFile.length(),
                    localPath = targetFile.absolutePath,
                    quality = quality
                ))
            }
            return
        } else if (targetFile.exists()) {
            targetFile.delete()
        }

        if (wifiOnly && !isOnWifi()) {
            _downloads.update {
                it + (video.id to DownloadRecord(
                    videoId = video.id,
                    status = DownloadStatus.WAITING_WIFI,
                    progress = 0f,
                    quality = quality,
                    errorMessage = "Waiting for Wi-Fi (Wi-Fi only enabled)"
                ))
            }
            return
        }

        _downloads.update {
            it + (video.id to DownloadRecord(
                videoId = video.id,
                status = DownloadStatus.QUEUED,
                progress = 0f,
                quality = quality
            ))
        }

        val job = scope.launch {
            val tempFile = File(downloadsDir, "${targetFile.name}.part")
            try {
                val request = Request.Builder().url(video.streamUrl).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                    if (contentType.isNotEmpty() &&
                        !contentType.startsWith("video/") &&
                        !contentType.startsWith("application/octet-stream")
                    ) {
                        throw IllegalStateException("Unexpected stream type: $contentType")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val total = body.contentLength()
                    var downloaded = 0L
                    var lastEmit = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit > 120L || (total > 0 && downloaded >= total)) {
                                    lastEmit = now
                                    val progress = if (total > 0) {
                                        (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 0.99f)
                                    } else {
                                        0.5f
                                    }
                                    _downloads.update { map ->
                                        map + (video.id to DownloadRecord(
                                            videoId = video.id,
                                            status = DownloadStatus.DOWNLOADING,
                                            progress = progress,
                                            downloadedBytes = downloaded,
                                            totalBytes = total.coerceAtLeast(downloaded),
                                            quality = quality
                                        ))
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                    if (!isValidMp4File(tempFile)) {
                        tempFile.delete()
                        throw IllegalStateException("Downloaded file is not a valid MP4 video")
                    }
                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    _downloads.update { map ->
                        map + (video.id to DownloadRecord(
                            videoId = video.id,
                            status = DownloadStatus.COMPLETED,
                            progress = 1f,
                            downloadedBytes = targetFile.length(),
                            totalBytes = targetFile.length(),
                            localPath = targetFile.absolutePath,
                            quality = quality
                        ))
                    }
                }
            } catch (e: CancellationException) {
                if (tempFile.exists()) tempFile.delete()
                _downloads.update { it - video.id }
                throw e
            } catch (e: Exception) {
                Log.w("OfflineDownload", "Failed downloading ${video.id}: ${e.message}", e)
                if (tempFile.exists()) tempFile.delete()
                _downloads.update { map ->
                    map + (video.id to DownloadRecord(
                        videoId = video.id,
                        status = DownloadStatus.FAILED,
                        progress = 0f,
                        quality = quality,
                        errorMessage = e.localizedMessage ?: "Download failed"
                    ))
                }
            } finally {
                activeJobs.remove(video.id)
            }
        }
        activeJobs[video.id] = job
    }

    fun removeDownload(videoId: String) {
        activeJobs.remove(videoId)?.cancel()
        val file = videoFile(videoId)
        val part = File(downloadsDir, "${file.name}.part")
        if (file.exists()) file.delete()
        if (part.exists()) part.delete()
        _downloads.update { it - videoId }
    }

    fun clearAllDownloads() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        downloadsDir.listFiles()?.forEach { it.delete() }
        _downloads.value = emptyMap()
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format("%.2f GB", mb / 1024.0)
    } else {
        String.format("%.1f MB", mb)
    }
}
