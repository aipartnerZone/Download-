package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DownloadStatus

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceUrl: String,
    val title: String,
    val fileName: String = "",
    val platformName: String,
    val qualityLabel: String,
    val availableQualities: String = "Original Source",
    val status: String = DownloadStatus.ANALYZING.name,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val supportsRangeResume: Boolean = false,
    val mimeType: String = "video/mp4",
    val localFilePath: String? = null,
    val mediaStoreUri: String? = null,
    val destinationLabel: String = "Downloads/DownloadZone",
    val thumbnailPath: String? = null,
    val durationMs: Long = 0L,
    val resolution: String = "",
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val downloadStatus: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED)

    val displayFileName: String
        get() = fileName.ifBlank { title }

    val progressFraction: Float
        get() = when {
            downloadStatus == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

@Entity(tableName = "connected_platforms")
data class ConnectedPlatformEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val hostPattern: String,
    val shortDescription: String,
    val permissionExplanation: String,
    val authorizedMethodNote: String,
    val isConnected: Boolean = false,
    val accountLabel: String = "",
    val connectedAt: Long? = null
)
