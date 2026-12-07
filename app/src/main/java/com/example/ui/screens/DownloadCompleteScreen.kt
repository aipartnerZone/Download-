package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.ShareUtils
import com.example.data.local.DownloadEntity
import com.example.ui.components.DownloadCompleteHero
import com.example.ui.components.NeonOutlinedPillButton
import com.example.ui.components.NeonPillButton
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import java.io.File

/**
 * Matches Screen 8 ("Download Complete!") from the reference mockup with animated confetti,
 * glowing emerald checkmark, saved folder path, thumbnail preview, Open Video, Share, and Back to Home.
 */
@Composable
fun DownloadCompleteScreen(
    video: DownloadEntity?,
    onOpenVideo: (DownloadEntity) -> Unit,
    onShareVideo: (DownloadEntity) -> Unit,
    onOpenDownloadsFolder: () -> Unit,
    onBackToHome: () -> Unit
) {
    val ext = LocalExtendedColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("download_complete_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Festive confetti + glowing emerald checkmark hero
            DownloadCompleteHero()

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Download Complete!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Video saved in\n/${video?.destinationLabel ?: "Downloads/DownloadZone"}/",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (video != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${video.displayFileName} • ${ShareUtils.formatBytes(video.totalBytes)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.cyanAccent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("complete_saved_filename")
                )
            }

            Spacer(Modifier.height(22.dp))

            // Video Thumbnail Preview Card matching Screen 8
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.2f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.4.dp,
                        Brush.horizontalGradient(
                            listOf(ElectricBlue.copy(alpha = 0.7f), NeonCyan.copy(alpha = 0.8f))
                        ),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable(enabled = video != null) { video?.let(onOpenVideo) }
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!video?.thumbnailPath.isNullOrBlank() && File(video!!.thumbnailPath!!).exists()) {
                    AsyncImage(
                        model = File(video.thumbnailPath),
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

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play downloaded video",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // 1. Open Video bright blue pill CTA
            NeonPillButton(
                text = "Open Video",
                onClick = { video?.let(onOpenVideo) },
                enabled = video != null,
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth(),
                tag = "complete_open_video_button"
            )

            Spacer(Modifier.height(14.dp))

            // 2. Share neon-outlined dark pill
            NeonOutlinedPillButton(
                text = "Share",
                onClick = { video?.let(onShareVideo) },
                icon = Icons.Rounded.Share,
                modifier = Modifier.fillMaxWidth(),
                tag = "complete_share_button"
            )

            Spacer(Modifier.height(12.dp))

            // 3. Open Downloads Folder pill
            NeonOutlinedPillButton(
                text = "Open Downloads Folder",
                onClick = onOpenDownloadsFolder,
                icon = Icons.Rounded.Folder,
                modifier = Modifier.fillMaxWidth(),
                tag = "complete_open_folder_button"
            )

            Spacer(Modifier.height(12.dp))

            // 4. Back to Home subtle dark pill
            Surface(
                onClick = onBackToHome,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.72f else 0.9f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("complete_back_home_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Back to Home",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
