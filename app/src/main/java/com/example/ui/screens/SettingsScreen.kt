package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.download.ShareUtils
import com.example.data.download.StorageStats
import com.example.data.local.UserPreferences
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQuality
import com.example.ui.components.DownloadZoneOrbitalLogo
import com.example.ui.components.GoldCrownBright
import com.example.ui.components.GoldenCrownBadge
import com.example.ui.components.ZonyMascotAvatar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan

/**
 * Matches Screen 7 ("Settings") from the reference mockup with Download Zone hero profile card,
 * Premium User crown badge, App Theme, Download Quality, Auto Download switch, Clear Cache,
 * About Us, Privacy Policy, Rate Us, and glowing bottom Thank-You banner.
 */
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    storageStats: StorageStats,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onPreferredQualitySelected: (VideoQuality) -> Unit,
    onAutoDownloadChanged: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onRateSubmitted: (Int) -> Unit
) {
    val ext = LocalExtendedColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar matching Screen 7: Gear icon | Settings
            item(key = "settings_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 28.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            // Hero Brand Card matching Screen 7: Orbital Logo + Download Zone + Version 1.0.0 + Premium User badge
            item(key = "settings_hero_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.92f else 1f),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.horizontalGradient(
                            listOf(ElectricBlue.copy(alpha = 0.65f), NeonCyan.copy(alpha = 0.7f))
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DownloadZoneOrbitalLogo(
                            size = 72.dp,
                            showCrown = false,
                            animate = true
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Download Zone",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Version 1.0.0",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (ext.isDark) Color(0xFF0A1630) else Color(0xFFEAF2FF),
                                border = BorderStroke(1.dp, GoldCrownBright.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GoldenCrownBadge(size = 18.dp)
                                    Text(
                                        text = "Premium User",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (ext.isDark) GoldCrownBright else Color(0xFFB26A00),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Settings Rows matching Screen 7 line-by-line
            item(key = "settings_rows") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsActionItem(
                        icon = Icons.Rounded.Palette,
                        iconTint = Color(0xFFE0F7FA),
                        title = "App Theme",
                        trailingValue = when (preferences.themeMode) {
                            ThemeMode.DARK -> "Dark"
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.SYSTEM -> "System"
                        },
                        onClick = { showThemeDialog = true },
                        testTag = "settings_theme_row"
                    )
                    SettingsRowDivider()

                    SettingsActionItem(
                        icon = Icons.Rounded.Hd,
                        iconTint = Color(0xFFE0F7FA),
                        title = "Download Quality",
                        trailingValue = when (preferences.preferredQuality) {
                            VideoQuality.ORIGINAL -> "Best"
                            VideoQuality.Q_1080P -> "1080p"
                            VideoQuality.Q_720P -> "720p"
                            VideoQuality.Q_480P -> "480p"
                        },
                        onClick = { showQualityDialog = true },
                        testTag = "settings_quality_row"
                    )
                    SettingsRowDivider()

                    // Auto Download Switch Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = if (ext.isDark) Color(0xFFE0F7FA) else ElectricBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Auto Download",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = preferences.autoDownload,
                            onCheckedChange = onAutoDownloadChanged,
                            modifier = Modifier.testTag("switch_auto_download"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricBlue
                            )
                        )
                    }
                    SettingsRowDivider()

                    SettingsActionItem(
                        icon = Icons.Rounded.DeleteOutline,
                        iconTint = Color(0xFFE0F7FA),
                        title = "Clear Cache",
                        trailingValue = "(${ShareUtils.formatBytes(storageStats.cacheUsedBytes)})",
                        showChevron = false,
                        onClick = onClearCache,
                        testTag = "settings_clear_cache_row"
                    )
                    SettingsRowDivider()

                    SettingsActionItem(
                        icon = Icons.Rounded.Info,
                        iconTint = Color(0xFFE0F7FA),
                        title = "About Us",
                        onClick = { showAboutDialog = true },
                        testTag = "settings_about_row"
                    )
                    SettingsRowDivider()

                    SettingsActionItem(
                        icon = Icons.Rounded.Shield,
                        iconTint = Color(0xFFE0F7FA),
                        title = "Privacy Policy",
                        onClick = { showPrivacyDialog = true },
                        testTag = "settings_privacy_row"
                    )
                    SettingsRowDivider()

                    SettingsActionItem(
                        icon = Icons.Rounded.Star,
                        iconTint = GoldCrownBright,
                        title = "Rate Us",
                        onClick = { showRateDialog = true },
                        testTag = "settings_rate_row"
                    )
                }
            }

            // Bottom Thank You Glowing Banner matching Screen 7
            item(key = "thank_you_banner") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.9f else 1f),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.horizontalGradient(
                            listOf(ElectricBlue.copy(alpha = 0.6f), NeonCyan.copy(alpha = 0.8f), ElectricBlue.copy(alpha = 0.6f))
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    if (ext.isDark) listOf(Color(0xFF0A1938), Color(0xFF102854), Color(0xFF0A1938))
                                    else listOf(Color(0xFFEBF3FF), Color(0xFFDCEBFF))
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GoldenCrownBadge(size = 34.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Thank you for using",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Download Zone",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFFFF3B6B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    // Theme Picker Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Choose App Theme") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeModeSelected(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp)
                                .testTag("theme_option_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.themeMode == mode,
                                onClick = {
                                    onThemeModeSelected(mode)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
            }
        )
    }

    // Quality Picker Dialog
    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Default Download Quality") },
            text = {
                Column {
                    VideoQuality.entries.forEach { quality ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPreferredQualitySelected(quality)
                                    showQualityDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.preferredQuality == quality,
                                onClick = {
                                    onPreferredQualitySelected(quality)
                                    showQualityDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(quality.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZonyMascotAvatar(size = 44.dp, floating = false)
                    Column {
                        Text("Download Zone", style = MaterialTheme.typography.titleLarge)
                        Text("One Place. Your Downloads.", style = MaterialTheme.typography.labelSmall, color = ext.cyanAccent)
                    }
                }
            },
            text = {
                Text(
                    "Version 1.0.0 — Fast, local-first native Android video download manager with resumable HTTPS streaming, automatic thumbnails, persistent Room history, and official Android Share Sheet integration. Saved vault size: ${ShareUtils.formatBytes(storageStats.downloadsUsedBytes)} (${storageStats.downloadedFileCount} files).",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Done")
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "1. All downloads and history remain strictly on your device in /Download Zone/.\n\n2. Zero unnecessary permissions: Download Zone never requests contacts, camera, location, or broad external storage permissions.\n\n3. Authorized Media Only: Only download videos you own or are authorized to save. DRM and private access controls are never bypassed.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Understood")
                }
            }
        )
    }

    if (showRateDialog) {
        var rating by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showRateDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rate Download Zone") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "How are you enjoying Download Zone?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (star in 1..5) {
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = GoldCrownBright,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRateSubmitted(rating)
                        showRateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text("Submit Rating")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRateDialog = false }) { Text("Later") }
            }
        )
    }
}

@Composable
private fun SettingsActionItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    trailingValue: String? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit,
    testTag: String
) {
    val ext = LocalExtendedColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (ext.isDark) iconTint else if (iconTint == GoldCrownBright) GoldCrownBright else ElectricBlue,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        thickness = 0.8.dp
    )
}
