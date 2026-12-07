package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.download.RemoteVideoInfo
import com.example.data.download.ShareUtils
import com.example.data.local.DownloadEntity
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.VideoPreviewState
import java.io.File

/**
 * Compact dark-navy & electric-blue card shown beneath the paste bar when a valid direct HTTPS
 * video URL is entered: displays detected file type, filename, content length, destination,
 * thumbnail preview, and direct Download/Preview actions.
 */
@Composable
fun VideoInspectionCard(
    previewState: VideoPreviewState,
    isSubmitting: Boolean,
    onPreviewVideo: (RemoteVideoInfo) -> Unit,
    onStartDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current

    when (previewState) {
        VideoPreviewState.Idle -> Unit
        VideoPreviewState.Loading -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("video_inspection_loading")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = NeonCyan,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Inspecting direct video link & file size…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is VideoPreviewState.Error -> {
            ErrorBanner(
                message = previewState.message,
                modifier = modifier.testTag("video_inspection_error")
            )
        }
        is VideoPreviewState.Ready -> {
            val info = previewState.info
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (ext.isDark) Color(0xFF0B1936).copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("video_inspection_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Video preview thumbnail (tappable for live stream preview)
                        Box(
                            modifier = Modifier
                                .size(width = 88.dp, height = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF071124))
                                .clickable { onPreviewVideo(info) }
                                .testTag("video_inspection_preview_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!info.previewThumbnailPath.isNullOrBlank() && File(info.previewThumbnailPath).exists()) {
                                AsyncImage(
                                    model = File(info.previewThumbnailPath),
                                    contentDescription = "Preview ${info.fileName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview video",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("video_inspection_filename")
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(info.fileTypeLabel)
                                    append(" • ")
                                    append(
                                        if (info.contentLengthBytes > 0L) {
                                            ShareUtils.formatBytes(info.contentLengthBytes)
                                        } else {
                                            "Size on transfer"
                                        }
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${info.destinationLabel} • ${if (info.supportsRangeResume) "Resumable" else "Direct"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { onPreviewVideo(info) },
                            modifier = Modifier.testTag("video_inspection_preview_text_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ext.cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Preview", color = ext.cyanAccent)
                        }

                        Button(
                            onClick = onStartDownload,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("video_inspection_download_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Download",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DuplicateDownloadNoticeCard(
    existing: DownloadEntity,
    onOpenExisting: (DownloadEntity) -> Unit,
    onDownloadAgain: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (ext.isDark) Color(0xFF0B1C3A) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.success.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("duplicate_download_notice")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ext.success,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Already Downloaded",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${existing.displayFileName} (${ShareUtils.formatBytes(existing.totalBytes)}) is already saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss duplicate notice",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onOpenExisting(existing) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("duplicate_open_existing_btn")
                ) {
                    Text("Open Video")
                }
                TextButton(
                    onClick = onDownloadAgain,
                    modifier = Modifier.testTag("duplicate_download_again_btn")
                ) {
                    Text("Save Copy", color = ext.cyanAccent)
                }
            }
        }
    }
}

/**
 * Lightweight native Android VideoView modal used for both direct HTTPS video preview and
 * local MP4 playback fallback when no external video player app is installed on the device.
 */
@Composable
fun InAppVideoPlayerDialog(
    title: String,
    videoUri: Uri,
    onDismiss: () -> Unit
) {
    val ext = LocalExtendedColors.current
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF071124),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("in_app_video_player_dialog")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_video_player_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close video preview",
                            tint = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (playbackError != null) {
                        Text(
                            text = playbackError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(videoUri)
                                    setOnPreparedListener { mp ->
                                        isBuffering = false
                                        mp.isLooping = false
                                        start()
                                    }
                                    setOnErrorListener { _, what, extra ->
                                        isBuffering = false
                                        playbackError = "Preview unavailable on this device (code $what/$extra)."
                                        true
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = NeonCyan,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
