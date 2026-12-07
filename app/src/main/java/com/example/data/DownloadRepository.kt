package com.example.data

import com.example.data.download.DownloadEngine
import com.example.data.download.DuplicateCheckResult
import com.example.data.download.RemoteVideoInfo
import com.example.data.download.StorageStats
import com.example.data.download.UrlValidationResult
import com.example.data.download.VideoProbeResult
import com.example.data.local.AppDatabase
import com.example.data.local.ConnectedPlatformEntity
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.PlatformDao
import com.example.data.model.VideoQuality
import kotlinx.coroutines.flow.Flow

class DownloadRepository(
    private val downloadDao: DownloadDao,
    private val platformDao: PlatformDao,
    private val engine: DownloadEngine
) {
    val allDownloads: Flow<List<DownloadEntity>> = downloadDao.observeAllDownloads()
    val completedDownloads: Flow<List<DownloadEntity>> = downloadDao.observeCompletedDownloads()
    val managerQueue: Flow<List<DownloadEntity>> = downloadDao.observeManagerQueue()
    val platforms: Flow<List<ConnectedPlatformEntity>> = platformDao.observePlatforms()

    suspend fun ensureSupportedPlatformsSeeded() {
        if (platformDao.count() == 0) {
            platformDao.insertAll(AppDatabase.defaultSupportedPlatforms)
        }
    }

    suspend fun inspectRemoteVideo(validation: UrlValidationResult.Valid): VideoProbeResult =
        engine.inspectRemoteVideo(validation)

    suspend fun checkDuplicate(resolvedUrl: String): DuplicateCheckResult =
        engine.checkDuplicate(resolvedUrl)

    suspend fun startDownload(
        validation: UrlValidationResult.Valid,
        quality: VideoQuality,
        wifiOnly: Boolean,
        autoThumbnails: Boolean,
        customTitle: String? = null,
        probedInfo: RemoteVideoInfo? = null
    ): Long = engine.enqueueDownload(
        validation = validation,
        selectedQuality = quality,
        wifiOnly = wifiOnly,
        autoThumbnails = autoThumbnails,
        customTitle = customTitle,
        probedInfo = probedInfo
    )

    fun pauseDownload(downloadId: Long) = engine.pauseDownload(downloadId)

    fun resumeDownload(downloadId: Long, wifiOnly: Boolean, autoThumbnails: Boolean) =
        engine.resumeDownload(downloadId, wifiOnly, autoThumbnails)

    fun cancelDownload(downloadId: Long) = engine.cancelDownload(downloadId)

    suspend fun deleteDownload(downloadId: Long) = engine.deleteDownloadAndFiles(downloadId)

    suspend fun clearInactiveQueue() = engine.clearInactiveQueueItems()

    suspend fun setPlatformConnection(
        platformId: String,
        connected: Boolean,
        accountLabel: String
    ) {
        platformDao.updateConnection(
            id = platformId,
            connected = connected,
            accountLabel = if (connected) accountLabel.trim().ifBlank { "Authorized Workspace" } else "",
            connectedAt = if (connected) System.currentTimeMillis() else null
        )
    }

    suspend fun getStorageStats(): StorageStats = engine.computeStorageStats()

    suspend fun clearAppCache(): Long = engine.clearAppCache()
}
