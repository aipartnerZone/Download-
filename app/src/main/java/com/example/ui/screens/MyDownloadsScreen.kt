package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.ShareUtils
import com.example.data.download.StorageStats
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.LibrarySortOption
import com.example.data.model.VerifiedOpenSamples
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NeonPillButton
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.LibraryFilterState
import com.example.ui.viewmodel.MediaCategoryFilter
import java.io.File

/**
 * Matches Screen 6 ("My Downloads") from the reference mockup with All/Videos/Audios pill tabs,
 * thumbnail list rows with 3-dot overflow menus, search & sort controls, active transfer banner,
 * and pinned bright blue "Open Downloads Folder" CTA.
 */
@Composable
fun MyDownloadsScreen(
    videos: List<DownloadEntity>,
    activeQueue: List<DownloadEntity>,
    totalSavedCount: Int,
    filterState: LibraryFilterState,
    storageStats: StorageStats,
    onBack: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onCategorySelected: (MediaCategoryFilter) -> Unit,
    onSortSelected: (LibrarySortOption) -> Unit,
    onOpenActiveDownload: (Long) -> Unit,
    onPauseDownload: (Long) -> Unit,
    onResumeDownload: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onOpenVideo: (DownloadEntity) -> Unit,
    onShareVideo: (DownloadEntity) -> Unit,
    onDeleteVideo: (Long) -> Unit,
    onClearInactive: () -> Unit,
    onTrySample: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val ext = LocalExtendedColors.current
    var showSearchBar by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var selectedVideoDetails by remember { mutableStateOf<DownloadEntity?>(null) }
    var pendingDeleteVideo by remember { mutableStateOf<DownloadEntity?>(null) }
    var showFolderDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_downloads_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("my_downloads_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Bar: Back arrow | My Downloads | Search & Trash
                item(key = "downloads_top_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("downloads_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Text(
                            text = "My Downloads",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showSearchBar = !showSearchBar },
                                modifier = Modifier.testTag("downloads_toggle_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.cd_search_videos),
                                    tint = if (showSearchBar) ext.cyanAccent else MaterialTheme.colorScheme.onBackground
                                )
                            }
                            IconButton(
                                onClick = onClearInactive,
                                modifier = Modifier.testTag("downloads_trash_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear inactive downloads",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }

                // Pill Filter Tabs matching Screen 6: All | Videos | Audios (+ Sort)
                item(key = "category_pills") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaCategoryFilter.entries.forEach { category ->
                            val selected = filterState.category == category
                            val shape = RoundedCornerShape(50)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(shape)
                                    .background(
                                        if (selected) {
                                            Brush.horizontalGradient(listOf(NeonCyan, ElectricBlue))
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.surface,
                                                    MaterialTheme.colorScheme.surface
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) Color.White.copy(alpha = 0.35f)
                                        else ElectricBlue.copy(alpha = 0.45f),
                                        shape = shape
                                    )
                                    .clickable { onCategorySelected(category) }
                                    .testTag("tab_${category.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.testTag("library_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = stringResource(R.string.cd_sort_videos),
                                    tint = ext.cyanAccent
                                )
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                LibrarySortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                fontWeight = if (option == filterState.sortOption) FontWeight.Bold else FontWeight.Normal,
                                                color = if (option == filterState.sortOption) ext.cyanAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            onSortSelected(option)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable Search Input
                item(key = "search_panel") {
                    AnimatedVisibility(visible = showSearchBar || filterState.searchQuery.isNotEmpty()) {
                        OutlinedTextField(
                            value = filterState.searchQuery,
                            onValueChange = onSearchChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("library_search_input"),
                            placeholder = { Text("Search downloads…") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = ext.cyanAccent)
                            },
                            trailingIcon = {
                                if (filterState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChanged("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ext.cyanAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }

                // Active & Queued Transfers (shows every running, paused, or failed download)
                if (activeQueue.isNotEmpty()) {
                    item(key = "active_queue_header") {
                        Text(
                            text = "Active & Queue (${activeQueue.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ext.cyanAccent,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(activeQueue, key = { "active_${it.id}" }) { current ->
                        val status = current.downloadStatus
                        val isError = status == DownloadStatus.FAILED
                        val borderColor = when (status) {
                            DownloadStatus.FAILED -> ext.danger.copy(alpha = 0.65f)
                            DownloadStatus.PAUSED -> MaterialTheme.colorScheme.outline
                            else -> NeonCyan.copy(alpha = 0.65f)
                        }
                        Surface(
                            onClick = { onOpenActiveDownload(current.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.2.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_transfer_card_${current.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            tint = if (isError) ext.danger else NeonCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = current.displayFileName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val subtitle = when {
                                                isError && !current.errorMessage.isNullOrBlank() -> current.errorMessage
                                                status == DownloadStatus.DOWNLOADING && current.totalBytes > 0L -> {
                                                    val speedPart = if (current.speedBytesPerSec > 0L) {
                                                        " • ${ShareUtils.formatSpeed(current.speedBytesPerSec)}"
                                                    } else ""
                                                    "${ShareUtils.formatBytes(current.downloadedBytes)} / ${ShareUtils.formatBytes(current.totalBytes)}$speedPart"
                                                }
                                                status == DownloadStatus.DOWNLOADING -> {
                                                    val speedPart = if (current.speedBytesPerSec > 0L) {
                                                        " • ${ShareUtils.formatSpeed(current.speedBytesPerSec)}"
                                                    } else ""
                                                    "${ShareUtils.formatBytes(current.downloadedBytes)}$speedPart"
                                                }
                                                status == DownloadStatus.PAUSED && current.totalBytes > 0L ->
                                                    "Paused • ${ShareUtils.formatBytes(current.downloadedBytes)} / ${ShareUtils.formatBytes(current.totalBytes)}"
                                                else -> status.label
                                            }
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isError) ext.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (status == DownloadStatus.DOWNLOADING && current.supportsRangeResume) {
                                            IconButton(
                                                onClick = { onPauseDownload(current.id) },
                                                modifier = Modifier.testTag("queue_pause_${current.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Pause,
                                                    contentDescription = "Pause download",
                                                    tint = NeonCyan
                                                )
                                            }
                                        } else if (status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED) {
                                            IconButton(
                                                onClick = { onResumeDownload(current.id) },
                                                modifier = Modifier.testTag("queue_resume_${current.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (status == DownloadStatus.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (status == DownloadStatus.FAILED) "Retry download" else "Resume download",
                                                    tint = NeonCyan
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onCancelDownload(current.id) },
                                            modifier = Modifier.testTag("queue_cancel_${current.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Cancel download",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                if (status == DownloadStatus.ANALYZING || (status == DownloadStatus.DOWNLOADING && current.totalBytes <= 0L)) {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = NeonCyan,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        progress = { current.progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (isError) ext.danger else NeonCyan,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (videos.isEmpty()) {
                    item(key = "downloads_empty") {
                        EmptyStatePanel(
                            title = if (totalSavedCount == 0) "No Downloads Yet" else "No Matching Files",
                            subtitle = if (totalSavedCount == 0) {
                                "Your saved videos appear here with thumbnails, file sizes, Open and Share controls. Try a verified open-license MP4 to test right away!"
                            } else {
                                "Switch back to All or clear your search query to see your saved files."
                            },
                            actionLabel = if (totalSavedCount == 0) "Try Verified Open Sample" else "Show All Downloads",
                            onAction = {
                                if (totalSavedCount == 0) onTrySample()
                                else {
                                    onSearchChanged("")
                                    onCategorySelected(MediaCategoryFilter.ALL)
                                }
                            },
                            actionTag = "downloads_empty_action_btn"
                        )
                    }
                } else {
                    items(videos, key = { it.id }) { video ->
                        DownloadListRowCard(
                            video = video,
                            onOpen = { onOpenVideo(video) },
                            onShare = { onShareVideo(video) },
                            onDetails = { selectedVideoDetails = video },
                            onDelete = { pendingDeleteVideo = video }
                        )
                    }
                }
            }

            // Bottom Pinned "Open Downloads Folder" Glowing Blue Pill CTA matching Screen 6
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                NeonPillButton(
                    text = "Open Downloads Folder",
                    onClick = {
                        ShareUtils.openDownloadsFolder(context).onFailure {
                            showFolderDialog = true
                        }
                    },
                    icon = Icons.Rounded.Folder,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "open_downloads_folder_button"
                )
            }
        }
    }

    // Folder Vault Summary Dialog
    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = ext.cyanAccent)
                    Text("Local Downloads Folder")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailMetricRow("Folder", storageStats.storagePathLabel)
                    DetailMetricRow("Saved Files", "${storageStats.downloadedFileCount} videos")
                    DetailMetricRow("Vault Used", ShareUtils.formatBytes(storageStats.downloadsUsedBytes))
                    DetailMetricRow("Device Free", ShareUtils.formatBytes(storageStats.deviceAvailableBytes))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Files are stored privately in Android's app-managed Movies/DownloadZone directory with zero broad storage permissions required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFolderDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Close")
                }
            }
        )
    }

    // Video Details Dialog
    selectedVideoDetails?.let { video ->
        AlertDialog(
            onDismissRequest = { selectedVideoDetails = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = video.displayFileName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!video.thumbnailPath.isNullOrBlank() && File(video.thumbnailPath).exists()) {
                            AsyncImage(
                                model = File(video.thumbnailPath),
                                contentDescription = stringResource(R.string.cd_video_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = ext.cyanAccent)
                        }
                    }
                    DetailMetricRow("File Size", ShareUtils.formatBytes(video.totalBytes))
                    DetailMetricRow("Format", video.mimeType)
                    DetailMetricRow("Location", video.destinationLabel)
                    DetailMetricRow("Quality", video.resolution.ifBlank { video.qualityLabel })
                    if (video.durationMs > 0L) {
                        DetailMetricRow("Duration", ShareUtils.formatDuration(video.durationMs))
                    }
                    DetailMetricRow("Saved", ShareUtils.formatDate(video.updatedAt))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedVideoDetails = null
                        onOpenVideo(video)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Open Video")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedVideoDetails = null
                        onShareVideo(video)
                    }
                ) {
                    Text("Share", color = ext.cyanAccent)
                }
            }
        )
    }

    pendingDeleteVideo?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteVideo = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete Video?") },
            text = {
                Text("Delete \"${target.displayFileName}\" (${ShareUtils.formatBytes(target.totalBytes)}) from local storage?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVideo(target.id)
                        pendingDeleteVideo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.danger),
                    modifier = Modifier.testTag("confirm_delete_video_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteVideo = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DownloadListRowCard(
    video: DownloadEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalExtendedColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.9f else 1f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_video_tile_${video.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Thumbnail with centered Play button overlay matching Screen 6
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!video.thumbnailPath.isNullOrBlank() && File(video.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(video.thumbnailPath),
                        contentDescription = stringResource(R.string.cd_video_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = ext.cyanAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Open video",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Middle: Title + Size • Quality
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.displayFileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${ShareUtils.formatBytes(video.totalBytes)}  •  ${video.resolution.ifBlank { video.qualityLabel }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Right: 3-dot overflow menu matching Screen 6
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("tile_more_${video.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Video options",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Open Video") },
                        leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Details") },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDetails()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = ext.danger) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ext.danger) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
