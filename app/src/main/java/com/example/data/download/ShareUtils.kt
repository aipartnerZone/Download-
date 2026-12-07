package com.example.data.download

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object ShareUtils {

    fun openLocalVideo(
        context: Context,
        filePath: String?,
        mimeType: String,
        mediaStoreUri: String? = null
    ): Result<Unit> {
        val uri = resolvePlayableUri(context, filePath, mediaStoreUri)
            ?: return Result.failure(IllegalStateException("Video file was moved or deleted from local storage."))

        return runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "video/mp4" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val resolveList = context.packageManager.queryIntentActivities(viewIntent, 0)
            if (resolveList.isEmpty()) {
                throw IllegalStateException("NO_EXTERNAL_VIDEO_PLAYER")
            }
            val chooser = Intent.createChooser(
                viewIntent,
                context.getString(R.string.open_chooser_title)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun shareLocalVideo(
        context: Context,
        filePath: String?,
        title: String,
        mimeType: String,
        mediaStoreUri: String? = null
    ): Result<Unit> {
        val uri = resolvePlayableUri(context, filePath, mediaStoreUri)
            ?: return Result.failure(IllegalStateException("Video file no longer exists on device."))

        return runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "video/mp4" }
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TITLE, title)
                clipData = ClipData.newUri(context.contentResolver, title, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                sendIntent,
                context.getString(R.string.share_chooser_title)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Launches Android's system Downloads folder viewer where supported by the device.
     */
    fun openDownloadsFolder(context: Context): Result<Unit> {
        return runCatching {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) == null) {
                throw IllegalStateException("System Downloads viewer is unavailable on this device.")
            }
            context.startActivity(intent)
        }
    }

    fun resolvePlayableUri(
        context: Context,
        filePath: String?,
        mediaStoreUri: String? = null
    ): Uri? {
        if (!filePath.isNullOrBlank()) {
            val file = File(filePath)
            if (file.exists() && file.length() > 0L) {
                val authority = "${context.packageName}.fileprovider"
                return FileProvider.getUriForFile(context, authority, file)
            }
        }
        if (!mediaStoreUri.isNullOrBlank()) {
            return runCatching { Uri.parse(mediaStoreUri) }.getOrNull()
        }
        return null
    }

    fun readClipboardText(context: Context): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val unit = 1024.0
        if (bytes < unit) return "$bytes B"
        val exp = (ln(bytes.toDouble()) / ln(unit)).toInt().coerceAtMost(4)
        val suffix = "KMGT"[exp - 1]
        val value = bytes / unit.pow(exp.toDouble())
        return String.format(Locale.US, "%.1f %sB", value, suffix)
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "—"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "—"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDate(timestampMs: Long): String {
        val formatter = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        return formatter.format(Date(timestampMs))
    }
}
