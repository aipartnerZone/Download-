package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.ShareUtils
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.ui.components.BottomWaveEqualizer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GoldCrownBright
import com.example.ui.components.NeonOutlinedPillButton
import com.example.ui.components.NeonPillButton
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import java.io.File
import java.util.Locale

/**
 * Matches Screen 5 ("Downloading...") from the reference mockup with real live speed, ETA,
 * Pause/Resume/Cancel controls, honest error display, and animated bottom wave glow.
 */
@Composable
fun DownloadManagerScreen(
    focusedDownload: DownloadEntity?,
    onBack: () -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onCompletedNavigate: (Long) -> Unit,
    onGoToHome: () -> Unit
) {
    val ext = LocalExtendedColors.current

    // Automatically celebrate on Download Complete screen once verified complete
    LaunchedEffect(focusedDownload?.id, focusedDownload?.status) {
        if (focusedDownload != null && focusedDownload.downloadStatus == DownloadStatus.COMPLETED) {
            onCompletedNavigate(focusedDownload.id)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("downloading_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Bar: Back arrow | Downloading...
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("downloading_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = when (focusedDownload?.downloadStatus) {
                            DownloadStatus.PAUSED -> "Paused"
                            DownloadStatus.FAILED -> "Download Failed"
                            DownloadStatus.CANCELLED -> "Cancelled"
                            else -> "Downloading..."
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 48.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (focusedDownload == null) {
                    EmptyStatePanel(
                        title = "No Active Transfer",
                        subtitle = "Paste an authorized video link on Home or try one of our verified open-license MP4 samples to watch live download telemetry here.",
                        actionLabel = "Go to Home",
                        onAction = onGoToHome,
                        actionTag = "downloading_empty_home_btn"
                    )
                } else {
                    val status = focusedDownload.downloadStatus
                    val animatedProgress by animateFloatAsState(
                        targetValue = focusedDownload.progressFraction,
                        label = "live_dl_progress"
                    )
                    val percentage = (animatedProgress * 100).toInt().coerceIn(0, 100)
                    val etaText = computeEtaText(
                        downloadedBytes = focusedDownload.downloadedBytes,
                        totalBytes = focusedDownload.totalBytes,
                        speedBytesPerSec = focusedDownload.speedBytesPerSec,
                        status = status
                    )

                    // Large 16:9 Rounded Thumbnail Preview Card matching Screen 5
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9.5f)
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                1.2.dp,
                                Brush.horizontalGradient(
                                    listOf(ElectricBlue.copy(alpha = 0.65f), NeonCyan.copy(alpha = 0.7f))
                                ),
                                RoundedCornerShape(20.dp)
                            )
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!focusedDownload.thumbnailPath.isNullOrBlank() &&
                            File(focusedDownload.thumbnailPath).exists()
                        ) {
                            AsyncImage(
                                model = File(focusedDownload.thumbnailPath),
                                contentDescription = stringResource(R.string.cd_video_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_dz_banner_1796534241933),
                                contentDescription = stringResource(R.string.cd_video_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Translucent centered Play icon circle
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Filename + Downloaded / Total Size + Destination
                    Text(
                        text = focusedDownload.displayFileName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("downloading_filename_text")
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(ShareUtils.formatBytes(focusedDownload.downloadedBytes))
                            if (focusedDownload.totalBytes > 0L) {
                                append(" / ")
                                append(ShareUtils.formatBytes(focusedDownload.totalBytes))
                            } else {
                                append(" downloaded")
                            }
                            append("  •  ")
                            append(focusedDownload.destinationLabel)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("downloading_bytes_text")
                    )

                    Spacer(Modifier.height(14.dp))

                    // Percentage right-aligned above glowing progress bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (status == DownloadStatus.ANALYZING) "Inspecting HTTPS stream…" else status.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.cyanAccent
                        )
                        Text(
                            text = if (focusedDownload.totalBytes > 0L) "$percentage%" else "…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    if (status == DownloadStatus.ANALYZING ||
                        (status == DownloadStatus.DOWNLOADING && focusedDownload.totalBytes <= 0L)
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = NeonCyan,
                            trackColor = Color(0xFF1A2C4E)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF1A2C4E))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = when (status) {
                                                DownloadStatus.FAILED, DownloadStatus.CANCELLED ->
                                                    listOf(ext.danger, Color(0xFFFF8A80))
                                                DownloadStatus.PAUSED ->
                                                    listOf(ext.warning, GoldCrownBright)
                                                else -> listOf(NeonCyan, ElectricBlue)
                                            }
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Speed ⚡ & ETA 🕒 Row matching Screen 5
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Download speed",
                                tint = GoldCrownBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = ShareUtils.formatSpeed(focusedDownload.speedBytesPerSec),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Estimated time remaining",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = etaText,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Info Notice Card or Honest Error Card
                    if (!focusedDownload.errorMessage.isNullOrBlank() &&
                        (status == DownloadStatus.FAILED || status == DownloadStatus.CANCELLED)
                    ) {
                        ErrorBanner(message = focusedDownload.errorMessage)
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.85f else 1f),
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF4FC3F7),
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = if (focusedDownload.supportsRangeResume) {
                                        "Resumable HTTPS stream active. Keep the app open for fastest transfer."
                                    } else {
                                        "Direct HTTPS stream active. This server does not support pause/resume."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // Primary Control Button: Show Pause/Resume ONLY when genuinely supported by server
                    when (status) {
                        DownloadStatus.DOWNLOADING, DownloadStatus.ANALYZING, DownloadStatus.QUEUED -> {
                            if (focusedDownload.supportsRangeResume) {
                                NeonOutlinedPillButton(
                                    text = "Pause",
                                    onClick = { onPause(focusedDownload.id) },
                                    icon = Icons.Rounded.Pause,
                                    modifier = Modifier.fillMaxWidth(),
                                    tag = "downloading_pause_button"
                                )
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            if (focusedDownload.supportsRangeResume) {
                                NeonPillButton(
                                    text = "Resume",
                                    onClick = { onResume(focusedDownload.id) },
                                    icon = Icons.Rounded.PlayArrow,
                                    modifier = Modifier.fillMaxWidth(),
                                    tag = "downloading_resume_button"
                                )
                            }
                        }
                        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                            NeonPillButton(
                                text = "Retry Download",
                                onClick = { onResume(focusedDownload.id) },
                                icon = Icons.Rounded.Refresh,
                                modifier = Modifier.fillMaxWidth(),
                                tag = "downloading_retry_button"
                            )
                        }
                        DownloadStatus.COMPLETED -> Unit
                    }

                    Spacer(Modifier.height(8.dp))

                    if (status != DownloadStatus.COMPLETED && status != DownloadStatus.CANCELLED) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { onCancel(focusedDownload.id) },
                                modifier = Modifier.testTag("downloading_cancel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = ext.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Cancel Download", color = ext.danger)
                            }
                        }
                    }
                }
            }

            // Bottom subtle glowing electric-blue wave bars matching Screen 5
            BottomWaveEqualizer(
                active = focusedDownload?.downloadStatus == DownloadStatus.DOWNLOADING ||
                    focusedDownload?.downloadStatus == DownloadStatus.ANALYZING
            )
        }
    }
}

private fun computeEtaText(
    downloadedBytes: Long,
    totalBytes: Long,
    speedBytesPerSec: Long,
    status: DownloadStatus
): String {
    if (status == DownloadStatus.PAUSED) return "Paused"
    if (status == DownloadStatus.FAILED) return "Stopped"
    if (status == DownloadStatus.CANCELLED) return "Cancelled"
    if (totalBytes <= 0L || speedBytesPerSec <= 0L) return "Calculating…"
    val remaining = (totalBytes - downloadedBytes).coerceAtLeast(0L)
    val secs = remaining / speedBytesPerSec
    val mins = secs / 60L
    val remSecs = secs % 60L
    return String.format(Locale.US, "%02d:%02d Left", mins, remSecs)
}
