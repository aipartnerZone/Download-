package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalExtendedColors

/**
 * Animated futuristic download symbol featuring dual counter-rotating orbital energy arcs,
 * a pulsing glow core, and a smoothly descending geometric arrow.
 */
@Composable
fun AnimatedDownloadSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    animate: Boolean = true
) {
    val ext = LocalExtendedColors.current
    val transition = rememberInfiniteTransition(label = "dz_symbol")

    val outerRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rot"
    )
    val innerRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rot"
    )
    val arrowBounce by transition.animateFloat(
        initialValue = -0.07f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_bounce"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val rot1 = if (animate) outerRotation else 0f
    val rot2 = if (animate) innerRotation else 0f
    val bounce = if (animate) arrowBounce else 0f
    val pulse = if (animate) glowPulse else 0.35f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = minOf(w, h) / 2f

        // Radial ambient energy glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ext.cyanAccent.copy(alpha = pulse),
                    ext.gradientStart.copy(alpha = pulse * 0.4f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Subtle base portal track
        drawCircle(
            color = ext.gradientStart.copy(alpha = 0.22f),
            radius = radius * 0.82f,
            center = center,
            style = Stroke(width = radius * 0.06f)
        )

        // Outer rotating cyan/blue arc
        rotate(degrees = rot1, pivot = center) {
            val arcInset = radius * 0.14f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        ext.gradientStart,
                        ext.cyanAccent,
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = Size(w - arcInset * 2f, h - arcInset * 2f),
                style = Stroke(width = radius * 0.08f, cap = StrokeCap.Round)
            )
        }

        // Inner counter-rotating precision ring
        rotate(degrees = rot2, pivot = center) {
            val innerInset = radius * 0.27f
            drawArc(
                color = ext.cyanAccent.copy(alpha = 0.65f),
                startAngle = 40f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(w - innerInset * 2f, h - innerInset * 2f),
                style = Stroke(width = radius * 0.045f, cap = StrokeCap.Round)
            )
            drawArc(
                color = ext.gradientStart.copy(alpha = 0.65f),
                startAngle = 220f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(w - innerInset * 2f, h - innerInset * 2f),
                style = Stroke(width = radius * 0.045f, cap = StrokeCap.Round)
            )
        }

        // Descending futuristic arrow
        val dy = radius * bounce
        val strokeW = radius * 0.11f
        val arrowBrush = Brush.verticalGradient(
            colors = listOf(Color.White, ext.cyanAccent, ext.gradientStart)
        )

        val shaftTop = Offset(center.x, center.y - radius * 0.34f + dy)
        val shaftBottom = Offset(center.x, center.y + radius * 0.18f + dy)
        drawLine(
            brush = arrowBrush,
            start = shaftTop,
            end = shaftBottom,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        val wingSpan = radius * 0.26f
        val tipY = center.y + radius * 0.24f + dy
        val wingY = center.y - radius * 0.01f + dy
        drawLine(
            brush = arrowBrush,
            start = Offset(center.x - wingSpan, wingY),
            end = Offset(center.x, tipY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = arrowBrush,
            start = Offset(center.x + wingSpan, wingY),
            end = Offset(center.x, tipY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Base landing tray bar
        val trayY = center.y + radius * 0.42f
        val trayHalfW = radius * 0.28f
        drawLine(
            brush = Brush.horizontalGradient(listOf(ext.gradientStart, ext.cyanAccent, ext.gradientStart)),
            start = Offset(center.x - trayHalfW, trayY),
            end = Offset(center.x + trayHalfW, trayY),
            strokeWidth = radius * 0.075f,
            cap = StrokeCap.Round
        )
    }
}
