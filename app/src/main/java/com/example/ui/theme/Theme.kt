package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.LauncherThemeMode

@Immutable
data class AngkorExtendedColors(
    val bgPrimary: Color,
    val bgSecondary: Color,
    val glassSurface: Color,
    val elevatedSurface: Color,
    val neonAccent: Color,
    val primaryGlow: Color,
    val borderGlow: Color,
    val borderSubtle: Color,
    val textMuted: Color,
    val success: Color = StatusSuccess,
    val warning: Color = StatusWarning,
    val danger: Color = StatusDanger
)

val LocalAngkorColors = staticCompositionLocalOf {
    AngkorExtendedColors(
        bgPrimary = AngkorBgPrimary,
        bgSecondary = AngkorBgSecondary,
        glassSurface = AngkorSurfaceGlass,
        elevatedSurface = AngkorSurfaceElevated,
        neonAccent = AngkorNeonBlue,
        primaryGlow = AngkorPrimaryBlue,
        borderGlow = AngkorBorderGlow,
        borderSubtle = AngkorBorderSubtle,
        textMuted = TextMuted
    )
}

private val AngkorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AngkorClientTheme(
    themeMode: LauncherThemeMode = LauncherThemeMode.BLUE,
    content: @Composable () -> Unit
) {
    val extended = when (themeMode) {
        LauncherThemeMode.BLUE -> AngkorExtendedColors(
            bgPrimary = AngkorBgPrimary,
            bgSecondary = AngkorBgSecondary,
            glassSurface = AngkorSurfaceGlass,
            elevatedSurface = AngkorSurfaceElevated,
            neonAccent = AngkorNeonBlue,
            primaryGlow = AngkorPrimaryBlue,
            borderGlow = Color(0x6600BFFF),
            borderSubtle = Color(0x2E38BDF8),
            textMuted = TextMuted
        )
        LauncherThemeMode.BLACK -> AngkorExtendedColors(
            bgPrimary = ObsidianBgPrimary,
            bgSecondary = ObsidianBgSecondary,
            glassSurface = ObsidianSurfaceGlass,
            elevatedSurface = ObsidianSurfaceElevated,
            neonAccent = ObsidianAccent,
            primaryGlow = ObsidianPrimary,
            borderGlow = Color(0x552B8AFF),
            borderSubtle = Color(0x22FFFFFF),
            textMuted = Color(0xFF7B859A)
        )
        LauncherThemeMode.NEON -> AngkorExtendedColors(
            bgPrimary = NeonBgPrimary,
            bgSecondary = NeonBgSecondary,
            glassSurface = NeonSurfaceGlass,
            elevatedSurface = NeonSurfaceElevated,
            neonAccent = NeonPrimary,
            primaryGlow = NeonSecondary,
            borderGlow = Color(0x9900E5FF),
            borderSubtle = Color(0x4400E5FF),
            textMuted = Color(0xFF6EA3C9)
        )
    }

    val colorScheme = darkColorScheme(
        primary = extended.primaryGlow,
        onPrimary = Color.White,
        primaryContainer = extended.elevatedSurface,
        onPrimaryContainer = extended.neonAccent,
        secondary = extended.neonAccent,
        onSecondary = Color(0xFF020812),
        secondaryContainer = extended.bgSecondary,
        onSecondaryContainer = TextPrimary,
        tertiary = StatusSuccess,
        onTertiary = Color(0xFF02110C),
        background = extended.bgPrimary,
        onBackground = TextPrimary,
        surface = extended.bgSecondary,
        onSurface = TextPrimary,
        surfaceVariant = extended.elevatedSurface,
        onSurfaceVariant = TextSecondary,
        outline = extended.borderSubtle,
        outlineVariant = Color(0x1FFFFFFF),
        error = StatusDanger,
        onError = Color.White
    )

    CompositionLocalProvider(LocalAngkorColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AngkorTypography,
            shapes = AngkorShapes,
            content = content
        )
    }
}

object AngkorTheme {
    val colors: AngkorExtendedColors
        @Composable get() = LocalAngkorColors.current
}
