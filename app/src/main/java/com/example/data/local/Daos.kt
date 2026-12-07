package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY updatedAt DESC")
    fun observeCompletedDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status IN ('ANALYZING', 'QUEUED', 'DOWNLOADING', 'PAUSED', 'FAILED', 'CANCELLED') ORDER BY updatedAt DESC")
    fun observeManagerQueue(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Query(
        """
        SELECT * FROM downloads
        WHERE sourceUrl = :url
          AND status IN ('ANALYZING', 'QUEUED', 'DOWNLOADING', 'PAUSED')
        ORDER BY updatedAt DESC
        LIMIT 1
        """
    )
    suspend fun findActiveByUrl(url: String): DownloadEntity?

    @Query(
        """
        SELECT * FROM downloads
        WHERE sourceUrl = :url
          AND status = 'COMPLETED'
        ORDER BY updatedAt DESC
        LIMIT 1
        """
    )
    suspend fun findCompletedByUrl(url: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadEntity): Long

    @Update
    suspend fun update(item: DownloadEntity)

    @Query(
        """
        UPDATE downloads 
        SET downloadedBytes = :downloadedBytes,
            totalBytes = :totalBytes,
            speedBytesPerSec = :speedBytesPerSec,
            status = :status,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateProgress(
        id: Long,
        downloadedBytes: Long,
        totalBytes: Long,
        speedBytesPerSec: Long,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads WHERE status IN ('FAILED', 'CANCELLED')")
    suspend fun clearInactiveQueueItems()
}

@Dao
interface PlatformDao {
    @Query("SELECT * FROM connected_platforms ORDER BY id ASC")
    fun observePlatforms(): Flow<List<ConnectedPlatformEntity>>

    @Query("SELECT COUNT(*) FROM connected_platforms")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(platforms: List<ConnectedPlatformEntity>)

    @Query(
        """
        UPDATE connected_platforms
        SET isConnected = :connected,
            accountLabel = :accountLabel,
            connectedAt = :connectedAt
        WHERE id = :id
        """
    )
    suspend fun updateConnection(
        id: String,
        connected: Boolean,
        accountLabel: String,
        connectedAt: Long?
    )
}
