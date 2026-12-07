package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.NeonOutlinedPillButton
import com.example.ui.components.NeonPillButton
import com.example.ui.components.OrbitalShieldHero
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan

/**
 * Matches Screen 4 ("Permission Required") from the reference mockup while adhering strictly
 * to Google Play least-privilege policies (requests only optional POST_NOTIFICATIONS on Android 13+;
 * uses zero-permission Scoped Local Storage & Android Share Sheet instead of restricted permissions).
 */
@Composable
fun PermissionRequiredScreen(
    platformName: String?,
    onPermissionsApproved: (notificationsGranted: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalExtendedColors.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionsApproved(granted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("permission_required_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top-right close X button matching mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("permission_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Glowing Orbital Checkmark Shield centerpiece
            OrbitalShieldHero(size = 152.dp)

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Permission Required",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = if (!platformName.isNullOrBlank()) {
                    "To download authorized videos from $platformName, please allow necessary permission."
                } else {
                    "To download videos from other apps, please allow necessary permission."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            // Dark glowing permission breakdown card matching Screen 4
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.88f else 1f),
                border = BorderStroke(
                    1.1.dp,
                    Brush.verticalGradient(
                        listOf(
                            NeonCyan.copy(alpha = 0.45f),
                            ElectricBlue.copy(alpha = 0.35f)
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    PermissionItemRow(
                        icon = Icons.Rounded.Folder,
                        iconTint = Color(0xFF29B6F6),
                        title = "Storage Access",
                        subtitle = "(Save Downloads in Local Vault)"
                    )
                    PermissionItemRow(
                        icon = Icons.Rounded.Notifications,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        title = "Notification",
                        subtitle = "(Download Alerts)"
                    )
                    PermissionItemRow(
                        icon = Icons.Rounded.IosShare,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        title = "Quick Share Access",
                        subtitle = "(Receive Shared Links Instantly)"
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            NeonPillButton(
                text = "Allow Permission",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onPermissionsApproved(true)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                tag = "allow_permission_button"
            )

            Spacer(Modifier.height(14.dp))

            NeonOutlinedPillButton(
                text = "Not Now",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                tag = "not_now_permission_button"
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PermissionItemRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(30.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
