package com.example.data.download

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.VideoQuality
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class StorageStats(
    val downloadsUsedBytes: Long = 0L,
    val cacheUsedBytes: Long = 0L,
    val downloadedFileCount: Int = 0,
    val deviceAvailableBytes: Long = 0L,
    val deviceTotalBytes: Long = 0L,
    val storagePathLabel: String = "Downloads/DownloadZone"
)

sealed class DuplicateCheckResult {
    data object None : DuplicateCheckResult()
    data class Active(val existing: DownloadEntity) : DuplicateCheckResult()
    data class Completed(val existing: DownloadEntity) : DuplicateCheckResult()
}

class DownloadEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedFlags = ConcurrentHashMap<Long, Boolean>()
    private val cancelledFlags = ConcurrentHashMap<Long, Boolean>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .build()

    private val inspector = DirectVideoInspector(client)
    private val streamTransfer = DirectStreamTransfer(client)

    fun getDownloadsDirectory(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        return File(base, "DownloadZone").apply { if (!exists()) mkdirs() }
    }

    fun getDestinationDisplayLabel(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "Downloads/DownloadZone"
        } else {
            "Movies/DownloadZone"
        }
    }

    private fun getThumbnailsDirectory(): File {
        return File(context.filesDir, "thumbnails").apply { if (!exists()) mkdirs() }
    }

    private fun getPreviewCacheDirectory(): File {
        return File(context.cacheDir, "previews").apply { if (!exists()) mkdirs() }
    }

    fun isNetworkAvailable(wifiOnly: Boolean): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false
        return if (wifiOnly) {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else {
            true
        }
    }

    suspend fun inspectRemoteVideo(validation: UrlValidationResult.Valid): VideoProbeResult =
        withContext(Dispatchers.IO) {
            if (!isNetworkAvailable(wifiOnly = false)) {
                return@withContext VideoProbeResult.Error("No active internet connection detected.")
            }
            val probe = inspector.inspect(validation, getDestinationDisplayLabel())
            if (probe !is VideoProbeResult.Success) return@withContext probe

            val previewThumb = extractRemotePreviewFrame(probe.info.resolvedUrl)
            VideoProbeResult.Success(probe.info.copy(previewThumbnailPath = previewThumb))
        }

    suspend fun checkDuplicate(resolvedUrl: String): DuplicateCheckResult = withContext(Dispatchers.IO) {
        val active = downloadDao.findActiveByUrl(resolvedUrl)
        if (active != null) {
            return@withContext DuplicateCheckResult.Active(active)
        }
        val completed = downloadDao.findCompletedByUrl(resolvedUrl)
        if (completed != null) {
            val fileExists = !completed.localFilePath.isNullOrBlank() && File(completed.localFilePath).exists()
            if (fileExists) {
                return@withContext DuplicateCheckResult.Completed(completed)
            }
        }
        DuplicateCheckResult.None
    }

    suspend fun enqueueDownload(
        validation: UrlValidationResult.Valid,
        selectedQuality: VideoQuality,
        wifiOnly: Boolean,
        autoThumbnails: Boolean,
        customTitle: String? = null,
        probedInfo: RemoteVideoInfo? = null
    ): Long {
        val preferredFileName = probedInfo?.fileName ?: validation.originalFileName
        val initialTitle = customTitle?.takeIf { it.isNotBlank() } ?: preferredFileName
        val entity = DownloadEntity(
            sourceUrl = probedInfo?.resolvedUrl ?: validation.resolvedUrl,
            title = initialTitle,
            fileName = preferredFileName,
            platformName = validation.platformName,
            qualityLabel = selectedQuality.label,
            availableQualities = "${selectedQuality.label}, Original Source",
            status = DownloadStatus.ANALYZING.name,
            totalBytes = probedInfo?.contentLengthBytes ?: -1L,
            supportsRangeResume = probedInfo?.supportsRangeResume ?: false,
            mimeType = probedInfo?.mimeType ?: DirectVideoInspector.mimeFromFileName(preferredFileName),
            destinationLabel = getDestinationDisplayLabel(),
            thumbnailPath = probedInfo?.previewThumbnailPath,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val id = downloadDao.insert(entity)
        startOrResumeInternal(
            downloadId = id,
            preferredFileName = preferredFileName,
            wifiOnly = wifiOnly,
            autoThumbnails = autoThumbnails
        )
        return id
    }

    fun pauseDownload(downloadId: Long) {
        pausedFlags[downloadId] = true
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        scope.launch {
            val current = downloadDao.getById(downloadId) ?: return@launch
            if (current.supportsRangeResume &&
                (current.downloadStatus == DownloadStatus.DOWNLOADING ||
                    current.downloadStatus == DownloadStatus.ANALYZING ||
                    current.downloadStatus == DownloadStatus.QUEUED)
            ) {
                downloadDao.update(
                    current.copy(
                        status = DownloadStatus.PAUSED.name,
                        speedBytesPerSec = 0L,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun resumeDownload(downloadId: Long, wifiOnly: Boolean, autoThumbnails: Boolean) {
        pausedFlags.remove(downloadId)
        cancelledFlags.remove(downloadId)
        scope.launch {
            val current = downloadDao.getById(downloadId)
            val fallbackName = current?.fileName?.ifBlank { "video_$downloadId.mp4" } ?: "video_$downloadId.mp4"
            startOrResumeInternal(
                downloadId = downloadId,
                preferredFileName = fallbackName,
                wifiOnly = wifiOnly,
                autoThumbnails = autoThumbnails
            )
        }
    }

    fun cancelDownload(downloadId: Long) {
        cancelledFlags[downloadId] = true
        pausedFlags.remove(downloadId)
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        scope.launch {
            val current = downloadDao.getById(downloadId) ?: return@launch
            deletePartialFiles(current)
            downloadDao.update(
                current.copy(
                    status = DownloadStatus.CANCELLED.name,
                    speedBytesPerSec = 0L,
                    downloadedBytes = 0L,
                    errorMessage = "Cancelled by user.",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteDownloadAndFiles(downloadId: Long) = withContext(Dispatchers.IO) {
        cancelledFlags[downloadId] = true
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        val existing = downloadDao.getById(downloadId)
        if (existing != null) {
            deletePartialFiles(existing)
            val downloadsDir = getDownloadsDirectory()
            val thumbsDir = getThumbnailsDirectory()
            val previewDir = getPreviewCacheDirectory()
            existing.localFilePath?.let { path ->
                runCatching {
                    val file = File(path)
                    if (UrlValidator.isConfinedInside(downloadsDir, file) && file.exists()) {
                        file.delete()
                    }
                }
            }
            existing.mediaStoreUri?.let { uriStr ->
                runCatching {
                    context.contentResolver.delete(Uri.parse(uriStr), null, null)
                }
            }
            existing.thumbnailPath?.let { path ->
                runCatching {
                    val thumb = File(path)
                    val isManagedThumb = UrlValidator.isConfinedInside(thumbsDir, thumb) ||
                        UrlValidator.isConfinedInside(previewDir, thumb)
                    if (isManagedThumb && thumb.exists()) {
                        thumb.delete()
                    }
                }
            }
        }
        downloadDao.deleteById(downloadId)
    }

    suspend fun clearInactiveQueueItems() = withContext(Dispatchers.IO) {
        downloadDao.clearInactiveQueueItems()
    }

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val dir = getDownloadsDirectory()
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") }.orEmpty()
        val used = files.sumOf { it.length() }
        val cacheBytes = dirSize(context.cacheDir) + dirSize(getThumbnailsDirectory())
        val statFs = runCatching { StatFs(dir.absolutePath) }.getOrNull()
        val available = statFs?.availableBytes ?: 0L
        val total = statFs?.totalBytes ?: 0L
        StorageStats(
            downloadsUsedBytes = used,
            cacheUsedBytes = cacheBytes,
            downloadedFileCount = files.size,
            deviceAvailableBytes = available,
            deviceTotalBytes = total,
            storagePathLabel = getDestinationDisplayLabel()
        )
    }

    suspend fun clearAppCache(): Long = withContext(Dispatchers.IO) {
        val before = dirSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        before
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun startOrResumeInternal(
        downloadId: Long,
        preferredFileName: String,
        wifiOnly: Boolean,
        autoThumbnails: Boolean
    ) {
        activeJobs[downloadId]?.cancel()
        val job = scope.launch {
            val item = downloadDao.getById(downloadId) ?: return@launch
            try {
                if (!isNetworkAvailable(wifiOnly)) {
                    val msg = if (wifiOnly) {
                        "Wi-Fi Only mode is enabled. Connect to Wi-Fi or turn off Wi-Fi Only in Settings."
                    } else {
                        "No active internet connection detected."
                    }
                    markFailed(item, msg)
                    return@launch
                }

                downloadDao.update(
                    item.copy(
                        status = DownloadStatus.ANALYZING.name,
                        errorMessage = null,
                        updatedAt = System.currentTimeMillis()
                    )
                )

                val downloadsDir = getDownloadsDirectory()
                val existingTargetFile = item.localFilePath
                    ?.takeIf { it.isNotBlank() }
                    ?.let { File(it) }

                var latestEntity = item

                val result = streamTransfer.execute(
                    sourceUrl = item.sourceUrl,
                    downloadsDir = downloadsDir,
                    existingTargetFile = existingTargetFile,
                    preferredFileName = preferredFileName,
                    availableSpaceBytes = {
                        runCatching { StatFs(downloadsDir.absolutePath).availableBytes }.getOrDefault(0L)
                    },
                    isPaused = { pausedFlags[downloadId] == true },
                    isCancelled = { cancelledFlags[downloadId] == true },
                    isJobActive = { isActive },
                    onMetadataReady = { meta ->
                        latestEntity = latestEntity.copy(
                            fileName = meta.fileName,
                            localFilePath = meta.finalFile.absolutePath,
                            mimeType = meta.mimeType,
                            totalBytes = meta.totalBytes,
                            downloadedBytes = meta.downloadedBytes,
                            supportsRangeResume = meta.supportsRangeResume,
                            destinationLabel = getDestinationDisplayLabel(),
                            status = DownloadStatus.DOWNLOADING.name,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        )
                        downloadDao.update(latestEntity)
                    },
                    onProgress = { downloaded, total, speed ->
                        downloadDao.updateProgress(
                            id = downloadId,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            speedBytesPerSec = speed,
                            status = DownloadStatus.DOWNLOADING.name
                        )
                    }
                )

                when (result) {
                    is StreamTransferResult.Completed -> {
                        val exportedUri = publishToPublicDownloads(
                            sourceFile = result.finalFile,
                            displayName = result.fileName,
                            mimeType = result.mimeType
                        )
                        val meta = extractLocalVideoMetadata(
                            videoFile = result.finalFile,
                            downloadId = downloadId,
                            extractThumb = autoThumbnails
                        )
                        val finalEntity = latestEntity.copy(
                            status = DownloadStatus.COMPLETED.name,
                            fileName = result.fileName,
                            downloadedBytes = result.totalBytes,
                            totalBytes = result.totalBytes,
                            speedBytesPerSec = 0L,
                            supportsRangeResume = result.supportsRangeResume,
                            mimeType = result.mimeType,
                            localFilePath = result.finalFile.absolutePath,
                            mediaStoreUri = exportedUri?.toString(),
                            destinationLabel = if (exportedUri != null) {
                                "Downloads/DownloadZone"
                            } else {
                                "Movies/DownloadZone"
                            },
                            thumbnailPath = meta.thumbnailPath ?: latestEntity.thumbnailPath,
                            durationMs = meta.durationMs,
                            resolution = meta.resolution,
                            qualityLabel = meta.resolution.ifBlank { latestEntity.qualityLabel },
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        )
                        downloadDao.update(finalEntity)
                    }
                    is StreamTransferResult.Paused -> {
                        downloadDao.updateProgress(
                            id = downloadId,
                            downloadedBytes = result.downloadedBytes,
                            totalBytes = result.totalBytes,
                            speedBytesPerSec = 0L,
                            status = DownloadStatus.PAUSED.name
                        )
                    }
                    is StreamTransferResult.Cancelled -> Unit
                    is StreamTransferResult.Failed -> {
                        val current = downloadDao.getById(downloadId) ?: latestEntity
                        markFailed(
                            current.copy(
                                downloadedBytes = if (result.downloadedBytes > 0L) result.downloadedBytes else current.downloadedBytes
                            ),
                            result.message
                        )
                    }
                }
            } catch (ce: CancellationException) {
                if (pausedFlags[downloadId] != true && cancelledFlags[downloadId] != true) {
                    val latest = downloadDao.getById(downloadId)
                    if (latest != null && latest.downloadStatus == DownloadStatus.DOWNLOADING) {
                        downloadDao.update(
                            latest.copy(
                                status = if (latest.supportsRangeResume) DownloadStatus.PAUSED.name else DownloadStatus.FAILED.name,
                                speedBytesPerSec = 0L,
                                errorMessage = if (latest.supportsRangeResume) null else "Download interrupted before completion.",
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
                throw ce
            } catch (t: Throwable) {
                val latest = downloadDao.getById(downloadId) ?: item
                markFailed(
                    latest,
                    t.localizedMessage ?: "Unexpected error while downloading video."
                )
            } finally {
                activeJobs.remove(downloadId)
            }
        }
        activeJobs[downloadId] = job
    }

    /**
     * Saves a copy of the finalized verified MP4 into Android's public Downloads/DownloadZone
     * folder via MediaStore on API 29+ without requesting any storage permissions.
     */
    private fun publishToPublicDownloads(
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/DownloadZone")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 16 * 1024)
                    }
                } ?: run {
                    resolver.delete(uri, null, null)
                    return null
                }
                val finalizeValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, finalizeValues, null, null)
                uri
            } catch (e: Throwable) {
                resolver.delete(uri, null, null)
                null
            }
        }.getOrNull()
    }

    private fun extractRemotePreviewFrame(url: String): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(url, hashMapOf("User-Agent" to DirectVideoInspector.USER_AGENT))
            val bitmap = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
            if (bitmap != null) {
                val outFile = File(getPreviewCacheDirectory(), "preview_${url.hashCode()}.jpg")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                }
                bitmap.recycle()
                outFile.absolutePath
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private data class ExtractedVideoMeta(
        val thumbnailPath: String? = null,
        val durationMs: Long = 0L,
        val resolution: String = ""
    )

    private fun extractLocalVideoMetadata(
        videoFile: File,
        downloadId: Long,
        extractThumb: Boolean
    ): ExtractedVideoMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val duration = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val resolution = if (width > 0 && height > 0) "${width}×${height}" else ""

            var thumbPath: String? = null
            if (extractThumb) {
                val frameTimeUs = if (duration > 2000L) 1_500_000L else 0L
                val bitmap = retriever.getFrameAtTime(
                    frameTimeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: retriever.getFrameAtTime(0L)
                if (bitmap != null) {
                    val outFile = File(getThumbnailsDirectory(), "thumb_$downloadId.jpg")
                    FileOutputStream(outFile).use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
                    }
                    bitmap.recycle()
                    thumbPath = outFile.absolutePath
                }
            }
            ExtractedVideoMeta(
                thumbnailPath = thumbPath,
                durationMs = duration,
                resolution = resolution
            )
        } catch (_: Throwable) {
            ExtractedVideoMeta()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun deletePartialFiles(entity: DownloadEntity) {
        entity.localFilePath?.let { path ->
            runCatching {
                val part = File("$path.part")
                if (part.exists()) part.delete()
            }
        }
    }

    private suspend fun markFailed(entity: DownloadEntity, message: String) {
        downloadDao.update(
            entity.copy(
                status = DownloadStatus.FAILED.name,
                speedBytesPerSec = 0L,
                errorMessage = message,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}
