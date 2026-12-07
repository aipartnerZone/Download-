package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.sin

val GoldCrownBright = Color(0xFFFFD54F)
val GoldCrownDeep = Color(0xFFFF9100)
val NeonElectricStart = Color(0xFF00D2FF)
val NeonElectricEnd = Color(0xFF1565FF)
val EmeraldBright = Color(0xFF00F29A)
val EmeraldDeep = Color(0xFF00B86B)

/**
 * Smooth tactile spring micro-animation for interactive cards and buttons.
 */
fun Modifier.pressBounceScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_bounce_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Restrained, slow-drifting atmospheric background orbs in deep electric blue and soft cyan.
 * Adds quiet depth without visual clutter or harsh glow.
 */
@Composable
fun SubtleAmbientBackdrop(
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val transition = rememberInfiniteTransition(label = "ambient_backdrop")
    val driftX by transition.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_x"
    )
    val driftY by transition.animateFloat(
        initialValue = -0.04f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_y"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val primaryAlpha = if (ext.isDark) 0.14f else 0.08f
        val secondaryAlpha = if (ext.isDark) 0.09f else 0.06f

        // Upper-left deep electric blue atmospheric bloom
        val orb1 = Offset(w * (0.20f + driftX), h * (0.12f + driftY))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricBlue.copy(alpha = primaryAlpha),
                    ElectricBlue.copy(alpha = primaryAlpha * 0.35f),
                    Color.Transparent
                ),
                center = orb1,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = orb1
        )

        // Mid-right soft cyan accent drift
        val orb2 = Offset(w * (0.86f - driftX), h * (0.42f - driftY))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = secondaryAlpha),
                    ElectricBlue.copy(alpha = secondaryAlpha * 0.3f),
                    Color.Transparent
                ),
                center = orb2,
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = orb2
        )

        // Subtle lower depth vignette orb
        val orb3 = Offset(w * (0.45f + driftY), h * 0.88f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricBlue.copy(alpha = secondaryAlpha * 0.9f),
                    Color.Transparent
                ),
                center = orb3,
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = orb3
        )
    }
}

/**
 * Custom Canvas recreation of the Download Zone glowing orbital Play-triangle emblem
 * with tilted neon cyan halo rings and optional golden crown perched on the top-left.
 */
@Composable
fun DownloadZoneOrbitalLogo(
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    showCrown: Boolean = true,
    animate: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "dz_logo_anim")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )
    val effectivePulse = if (animate) pulse else 0.45f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.52f
        val cy = h * 0.56f
        val r = minOf(w, h) * 0.44f

        // Ambient radial cyan/blue aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = effectivePulse),
                    ElectricBlue.copy(alpha = effectivePulse * 0.45f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.25f
            ),
            radius = r * 1.25f,
            center = Offset(cx, cy)
        )

        // Back orbital ring (tilted ellipse)
        rotate(degrees = -14f, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.horizontalGradient(
                    colors = listOf(NeonCyan, ElectricBlue, NeonCyan)
                ),
                topLeft = Offset(cx - r * 1.05f, cy - r * 0.36f),
                size = Size(r * 2.1f, r * 0.72f),
                style = Stroke(width = r * 0.14f)
            )
        }

        // Outer glossy rounded play triangle body
        val outerPath = Path().apply {
            moveTo(cx - r * 0.52f, cy - r * 0.66f)
            lineTo(cx + r * 0.68f, cy)
            lineTo(cx - r * 0.52f, cy + r * 0.66f)
            close()
        }
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                colors = listOf(NeonCyan, ElectricBlue, Color(0xFF0A3485)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            ),
            style = Stroke(
                width = r * 0.24f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0A1D42), Color(0xFF050E24)),
                start = Offset(cx - r * 0.5f, cy - r * 0.5f),
                end = Offset(cx + r * 0.5f, cy + r * 0.5f)
            )
        )

        // Inner bright cyan play triangle
        val innerPath = Path().apply {
            moveTo(cx - r * 0.28f, cy - r * 0.34f)
            lineTo(cx + r * 0.36f, cy)
            lineTo(cx - r * 0.28f, cy + r * 0.34f)
            close()
        }
        drawPath(
            path = innerPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF80F8FF), NeonCyan, ElectricBlue),
                start = Offset(cx - r * 0.3f, cy - r * 0.3f),
                end = Offset(cx + r * 0.4f, cy + r * 0.3f)
            )
        )

        // Front orbital swoosh highlight crossing lower half
        rotate(degrees = -14f, pivot = Offset(cx, cy)) {
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), NeonCyan, ElectricBlue)
                ),
                startAngle = 15f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.05f, cy - r * 0.36f),
                size = Size(r * 2.1f, r * 0.72f),
                style = Stroke(width = r * 0.13f, cap = StrokeCap.Round)
            )
        }

        // Golden Crown perched playfully on top-left corner
        if (showCrown) {
            rotate(degrees = -22f, pivot = Offset(cx - r * 0.48f, cy - r * 0.72f)) {
                val kx = cx - r * 0.52f
                val ky = cy - r * 0.76f
                val kw = r * 0.58f
                val kh = r * 0.38f

                val crownPath = Path().apply {
                    moveTo(kx - kw * 0.5f, ky + kh * 0.45f)
                    lineTo(kx - kw * 0.55f, ky - kh * 0.25f)
                    lineTo(kx - kw * 0.2f, ky + kh * 0.08f)
                    lineTo(kx, ky - kh * 0.5f)
                    lineTo(kx + kw * 0.2f, ky + kh * 0.08f)
                    lineTo(kx + kw * 0.55f, ky - kh * 0.25f)
                    lineTo(kx + kw * 0.5f, ky + kh * 0.45f)
                    close()
                }
                drawPath(
                    path = crownPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFF59D), GoldCrownBright, GoldCrownDeep),
                        startY = ky - kh * 0.5f,
                        endY = ky + kh * 0.5f
                    )
                )
                // Crown pearls
                val pearlR = r * 0.055f
                drawCircle(Color(0xFFFFF8E1), pearlR, Offset(kx - kw * 0.55f, ky - kh * 0.28f))
                drawCircle(Color(0xFFFFF8E1), pearlR * 1.15f, Offset(kx, ky - kh * 0.52f))
                drawCircle(Color(0xFFFFF8E1), pearlR, Offset(kx + kw * 0.55f, ky - kh * 0.28f))
            }
        }
    }
}

@Composable
fun GoldenCrownBadge(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.32f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.68f, h * 0.54f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.80f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF59D), GoldCrownBright, GoldCrownDeep)
            )
        )
        drawCircle(Color(0xFFFFF8E1), w * 0.06f, Offset(w * 0.08f, h * 0.31f))
        drawCircle(Color(0xFFFFF8E1), w * 0.07f, Offset(w * 0.50f, h * 0.18f))
        drawCircle(Color(0xFFFFF8E1), w * 0.06f, Offset(w * 0.92f, h * 0.31f))
    }
}

/**
 * Bold italic DOWNLOAD / ZONE typographic wordmark matching Splash & Home headers.
 */
@Composable
fun DownloadZoneWordmark(
    modifier: Modifier = Modifier,
    large: Boolean = true,
    centerAlign: Boolean = true
) {
    val ext = LocalExtendedColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = if (centerAlign) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = "DOWNLOAD",
            style = TextStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                fontSize = if (large) 34.sp else 23.sp,
                letterSpacing = 1.sp,
                color = if (ext.isDark) Color.White else MaterialTheme.colorScheme.onBackground
            )
        )
        Text(
            text = "ZONE",
            style = TextStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = if (large) 46.sp else 32.sp,
                lineHeight = if (large) 46.sp else 32.sp,
                letterSpacing = 2.sp,
                brush = Brush.horizontalGradient(
                    colors = listOf(NeonCyan, Color(0xFF42A5F5), ElectricBlue)
                )
            )
        )
    }
}

/**
 * Glowing 3D-style Orbital Checkmark Shield for the Permission Required screen.
 */
@Composable
fun OrbitalShieldHero(
    modifier: Modifier = Modifier,
    size: Dp = 148.dp
) {
    val transition = rememberInfiniteTransition(label = "shield_glow")
    val pulse by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield_pulse"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.42f

            // Glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = pulse),
                        ElectricBlue.copy(alpha = pulse * 0.4f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.35f
                ),
                radius = r * 1.35f,
                center = Offset(cx, cy)
            )

            // Orbital swooshes
            rotate(degrees = -16f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.85f), ElectricBlue)),
                    topLeft = Offset(cx - r * 1.12f, cy - r * 0.38f),
                    size = Size(r * 2.24f, r * 0.76f),
                    style = Stroke(width = r * 0.08f)
                )
            }

            // Shield silhouette
            val shieldPath = Path().apply {
                moveTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.72f, cy - r * 0.56f)
                lineTo(cx + r * 0.66f, cy + r * 0.14f)
                quadraticTo(cx + r * 0.52f, cy + r * 0.68f, cx, cy + r * 0.94f)
                quadraticTo(cx - r * 0.52f, cy + r * 0.68f, cx - r * 0.66f, cy + r * 0.14f)
                lineTo(cx - r * 0.72f, cy - r * 0.56f)
                close()
            }
            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(
                    colors = listOf(NeonCyan, ElectricBlue, Color(0xFF0E47B5))
                )
            )
            drawPath(
                path = shieldPath,
                color = Color.White.copy(alpha = 0.55f),
                style = Stroke(width = r * 0.055f)
            )

            // Sparkle dots
            drawCircle(NeonCyan, r * 0.07f, Offset(cx - r * 0.95f, cy - r * 0.55f))
            drawCircle(Color.White, r * 0.05f, Offset(cx + r * 0.96f, cy - r * 0.62f))
            drawCircle(NeonCyan, r * 0.06f, Offset(cx + r * 0.86f, cy + r * 0.52f))
        }

        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.38f)
        )
    }
}

/**
 * Glossy rounded-square platform icon matching the vibrant 4x2 grid and Connect Apps list.
 */
@Composable
fun PlatformSquircleIcon(
    platformId: String,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush: Brush
    val symbol: String?
    val iconVector: ImageVector?

    when (platformId) {
        "youtube" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFFFF1E1E), Color(0xFFC60000)))
            symbol = null
            iconVector = Icons.Rounded.PlayArrow
        }
        "instagram" -> {
            bgBrush = Brush.linearGradient(
                listOf(Color(0xFF7B2FF7), Color(0xFFE1306C), Color(0xFFFF9A00))
            )
            symbol = null
            iconVector = Icons.Rounded.CameraAlt
        }
        "facebook" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF2E89FF), Color(0xFF1557D0)))
            symbol = "f"
            iconVector = null
        }
        "tiktok" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF161C2E), Color(0xFF090D18)))
            symbol = null
            iconVector = Icons.Rounded.MusicNote
        }
        "whatsapp" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF2CE668), Color(0xFF0FB848)))
            symbol = null
            iconVector = Icons.Rounded.Chat
        }
        "twitter" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF1A2236), Color(0xFF0A0E17)))
            symbol = "𝕏"
            iconVector = null
        }
        "telegram" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF39B9FF), Color(0xFF1B8AD6)))
            symbol = null
            iconVector = Icons.AutoMirrored.Rounded.Send
        }
        "pinterest" -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFFE60023), Color(0xFFA8001A)))
            symbol = "P"
            iconVector = null
        }
        else -> {
            bgBrush = Brush.linearGradient(listOf(NeonElectricStart, NeonElectricEnd))
            symbol = null
            iconVector = Icons.Rounded.Tag
        }
    }

    val borderCol = when (platformId) {
        "tiktok" -> NeonCyan.copy(alpha = 0.7f)
        "twitter" -> Color.White.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.22f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderCol, shape),
        contentAlignment = Alignment.Center
    ) {
        if (symbol != null) {
            Text(
                text = symbol,
                style = TextStyle(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.50f).sp,
                    color = Color.White
                )
            )
        } else if (iconVector != null) {
            if (platformId == "tiktok") {
                // Iconic cyan/magenta offset music note accent
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = Color(0xFFFF2A7A),
                    modifier = Modifier
                        .size(size * 0.56f)
                        .padding(start = 2.dp, top = 2.dp)
                )
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier
                        .size(size * 0.56f)
                        .padding(end = 2.dp, bottom = 2.dp)
                )
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            } else {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

/**
 * Full-width glowing electric-blue neon capsule button matching the mockup CTAs
 * ("Allow Permission", "Open Video", "Open Downloads Folder").
 */
@Composable
fun NeonPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tag: String = ""
) {
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val gradient = Brush.horizontalGradient(
        colors = if (enabled) {
            listOf(Color(0xFF00B8F4), Color(0xFF1A6DFF), Color(0xFF1256DB))
        } else {
            listOf(Color(0xFF253552), Color(0xFF1D2B44))
        }
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(52.dp)
            .pressBounceScale(interactionSource)
            .shadow(
                elevation = if (enabled) 5.dp else 0.dp,
                shape = shape,
                ambientColor = ElectricBlue.copy(alpha = 0.4f),
                spotColor = ElectricBlue.copy(alpha = 0.45f)
            )
            .let { if (tag.isNotBlank()) it.testTag(tag) else it },
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient, shape)
                .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Dark glossy pill button with glowing blue rim ("Not Now", "Pause", "Share", "Back to Home").
 */
@Composable
fun NeonOutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tag: String = ""
) {
    val ext = LocalExtendedColors.current
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .height(50.dp)
            .pressBounceScale(interactionSource)
            .let { if (tag.isNotBlank()) it.testTag(tag) else it },
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.86f else 0.96f),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    ElectricBlue.copy(alpha = 0.45f),
                    NeonCyan.copy(alpha = 0.50f),
                    ElectricBlue.copy(alpha = 0.45f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Subtle animated electric-blue waveform bars at the bottom of the Downloading screen.
 */
@Composable
fun BottomWaveEqualizer(
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "wave_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val barCount = 46
        val barSpacing = size.width / barCount
        val barWidth = barSpacing * 0.52f
        val p = if (active) phase else 0f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount
            val envelope = sin(norm * PI).toFloat().coerceAtLeast(0.15f)
            val wave = if (active) {
                0.35f + 0.65f * ((sin(p + i * 0.45f) + 1f) / 2f)
            } else {
                0.22f
            }
            val barH = size.height * envelope * wave
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.78f), ElectricBlue.copy(alpha = 0.25f))
                ),
                topLeft = Offset(i * barSpacing, size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Festive animated confetti + glowing emerald checkmark for the Download Complete screen.
 */
@Composable
fun DownloadCompleteHero(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "complete_confetti")
    val drift by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "confetti_drift"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Confetti pieces scattered around the glowing check circle
            val confetti = listOf(
                Triple(Offset(w * 0.14f, h * 0.22f + drift), Color(0xFFFFD54F), 10f),
                Triple(Offset(w * 0.24f, h * 0.74f - drift), Color(0xFFFF4081), 9f),
                Triple(Offset(w * 0.30f, h * 0.16f - drift * 0.6f), NeonCyan, 8f),
                Triple(Offset(w * 0.72f, h * 0.18f + drift * 0.7f), Color(0xFFFFAB40), 10f),
                Triple(Offset(w * 0.84f, h * 0.30f - drift), Color(0xFFE040FB), 9f),
                Triple(Offset(w * 0.78f, h * 0.72f + drift), NeonCyan, 8f),
                Triple(Offset(w * 0.18f, h * 0.48f - drift * 0.5f), EmeraldBright, 7f),
                Triple(Offset(w * 0.88f, h * 0.54f + drift * 0.5f), Color(0xFFFFD54F), 8f)
            )
            confetti.forEachIndexed { idx, (pos, color, sz) ->
                rotate(degrees = (idx * 35f) + drift * 3f, pivot = pos) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(pos.x - sz, pos.y - sz * 0.45f),
                        size = Size(sz * 2f, sz * 0.9f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }

            // Emerald radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldBright.copy(alpha = 0.55f),
                        NeonCyan.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = h * 0.52f
                ),
                radius = h * 0.52f,
                center = Offset(cx, cy)
            )

            // Outer glowing ring + emerald gradient disc
            val discR = h * 0.34f
            drawCircle(
                brush = Brush.linearGradient(listOf(NeonCyan, EmeraldBright, EmeraldDeep)),
                radius = discR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.6f),
                radius = discR,
                center = Offset(cx, cy),
                style = Stroke(width = 3.5f)
            )
        }

        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Download Complete",
            tint = Color.White,
            modifier = Modifier.size(64.dp)
        )
    }
}
