package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.download.ShareUtils
import com.example.data.local.ConnectedPlatformEntity
import com.example.ui.components.EmeraldBright
import com.example.ui.components.EmeraldDeep
import com.example.ui.components.PlatformSquircleIcon
import com.example.ui.components.ZonyMascotAvatar
import com.example.ui.components.pressBounceScale
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ConnectFilter(val label: String) {
    ALL("All"),
    CONNECTED("Connected"),
    AVAILABLE("Not Connected")
}

@Composable
fun ConnectAppsScreen(
    platforms: List<ConnectedPlatformEntity>,
    onBack: () -> Unit,
    onRequestAccess: (platformId: String) -> Unit,
    onConnectPlatform: (platformId: String, accountLabel: String) -> Unit,
    onDisconnectPlatform: (platformId: String) -> Unit
) {
    val ext = LocalExtendedColors.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(ConnectFilter.ALL) }
    var expandedPlatformId by remember { mutableStateOf<String?>(null) }
    var connectingPlatformId by remember { mutableStateOf<String?>(null) }
    var pendingAuthorizePlatform by remember { mutableStateOf<ConnectedPlatformEntity?>(null) }
    var manageConnectedPlatform by remember { mutableStateOf<ConnectedPlatformEntity?>(null) }
    var showSecurityDialog by remember { mutableStateOf(false) }

    val connectedCount = remember(platforms) { platforms.count { it.isConnected } }
    val notConnectedCount = remember(platforms) { platforms.count { !it.isConnected } }

    val filteredPlatforms = remember(platforms, searchQuery, selectedFilter) {
        val query = searchQuery.trim()
        platforms.filter { p ->
            val matchesFilter = when (selectedFilter) {
                ConnectFilter.ALL -> true
                ConnectFilter.CONNECTED -> p.isConnected
                ConnectFilter.AVAILABLE -> !p.isConnected
            }
            val matchesQuery = query.isEmpty() ||
                p.name.contains(query, ignoreCase = true) ||
                p.category.contains(query, ignoreCase = true) ||
                p.hostPattern.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val connectedVisible = remember(filteredPlatforms) { filteredPlatforms.filter { it.isConnected } }
    val availableVisible = remember(filteredPlatforms) { filteredPlatforms.filter { !it.isConnected } }

    // Smooth entrance matching HomeScreen
    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
        )
    }

    val searchBorderColor by animateColorAsState(
        targetValue = if (isSearchFocused) {
            NeonCyan.copy(alpha = 0.85f)
        } else {
            ElectricBlue.copy(alpha = if (ext.isDark) 0.38f else 0.28f)
        },
        animationSpec = tween(220),
        label = "connect_search_border"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(entranceProgress.value)
            .graphicsLayer {
                translationY = (1f - entranceProgress.value) * 12f
            },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .testTag("connect_apps_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Top Bar matching Home identity
            item(key = "connect_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("connect_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Text(
                        text = "Connect Apps",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    IconButton(
                        onClick = { showSecurityDialog = true },
                        modifier = Modifier.testTag("connect_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Integration & privacy info",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // 2. Beautiful Connect Apps Header Summary Card
            item(key = "connect_header_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (ext.isDark) 0.75f else 0.9f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ZonyMascotAvatar(size = 48.dp, floating = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Official Share Integrations",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Configure quick Android Share Sheet handoff for your own or authorized links.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeaderStatusStat(
                                dotColor = EmeraldBright,
                                label = "$connectedCount Connected",
                                modifier = Modifier.weight(1f)
                            )
                            HeaderStatusStat(
                                dotColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                label = "$notConnectedCount Available",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Search Bar to Find Platforms (matches Home capsule language)
            item(key = "connect_search_bar") {
                val pillShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(pillShape)
                        .background(if (ext.isDark) Color(0xFF0A1732) else Color.White)
                        .border(
                            width = if (isSearchFocused) 1.5.dp else 1.dp,
                            color = searchBorderColor,
                            shape = pillShape
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search platforms",
                            tint = if (isSearchFocused) ext.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search supported platforms...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(NeonCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isSearchFocused = it.isFocused }
                                    .testTag("connect_search_input")
                            )
                        }
                        AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("connect_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Filter Pills (All / Connected / Not Connected)
            item(key = "connect_filter_pills") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConnectFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        val chipInteraction = remember { MutableInteractionSource() }
                        val count = when (filter) {
                            ConnectFilter.ALL -> platforms.size
                            ConnectFilter.CONNECTED -> connectedCount
                            ConnectFilter.AVAILABLE -> notConnectedCount
                        }
                        Surface(
                            onClick = { selectedFilter = filter },
                            interactionSource = chipInteraction,
                            shape = RoundedCornerShape(50),
                            color = if (selected) {
                                ElectricBlue.copy(alpha = if (ext.isDark) 0.26f else 0.14f)
                            } else {
                                if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.78f) else Color.White
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) ext.cyanAccent.copy(alpha = 0.75f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .pressBounceScale(chipInteraction, pressedScale = 0.96f)
                                .testTag("connect_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) ext.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 5. Empty Search / Filter State
            if (filteredPlatforms.isEmpty()) {
                item(key = "connect_empty_search") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.85f) else Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No matching platforms",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "No supported platform matched \"$searchQuery\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = ConnectFilter.ALL
                                },
                                modifier = Modifier.testTag("connect_reset_filters")
                            ) {
                                Text("Reset Search & Filter", color = ext.cyanAccent)
                            }
                        }
                    }
                }
            } else {
                // Distinct Section 1: Connected Apps
                if (connectedVisible.isNotEmpty()) {
                    item(key = "section_connected") {
                        SectionLabelRow(
                            title = "Connected Apps",
                            badgeText = "${connectedVisible.size}",
                            accent = EmeraldBright
                        )
                    }
                    items(connectedVisible, key = { "conn_${it.id}" }) { platform ->
                        ModernConnectPlatformCard(
                            platform = platform,
                            isConnecting = connectingPlatformId == platform.id,
                            isPermissionExpanded = expandedPlatformId == platform.id,
                            onTogglePermissionDetails = {
                                expandedPlatformId = if (expandedPlatformId == platform.id) null else platform.id
                            },
                            onConnectClick = { pendingAuthorizePlatform = platform },
                            onManageClick = { manageConnectedPlatform = platform }
                        )
                    }
                }

                // Distinct Section 2: Available / Not Connected Apps
                if (availableVisible.isNotEmpty()) {
                    item(key = "section_available") {
                        Spacer(Modifier.height(2.dp))
                        SectionLabelRow(
                            title = "Available to Connect",
                            badgeText = "${availableVisible.size}",
                            accent = ext.cyanAccent
                        )
                    }
                    items(availableVisible, key = { "avail_${it.id}" }) { platform ->
                        ModernConnectPlatformCard(
                            platform = platform,
                            isConnecting = connectingPlatformId == platform.id,
                            isPermissionExpanded = expandedPlatformId == platform.id,
                            onTogglePermissionDetails = {
                                expandedPlatformId = if (expandedPlatformId == platform.id) null else platform.id
                            },
                            onConnectClick = { pendingAuthorizePlatform = platform },
                            onManageClick = { manageConnectedPlatform = platform }
                        )
                    }
                }
            }

            // 6. Privacy, Security & Authorized Media Section (clear honest policy disclosure)
            item(key = "privacy_security_section") {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        ElectricBlue.copy(alpha = if (ext.isDark) 0.40f else 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connect_privacy_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.verticalGradient(listOf(EmeraldBright, EmeraldDeep))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Privacy & Security Commitment",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Official Android integration • Zero invasive access",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright
                                )
                            }
                        }

                        SecurityBulletRow(
                            icon = Icons.Rounded.IosShare,
                            title = "Official Share Sheet Only",
                            body = "Uses Android's built-in Share Intent. No passwords, cookies, or private account tokens are ever requested or stored."
                        )
                        SecurityBulletRow(
                            icon = Icons.Rounded.Lock,
                            title = "Minimal Permissions",
                            body = "Never asks for Contacts, Camera, Location, or broad external storage access. Optional notifications alert you when saves finish."
                        )
                        SecurityBulletRow(
                            icon = Icons.Rounded.GppGood,
                            title = "Authorized Downloads Only",
                            body = "Connecting an app only simplifies link sharing. It never unlocks or bypasses DRM, private access controls, or platform download restrictions."
                        )

                        OutlinedButton(
                            onClick = { onRequestAccess("") },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("connect_review_permissions_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ext.cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Review Android Permissions",
                                color = ext.cyanAccent,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    // Explicit Permission Explanation & Connect Confirmation Dialog
    pendingAuthorizePlatform?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingAuthorizePlatform = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformSquircleIcon(platformId = target.id, size = 40.dp)
                    Column {
                        Text("Connect ${target.name}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Official Android Share Integration",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.cyanAccent
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "EXACT PERMISSION & WHY",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.cyanAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = target.permissionExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Text(
                        text = "Important: Connecting ${target.name} sets up link recognition and Android Share Sheet handoff. It does NOT automatically enable downloading restricted, private, or DRM-protected videos—only videos you own or are authorized to save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        pendingAuthorizePlatform = null
                        connectingPlatformId = id
                        scope.launch {
                            delay(480L)
                            onConnectPlatform(id, "Share Sheet Ready")
                            connectingPlatformId = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.testTag("confirm_connect_platform_btn")
                ) {
                    Text("Confirm & Connect")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            val id = target.id
                            pendingAuthorizePlatform = null
                            onRequestAccess(id)
                        },
                        modifier = Modifier.testTag("open_full_permissions_btn")
                    ) {
                        Text("Permissions", color = ext.cyanAccent)
                    }
                    TextButton(onClick = { pendingAuthorizePlatform = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    // Manage / Disconnect Connected Platform Dialog
    manageConnectedPlatform?.let { target ->
        AlertDialog(
            onDismissRequest = { manageConnectedPlatform = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformSquircleIcon(platformId = target.id, size = 40.dp)
                    Column {
                        Text(target.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Connected • Official Share Sheet",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = target.permissionExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    target.connectedAt?.let { ts ->
                        Text(
                            text = "Connected on ${ShareUtils.formatDate(ts)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Reminder: Only direct authorized or user-owned HTTPS videos can be downloaded. Restricted or DRM-protected videos are never bypassed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDisconnectPlatform(target.id)
                        manageConnectedPlatform = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.danger),
                    modifier = Modifier.testTag("disconnect_btn_${target.id}")
                ) {
                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Disconnect")
                }
            },
            dismissButton = {
                TextButton(onClick = { manageConnectedPlatform = null }) {
                    Text("Done")
                }
            }
        )
    }

    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("About App Connections") },
            text = {
                Text(
                    "Download Zone connects with supported apps using Android's official Share Intent (ACTION_SEND). When you tap Share in another app and pick Download Zone, the link is handed over locally without requiring your login credentials or unnecessary permissions.\n\nConnecting an app never unlocks DRM-protected, private, or restricted videos.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = { showSecurityDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Understood")
                }
            }
        )
    }
}

@Composable
private fun HeaderStatusStat(
    dotColor: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SectionLabelRow(
    title: String,
    badgeText: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.16f)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

/**
 * Modern individual platform card with animated connection border/state transitions,
 * explicit permission details toggle, and clear visual distinction between Connected and Not Connected.
 */
@Composable
private fun ModernConnectPlatformCard(
    platform: ConnectedPlatformEntity,
    isConnecting: Boolean,
    isPermissionExpanded: Boolean,
    onTogglePermissionDetails: () -> Unit,
    onConnectClick: () -> Unit,
    onManageClick: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val cardInteraction = remember { MutableInteractionSource() }
    val actionInteraction = remember { MutableInteractionSource() }

    val borderColor by animateColorAsState(
        targetValue = when {
            isConnecting -> NeonCyan.copy(alpha = 0.8f)
            platform.isConnected -> EmeraldBright.copy(alpha = if (ext.isDark) 0.45f else 0.55f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (ext.isDark) 0.65f else 0.85f)
        },
        animationSpec = tween(320),
        label = "platform_border_${platform.id}"
    )

    val cardBgColor by animateColorAsState(
        targetValue = if (platform.isConnected) {
            if (ext.isDark) Color(0xFF0C1C38) else Color(0xFFF3FBF8)
        } else {
            if (ext.isDark) Color(0xFF0A1732).copy(alpha = 0.88f) else Color.White
        },
        animationSpec = tween(320),
        label = "platform_bg_${platform.id}"
    )

    Surface(
        onClick = onTogglePermissionDetails,
        interactionSource = cardInteraction,
        shape = RoundedCornerShape(20.dp),
        color = cardBgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .pressBounceScale(cardInteraction, pressedScale = 0.985f)
            .testTag("platform_card_${platform.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlatformSquircleIcon(platformId = platform.id, size = 46.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = platform.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    // Clear Connection Status Indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isConnecting -> NeonCyan
                                        platform.isConnected -> EmeraldBright
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    }
                                )
                        )
                        Text(
                            text = when {
                                isConnecting -> "Connecting..."
                                platform.isConnected -> "Connected • Share Sheet"
                                else -> "Not Connected"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isConnecting -> NeonCyan
                                platform.isConnected -> EmeraldBright
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                // Animated Connect / Connecting / Connected Action Control
                AnimatedContent(
                    targetState = when {
                        isConnecting -> 1
                        platform.isConnected -> 2
                        else -> 0
                    },
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "connect_btn_anim_${platform.id}"
                ) { state ->
                    when (state) {
                        1 -> {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = NeonCyan,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        2 -> {
                            Surface(
                                onClick = onManageClick,
                                interactionSource = actionInteraction,
                                shape = RoundedCornerShape(50),
                                color = EmeraldBright.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .pressBounceScale(actionInteraction, pressedScale = 0.94f)
                                    .testTag("manage_btn_${platform.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Connected",
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Manage",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .pressBounceScale(actionInteraction, pressedScale = 0.94f)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00B8F4), ElectricBlue)
                                        )
                                    )
                                    .clickable(
                                        interactionSource = actionInteraction,
                                        indication = null,
                                        onClick = onConnectClick
                                    )
                                    .padding(horizontal = 18.dp)
                                    .testTag("connect_btn_${platform.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Connect",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Compact inline permission explanation header (tap card to expand full policy details)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = ext.cyanAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Permission: Share Sheet link handoff only",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (isPermissionExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isPermissionExpanded) "Hide permission details" else "Show permission details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = isPermissionExpanded,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = platform.permissionExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${platform.authorizedMethodNote} Connecting does not unlock restricted or DRM-protected videos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityBulletRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    val ext = LocalExtendedColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ext.cyanAccent,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
