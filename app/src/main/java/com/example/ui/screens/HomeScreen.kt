package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.ShareUtils
import com.example.data.download.UrlValidator
import com.example.data.local.ConnectedPlatformEntity
import com.example.data.local.DownloadEntity
import com.example.data.model.SampleVideoSource
import com.example.data.model.VerifiedOpenSamples
import com.example.ui.components.DownloadZoneOrbitalLogo
import com.example.ui.components.DownloadZoneWordmark
import com.example.ui.components.EmeraldBright
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GoldenCrownBadge
import com.example.ui.components.NeonPillButton
import com.example.ui.components.PlatformSquircleIcon
import com.example.ui.components.ZonyMascotAvatar
import com.example.ui.components.pressBounceScale
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import android.net.Uri
import com.example.data.download.RemoteVideoInfo
import com.example.ui.components.DuplicateDownloadNoticeCard
import com.example.ui.components.InAppVideoPlayerDialog
import com.example.ui.components.VideoInspectionCard
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.VideoPreviewState
import java.io.File
import java.util.Calendar

@Composable
fun HomeScreen(
    userName: String,
    homeState: HomeUiState,
    platforms: List<ConnectedPlatformEntity>,
    recentDownloads: List<DownloadEntity>,
    activeDownloadCount: Int,
    onLinkChanged: (String) -> Unit,
    onClearLink: () -> Unit,
    onStartDownload: () -> Unit,
    onForceDownloadDuplicate: () -> Unit,
    onDismissDuplicate: () -> Unit,
    onTrySample: (SampleVideoSource) -> Unit,
    onNavigateToConnect: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToDownloading: () -> Unit,
    onNavigateToDownloads: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenVideo: (DownloadEntity) -> Unit,
    onShareVideo: (DownloadEntity) -> Unit,
    onClipboardEmpty: () -> Unit = {}
) {
    val context = LocalContext.current
    val ext = LocalExtendedColors.current
    var showMenuDialog by remember { mutableStateOf(false) }
    var showCrownDialog by remember { mutableStateOf(false) }
    var showSamplesSheet by remember { mutableStateOf(false) }
    var tappedPlatform by remember { mutableStateOf<ConnectedPlatformEntity?>(null) }
    var previewingVideo by remember { mutableStateOf<RemoteVideoInfo?>(null) }
    var isInputFocused by remember { mutableStateOf(false) }

    val gridPlatforms = remember(platforms) { platforms.take(8) }
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    // Subtle smooth entrance transition for the Home canvas
    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
    }

    val inputBorderColor by animateColorAsState(
        targetValue = when {
            homeState.inputError != null -> ext.danger.copy(alpha = 0.75f)
            isInputFocused -> NeonCyan.copy(alpha = 0.85f)
            else -> ElectricBlue.copy(alpha = if (ext.isDark) 0.42f else 0.30f)
        },
        animationSpec = tween(220),
        label = "input_border"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(entranceProgress.value)
            .graphicsLayer {
                translationY = (1f - entranceProgress.value) * 14f
            },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Clean Top Bar (Menu left, Crown right) + Centered Brand Identity
            item(key = "top_brand_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showMenuDialog = true },
                            modifier = Modifier.testTag("home_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open menu",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DownloadZoneOrbitalLogo(
                                size = 40.dp,
                                showCrown = false,
                                animate = false
                            )
                            DownloadZoneWordmark(large = false, centerAlign = false)
                        }

                        IconButton(
                            onClick = { showCrownDialog = true },
                            modifier = Modifier.testTag("home_crown_button")
                        ) {
                            GoldenCrownBadge(size = 26.dp)
                        }
                    }

                    // Personalized Welcome Section — refined, spacious, non-cluttered
                    val welcomeCardColor = if (ext.isDark) {
                        Color(0xFF0A1732).copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = welcomeCardColor,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (ext.isDark) 0.75f else 0.9f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_welcome_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ZonyMascotAvatar(size = 50.dp, floating = true)

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$greeting, $userName",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (activeDownloadCount > 0) {
                                        "$activeDownloadCount transfer running • Tap to monitor"
                                    } else {
                                        "Paste • Download • Enjoy"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (activeDownloadCount > 0) ext.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (activeDownloadCount > 0) {
                                val activeInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = onNavigateToDownloading,
                                    interactionSource = activeInteraction,
                                    shape = RoundedCornerShape(50),
                                    color = ElectricBlue.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .pressBounceScale(activeInteraction)
                                        .testTag("home_active_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = "View active download",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "$activeDownloadCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "${recentDownloads.size} saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Refined Capsule "Paste Video Link Here..." Input Bar (restrained hairline border, smooth press arrow)
            item(key = "paste_pill_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val pillShape = RoundedCornerShape(50)
                    val startInteraction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(pillShape)
                            .background(
                                if (ext.isDark) Color(0xFF0A1732) else Color.White
                            )
                            .border(
                                width = if (isInputFocused) 1.5.dp else 1.dp,
                                color = inputBorderColor,
                                shape = pillShape
                            )
                            .padding(start = 6.dp, end = 5.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val clip = ShareUtils.readClipboardText(context)
                                    if (!clip.isNullOrBlank()) {
                                        val cleaned = UrlValidator.extractUrlFromSharedText(clip) ?: clip.trim()
                                        onLinkChanged(cleaned)
                                    } else {
                                        onClipboardEmpty()
                                    }
                                },
                                modifier = Modifier.testTag("paste_clipboard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = stringResource(R.string.cd_paste_clipboard),
                                    tint = if (isInputFocused) ext.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (homeState.linkInput.isEmpty()) {
                                    Text(
                                        text = "Paste Video Link Here...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = homeState.linkInput,
                                    onValueChange = onLinkChanged,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(NeonCyan),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Go
                                    ),
                                    keyboardActions = KeyboardActions(onGo = { onStartDownload() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isInputFocused = it.isFocused }
                                        .testTag("paste_link_input")
                                )
                            }

                            if (homeState.linkInput.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearLink,
                                    modifier = Modifier.testTag("clear_link_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_input),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // Crisp circular gradient arrow CTA with spring press bounce
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .pressBounceScale(startInteraction, pressedScale = 0.92f)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF00C2FF), ElectricBlue)
                                        )
                                    )
                                    .clickable(
                                        interactionSource = startInteraction,
                                        indication = null,
                                        enabled = !homeState.isSubmitting
                                    ) { onStartDownload() }
                                    .testTag("start_download_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (homeState.isSubmitting) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.4.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = stringResource(R.string.action_start_download),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = homeState.incomingSharedNotice != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElectricBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = homeState.incomingSharedNotice.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = homeState.inputError != null) {
                        ErrorBanner(message = homeState.inputError.orEmpty())
                    }

                    AnimatedVisibility(
                        visible = homeState.inputError == null &&
                            homeState.previewState !is VideoPreviewState.Idle
                    ) {
                        VideoInspectionCard(
                            previewState = homeState.previewState,
                            isSubmitting = homeState.isSubmitting,
                            onPreviewVideo = { info -> previewingVideo = info },
                            onStartDownload = onStartDownload
                        )
                    }

                    AnimatedVisibility(visible = homeState.duplicateExistingDownload != null) {
                        homeState.duplicateExistingDownload?.let { existing ->
                            DuplicateDownloadNoticeCard(
                                existing = existing,
                                onOpenExisting = {
                                    onDismissDuplicate()
                                    onOpenVideo(it)
                                },
                                onDownloadAgain = onForceDownloadDuplicate,
                                onDismiss = onDismissDuplicate
                            )
                        }
                    }
                }
            }

            // 3. Popular Platforms — Redesigned Consistent Modern Cards (4 x 2 Grid)
            item(key = "popular_platforms") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Popular Platforms",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onNavigateToConnect)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("home_see_all_platforms"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "See All",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.cyanAccent
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = ext.cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val rows = gridPlatforms.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { platform ->
                                    ModernPlatformCard(
                                        platform = platform,
                                        onClick = { tappedPlatform = platform },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Compact Recent Downloads Section (cleanly present in both empty and populated states)
            item(key = "recent_downloads_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Downloads",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (recentDownloads.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onNavigateToDownloads)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("home_view_all_recent"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "View All",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.cyanAccent
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = ext.cyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (recentDownloads.isEmpty()) {
                        val emptyInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { showSamplesSheet = true },
                            interactionSource = emptyInteraction,
                            shape = RoundedCornerShape(18.dp),
                            color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.85f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressBounceScale(emptyInteraction)
                                .testTag("home_compact_recent_empty")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ElectricBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = null,
                                        tint = ext.cyanAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No recent downloads yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Try a verified open-license MP4 sample",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Try sample download",
                                    tint = ext.cyanAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentDownloads.take(3).forEach { video ->
                                CompactRecentDownloadRow(
                                    video = video,
                                    onOpen = { onOpenVideo(video) },
                                    onShare = { onShareVideo(video) }
                                )
                            }
                        }
                    }
                }
            }

            // 5. Refined Rocket Quick-Start Card (restrained border, smooth press bounce, zero excessive glow)
            item(key = "rocket_banner") {
                val bannerInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { showSamplesSheet = true },
                    interactionSource = bannerInteraction,
                    shape = RoundedCornerShape(20.dp),
                    color = if (ext.isDark) Color(0xFF0B1A38) else Color(0xFFEAF2FF),
                    border = BorderStroke(
                        1.dp,
                        ElectricBlue.copy(alpha = if (ext.isDark) 0.42f else 0.28f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressBounceScale(bannerInteraction)
                        .testTag("home_rocket_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(ElectricBlue, Color(0xFF00B8F4))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Download from all Platforms in One Place",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Tap to launch a verified open-license MP4",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Try sample downloads",
                            tint = ext.cyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }

    // Live remote direct MP4 preview dialog (native VideoView)
    previewingVideo?.let { info ->
        InAppVideoPlayerDialog(
            title = info.fileName,
            videoUri = Uri.parse(info.resolvedUrl),
            onDismiss = { previewingVideo = null }
        )
    }

    // Hamburger Quick Menu Dialog
    if (showMenuDialog) {
        AlertDialog(
            onDismissRequest = { showMenuDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZonyMascotAvatar(size = 44.dp, floating = false)
                    Column {
                        Text("Hi, $userName", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Download Zone Navigation",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.cyanAccent
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MenuActionRow("Connect Apps") {
                        showMenuDialog = false
                        onNavigateToConnect()
                    }
                    MenuActionRow("Permission Center") {
                        showMenuDialog = false
                        onNavigateToPermissions()
                    }
                    MenuActionRow("Live Download Monitor") {
                        showMenuDialog = false
                        onNavigateToDownloading()
                    }
                    MenuActionRow("My Downloads (${recentDownloads.size})") {
                        showMenuDialog = false
                        onNavigateToDownloads()
                    }
                    MenuActionRow("Try Verified Open Samples") {
                        showMenuDialog = false
                        showSamplesSheet = true
                    }
                    MenuActionRow("Settings") {
                        showMenuDialog = false
                        onNavigateToSettings()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMenuDialog = false }) {
                    Text("Close", color = ext.cyanAccent)
                }
            }
        )
    }

    // Crown Premium / Zony Companion Modal
    if (showCrownDialog) {
        AlertDialog(
            onDismissRequest = { showCrownDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldenCrownBadge(size = 28.dp)
                    Text("Download Zone Premium", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZonyMascotAvatar(size = 76.dp, floating = true)
                    Text(
                        text = "All core Download Zone capabilities are unlocked: resumable HTTPS downloads, automatic local thumbnails, zero tracking, and official Android Share Sheet integration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showCrownDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Got It")
                }
            }
        )
    }

    // Verified Open-License Samples Sheet (Real 1-Tap Local Download)
    if (showSamplesSheet) {
        AlertDialog(
            onDismissRequest = { showSamplesSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Verified Open-License MP4s",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Download real public-domain MP4 videos directly to /Download Zone/ with live speed telemetry, pause/resume, thumbnails, and sharing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    VerifiedOpenSamples.items.forEach { sample ->
                        Surface(
                            onClick = {
                                showSamplesSheet = false
                                onTrySample(sample)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sample_option_${sample.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sample.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sample.licenseNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.cyanAccent
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = ext.cyanAccent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSamplesSheet = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Platform Quick Guidance Dialog
    tappedPlatform?.let { platform ->
        AlertDialog(
            onDismissRequest = { tappedPlatform = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformSquircleIcon(platformId = platform.id, size = 40.dp)
                    Column {
                        Text(platform.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (platform.isConnected) "Connected" else "Not Connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (platform.isConnected) ext.success else ext.cyanAccent
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = platform.shortDescription,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ext.cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = platform.authorizedMethodNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    NeonPillButton(
                        text = "Try Verified Sample Download",
                        onClick = {
                            tappedPlatform = null
                            onTrySample(VerifiedOpenSamples.items.first())
                        },
                        icon = Icons.Rounded.Download,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        tappedPlatform = null
                        onNavigateToConnect()
                    }
                ) {
                    Text("Manage in Connect Apps", color = ext.cyanAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { tappedPlatform = null }) {
                    Text("Close")
                }
            }
        )
    }
}

/**
 * Consistent modern platform tile card with uniform rounded surface, crisp hairline border,
 * subtle emerald connected indicator dot, and tactile press bounce micro-animation.
 */
@Composable
private fun ModernPlatformCard(
    platform: ConnectedPlatformEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.90f) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (platform.isConnected) {
                ElectricBlue.copy(alpha = if (ext.isDark) 0.45f else 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (ext.isDark) 0.65f else 0.85f)
            }
        ),
        modifier = modifier
            .pressBounceScale(interactionSource, pressedScale = 0.94f)
            .testTag("home_platform_${platform.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 11.dp)
        ) {
            if (platform.isConnected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(EmeraldBright)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PlatformSquircleIcon(
                    platformId = platform.id,
                    size = 44.dp
                )
                Text(
                    text = if (platform.id == "twitter") "X" else platform.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Compact horizontal Recent Download card with thumbnail, play badge, size/quality metadata,
 * share shortcut, and smooth spring press feedback.
 */
@Composable
private fun CompactRecentDownloadRow(
    video: DownloadEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onOpen,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.88f) else Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .pressBounceScale(interactionSource, pressedScale = 0.98f)
            .testTag("home_recent_tile_${video.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 46.dp)
                    .clip(RoundedCornerShape(10.dp))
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
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.displayFileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${ShareUtils.formatBytes(video.totalBytes)} • ${video.resolution.ifBlank { video.qualityLabel }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier.testTag("home_recent_share_${video.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.action_share),
                    tint = ext.cyanAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuActionRow(title: String, onClick: () -> Unit) {
    val ext = LocalExtendedColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ext.cyanAccent
            )
        }
    }
}
