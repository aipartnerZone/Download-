package com.example.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.download.ShareUtils
import com.example.data.local.DownloadEntity
import com.example.data.model.VerifiedOpenSamples
import com.example.ui.components.InAppVideoPlayerDialog
import com.example.ui.components.SubtleAmbientBackdrop
import com.example.ui.components.pressBounceScale
import com.example.ui.navigation.NavRoutes
import com.example.ui.navigation.bottomNavDestinations
import com.example.ui.screens.ConnectAppsScreen
import com.example.ui.screens.DownloadCompleteScreen
import com.example.ui.screens.DownloadManagerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyDownloadsScreen
import com.example.ui.screens.PermissionRequiredScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.DownloadZoneViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.launch

@Composable
fun DownloadZoneApp(
    viewModel: DownloadZoneViewModel
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val ext = LocalExtendedColors.current

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val platforms by viewModel.platforms.collectAsStateWithLifecycle()
    val managerQueue by viewModel.managerQueue.collectAsStateWithLifecycle()
    val completedDownloads by viewModel.completedDownloads.collectAsStateWithLifecycle()
    val focusedDownload by viewModel.focusedDownload.collectAsStateWithLifecycle()
    val filteredLibrary by viewModel.filteredLibrary.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val activeDownloadCount by viewModel.activeDownloadCount.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val pendingPlatformId by viewModel.pendingPermissionPlatformId.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME

    val showMainNav = currentRoute == NavRoutes.HOME ||
        currentRoute == NavRoutes.CONNECT ||
        currentRoute == NavRoutes.DOWNLOADS ||
        currentRoute == NavRoutes.SETTINGS

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is UiEvent.NavigateTo -> {
                    if (event.route == NavRoutes.PERMISSIONS ||
                        event.route == NavRoutes.DOWNLOADING ||
                        event.route == NavRoutes.COMPLETE
                    ) {
                        navController.navigate(event.route) {
                            launchSingleTop = true
                        }
                    } else {
                        navigateTab(navController, event.route)
                    }
                }
            }
        }
    }

    var inAppPlaybackTarget by remember { mutableStateOf<Pair<String, android.net.Uri>?>(null) }

    val openVideo: (DownloadEntity) -> Unit = { video ->
        val result = ShareUtils.openLocalVideo(
            context = context,
            filePath = video.localFilePath,
            mimeType = video.mimeType,
            mediaStoreUri = video.mediaStoreUri
        )
        result.onFailure { err ->
            val fallbackUri = ShareUtils.resolvePlayableUri(
                context = context,
                filePath = video.localFilePath,
                mediaStoreUri = video.mediaStoreUri
            )
            if (err.message == "NO_EXTERNAL_VIDEO_PLAYER" && fallbackUri != null) {
                inAppPlaybackTarget = video.displayFileName to fallbackUri
            } else {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        err.localizedMessage ?: "Unable to open this video file."
                    )
                }
            }
        }
    }

    val shareVideo: (DownloadEntity) -> Unit = { video ->
        val result = ShareUtils.shareLocalVideo(
            context = context,
            filePath = video.localFilePath,
            title = video.displayFileName,
            mimeType = video.mimeType,
            mediaStoreUri = video.mediaStoreUri
        )
        result.onFailure { err ->
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    err.localizedMessage ?: "Unable to share video file."
                )
            }
        }
    }

    val openDownloadsFolder: () -> Unit = {
        ShareUtils.openDownloadsFolder(context).onFailure {
            navigateTab(navController, NavRoutes.DOWNLOADS)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    "Saved in ${storageStats.storagePathLabel}. Viewing in My Downloads."
                )
            }
        }
    }

    val ambientBackground = if (ext.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF040B1B),
                Color(0xFF061026),
                Color(0xFF040917)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.surfaceContainerLow
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientBackground)
    ) {
        // Subtle animated drifting electric-blue / soft-cyan background atmosphere
        SubtleAmbientBackdrop()

        val useRail = maxWidth >= 680.dp && showMainNav

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showMainNav && !useRail) {
                    FloatingNeonBottomBar(
                        currentRoute = currentRoute,
                        activeDownloadCount = activeDownloadCount,
                        onSelectRoute = { route -> navigateTab(navController, route) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    DownloadZoneNavRail(
                        currentRoute = currentRoute,
                        activeDownloadCount = activeDownloadCount,
                        onSelectRoute = { route -> navigateTab(navController, route) }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME,
                        enterTransition = {
                            fadeIn(animationSpec = tween(220)) + slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(220),
                                initialOffset = { it / 18 }
                            )
                        },
                        exitTransition = { fadeOut(animationSpec = tween(160)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                        popExitTransition = { fadeOut(animationSpec = tween(160)) }
                    ) {
                        composable(NavRoutes.HOME) {
                            HomeScreen(
                                userName = preferences.userName,
                                homeState = homeState,
                                platforms = platforms,
                                recentDownloads = completedDownloads,
                                activeDownloadCount = activeDownloadCount,
                                onLinkChanged = viewModel::onLinkChanged,
                                onClearLink = viewModel::clearLinkInput,
                                onStartDownload = { viewModel.startDownloadFromInput(allowDuplicate = false) },
                                onForceDownloadDuplicate = { viewModel.startDownloadFromInput(allowDuplicate = true) },
                                onDismissDuplicate = viewModel::dismissDuplicateNotice,
                                onTrySample = viewModel::startSampleDownload,
                                onNavigateToConnect = { navigateTab(navController, NavRoutes.CONNECT) },
                                onNavigateToPermissions = { viewModel.beginPlatformPermissionFlow(null) },
                                onNavigateToDownloading = {
                                    navController.navigate(NavRoutes.DOWNLOADING) { launchSingleTop = true }
                                },
                                onNavigateToDownloads = { navigateTab(navController, NavRoutes.DOWNLOADS) },
                                onNavigateToSettings = { navigateTab(navController, NavRoutes.SETTINGS) },
                                onOpenVideo = openVideo,
                                onShareVideo = shareVideo,
                                onClipboardEmpty = {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Clipboard is empty — copy a direct MP4 or WebM video link first.")
                                    }
                                }
                            )
                        }

                        composable(NavRoutes.CONNECT) {
                            ConnectAppsScreen(
                                platforms = platforms,
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navigateTab(navController, NavRoutes.HOME)
                                    }
                                },
                                onRequestAccess = { platformId ->
                                    viewModel.beginPlatformPermissionFlow(platformId.ifBlank { null })
                                },
                                onConnectPlatform = viewModel::connectPlatform,
                                onDisconnectPlatform = viewModel::disconnectPlatform
                            )
                        }

                        composable(NavRoutes.PERMISSIONS) {
                            val platformName = platforms.firstOrNull { it.id == pendingPlatformId }?.name
                            PermissionRequiredScreen(
                                platformName = platformName,
                                onPermissionsApproved = { granted ->
                                    viewModel.onPermissionsGranted(granted)
                                    navController.popBackStack()
                                },
                                onDismiss = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(NavRoutes.DOWNLOADING) {
                            DownloadManagerScreen(
                                focusedDownload = focusedDownload,
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navigateTab(navController, NavRoutes.HOME)
                                    }
                                },
                                onPause = viewModel::pauseDownload,
                                onResume = viewModel::resumeDownload,
                                onCancel = viewModel::cancelDownload,
                                onCompletedNavigate = { completedId ->
                                    viewModel.focusDownload(completedId)
                                    navController.navigate(NavRoutes.COMPLETE) {
                                        popUpTo(NavRoutes.DOWNLOADING) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onGoToHome = { navigateTab(navController, NavRoutes.HOME) }
                            )
                        }

                        composable(NavRoutes.COMPLETE) {
                            DownloadCompleteScreen(
                                video = focusedDownload ?: completedDownloads.firstOrNull(),
                                onOpenVideo = openVideo,
                                onShareVideo = shareVideo,
                                onOpenDownloadsFolder = openDownloadsFolder,
                                onBackToHome = {
                                    navController.navigate(NavRoutes.HOME) {
                                        popUpTo(NavRoutes.HOME) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(NavRoutes.DOWNLOADS) {
                            MyDownloadsScreen(
                                videos = filteredLibrary,
                                activeQueue = managerQueue,
                                totalSavedCount = completedDownloads.size,
                                filterState = libraryFilter,
                                storageStats = storageStats,
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navigateTab(navController, NavRoutes.HOME)
                                    }
                                },
                                onSearchChanged = viewModel::updateSearchQuery,
                                onCategorySelected = viewModel::updateCategoryFilter,
                                onSortSelected = viewModel::updateSortOption,
                                onOpenActiveDownload = { id ->
                                    viewModel.focusDownload(id)
                                    navController.navigate(NavRoutes.DOWNLOADING) { launchSingleTop = true }
                                },
                                onPauseDownload = viewModel::pauseDownload,
                                onResumeDownload = viewModel::resumeDownload,
                                onCancelDownload = viewModel::cancelDownload,
                                onOpenVideo = openVideo,
                                onShareVideo = shareVideo,
                                onDeleteVideo = viewModel::deleteDownload,
                                onClearInactive = viewModel::clearInactiveQueue,
                                onTrySample = {
                                    viewModel.startSampleDownload(VerifiedOpenSamples.items.first())
                                }
                            )
                        }

                        composable(NavRoutes.SETTINGS) {
                            SettingsScreen(
                                preferences = preferences,
                                storageStats = storageStats,
                                onThemeModeSelected = viewModel::setThemeMode,
                                onPreferredQualitySelected = viewModel::setPreferredQuality,
                                onAutoDownloadChanged = viewModel::setAutoDownload,
                                onClearCache = viewModel::clearAppCache,
                                onRateSubmitted = { stars ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Thank you for rating Download Zone $stars/5!")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // In-app native VideoView fallback if the device has no external video player installed
        inAppPlaybackTarget?.let { (title, uri) ->
            InAppVideoPlayerDialog(
                title = title,
                videoUri = uri,
                onDismiss = { inAppPlaybackTarget = null }
            )
        }
    }
}

/**
 * Reliable top-level tab navigation anchored strictly to NavRoutes.HOME (the permanent NavHost
 * startDestination). Avoids saveState/restoreState backstack stalls since ViewModel owns UI state.
 */
private fun navigateTab(navController: NavHostController, route: String) {
    val current = navController.currentBackStackEntry?.destination?.route
    if (current == route) return
    if (route == NavRoutes.HOME) {
        val popped = navController.popBackStack(NavRoutes.HOME, inclusive = false)
        if (!popped) {
            navController.navigate(NavRoutes.HOME) {
                launchSingleTop = true
            }
        }
    } else {
        navController.navigate(route) {
            popUpTo(NavRoutes.HOME) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }
}

/**
 * Floating neon-rimmed rounded bottom navigation bar:
 * Home, Connect, Downloads, Settings — with cyan active highlight & underline bar,
 * respecting WindowInsets.navigationBars.
 */
@Composable
private fun FloatingNeonBottomBar(
    currentRoute: String,
    activeDownloadCount: Int,
    onSelectRoute: (String) -> Unit
) {
    val ext = LocalExtendedColors.current
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = if (ext.isDark) 6.dp else 4.dp,
                    shape = shape,
                    ambientColor = ElectricBlue.copy(alpha = 0.25f),
                    spotColor = ElectricBlue.copy(alpha = 0.28f)
                )
                .testTag("bottom_navigation_bar"),
            shape = shape,
            color = if (ext.isDark) Color(0xFF0A1630).copy(alpha = 0.96f) else Color.White,
            border = BorderStroke(
                width = 1.dp,
                color = if (ext.isDark) ElectricBlue.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                bottomNavDestinations.forEach { dest ->
                    val isSelected = currentRoute == dest.route
                    val tabInteraction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .pressBounceScale(tabInteraction, pressedScale = 0.94f)
                            .clip(RoundedCornerShape(18.dp))
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = ripple(bounded = true, color = NeonCyan),
                                role = Role.Tab,
                                onClick = { onSelectRoute(dest.route) }
                            )
                            .padding(vertical = 8.dp)
                            .testTag(dest.testTag)
                    ) {
                        val iconContent: @Composable () -> Unit = {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        if (dest.route == NavRoutes.DOWNLOADS && activeDownloadCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = NeonCyan,
                                        contentColor = Color(0xFF041024)
                                    ) {
                                        Text(activeDownloadCount.toString())
                                    }
                                }
                            ) {
                                iconContent()
                            }
                        } else {
                            iconContent()
                        }

                        Spacer(Modifier.height(3.dp))

                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(3.dp))

                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) NeonCyan else Color.Transparent
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadZoneNavRail(
    currentRoute: String,
    activeDownloadCount: Int,
    onSelectRoute: (String) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier
            .fillMaxHeight()
            .testTag("navigation_rail")
    ) {
        bottomNavDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectRoute(dest.route) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    if (dest.route == NavRoutes.DOWNLOADS && activeDownloadCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = NeonCyan,
                                    contentColor = Color(0xFF041024)
                                ) {
                                    Text(activeDownloadCount.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label
                        )
                    }
                },
                label = { Text(dest.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = NeonCyan,
                    selectedTextColor = NeonCyan,
                    indicatorColor = ElectricBlue.copy(alpha = 0.24f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
