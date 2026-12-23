package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MaxoDarkColorScheme = darkColorScheme(
    primary = CrimsonGlow,
    onPrimary = WarmIvory,
    primaryContainer = DeepMerlot,
    onPrimaryContainer = WarmIvory,
    secondary = RoseGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = GarnetSurfaceHigh,
    onSecondaryContainer = RoseGold,
    tertiary = ConnectedEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = WarmIvory,
    surface = VelvetWine,
    onSurface = WarmIvory,
    surfaceVariant = SmokedBurgundy,
    onSurfaceVariant = BlushMuted,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = VelvetWine,
    surfaceContainer = SmokedBurgundy,
    surfaceContainerHigh = GarnetSurface,
    surfaceContainerHighest = GarnetSurfaceHigh,
    outline = WineBorder,
    outlineVariant = WineBorderSoft,
    error = ErrorCoral,
    onError = ObsidianVoid
)

private val MaxoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaxoVpnTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MaxoDarkColorScheme,
            typography = AppTypography,
            shapes = MaxoShapes,
            content = content
        )
    }
}
