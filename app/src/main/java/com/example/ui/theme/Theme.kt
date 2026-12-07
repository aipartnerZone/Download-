package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

@Immutable
data class DownloadZoneExtendedColors(
    val isDark: Boolean,
    val gradientStart: Color,
    val gradientEnd: Color,
    val cardGlowBorder: Color,
    val cardElevated: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cyanAccent: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    DownloadZoneExtendedColors(
        isDark = true,
        gradientStart = ElectricBlue,
        gradientEnd = NeonCyan,
        cardGlowBorder = Color(0x4400E5FF),
        cardElevated = DeepNavy800,
        success = EmeraldGlow,
        warning = AmberPulse,
        danger = CoralAlert,
        cyanAccent = NeonCyan
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = DeepNavy700,
    onPrimaryContainer = NeonCyanSoft,
    secondary = NeonCyan,
    onSecondary = DeepNavy950,
    secondaryContainer = Color(0xFF0E304A),
    onSecondaryContainer = NeonCyanSoft,
    tertiary = EmeraldGlow,
    onTertiary = DeepNavy950,
    background = DeepNavy900,
    onBackground = TextIcePrimary,
    surface = DeepNavy800,
    onSurface = TextIcePrimary,
    surfaceVariant = DeepNavy700,
    onSurfaceVariant = TextIceSecondary,
    surfaceContainerLowest = DeepNavy950,
    surfaceContainerLow = DeepNavy900,
    surfaceContainer = DeepNavy800,
    surfaceContainerHigh = DeepNavy700,
    surfaceContainerHighest = DeepNavy600,
    outline = Color(0xFF28467A),
    outlineVariant = Color(0xFF1B325B),
    error = CoralAlert,
    onError = Color.White,
    errorContainer = Color(0xFF4A1326),
    onErrorContainer = Color(0xFFFFD9E1)
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF072B6B),
    secondary = DeepCyanSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF4FA),
    onSecondaryContainer = Color(0xFF003B47),
    tertiary = Color(0xFF008F5D),
    onTertiary = Color.White,
    background = IceCanvas,
    onBackground = InkNavyPrimary,
    surface = IceSurface,
    onSurface = InkNavyPrimary,
    surfaceVariant = IceSurfaceVariant,
    onSurfaceVariant = InkNavySecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAFF),
    surfaceContainer = IceSurface,
    surfaceContainerHigh = IceSurfaceVariant,
    surfaceContainerHighest = Color(0xFFD2E2FC),
    outline = Color(0xFF8AA5D4),
    outlineVariant = IceBorder,
    error = Color(0xFFD92D57),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5EC),
    onErrorContainer = Color(0xFF6B0A23)
)

private val DownloadZoneShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DownloadZoneTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) {
        DownloadZoneExtendedColors(
            isDark = true,
            gradientStart = ElectricBlue,
            gradientEnd = NeonCyan,
            cardGlowBorder = Color(0x4500E5FF),
            cardElevated = DeepNavy800,
            success = EmeraldGlow,
            warning = AmberPulse,
            danger = CoralAlert,
            cyanAccent = NeonCyan
        )
    } else {
        DownloadZoneExtendedColors(
            isDark = false,
            gradientStart = CobaltPrimary,
            gradientEnd = DeepCyanSecondary,
            cardGlowBorder = Color(0x401565FF),
            cardElevated = IceSurface,
            success = Color(0xFF009B63),
            warning = Color(0xFFD98200),
            danger = Color(0xFFD92D57),
            cyanAccent = DeepCyanSecondary
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DownloadZoneTypography,
            shapes = DownloadZoneShapes,
            content = content
        )
    }
}
