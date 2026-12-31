package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BloxdDarkColorScheme = darkColorScheme(
    primary = VoxelEmerald,
    onPrimary = Color(0xFF041C14),
    primaryContainer = VoxelEmeraldContainer,
    onPrimaryContainer = VoxelEmeraldBright,
    secondary = VoxelCyan,
    onSecondary = Color(0xFF042029),
    secondaryContainer = VoxelCyanContainer,
    onSecondaryContainer = VoxelCyan,
    tertiary = AmberWarn,
    onTertiary = Color(0xFF241600),
    tertiaryContainer = AmberWarnContainer,
    onTertiaryContainer = AmberWarn,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = SlateSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurfaceLow,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SlateSurfaceHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = CoralError,
    onError = Color(0xFF2B0710),
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError
)

private val BloxdShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun BloxdCoderTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BloxdDarkColorScheme,
        typography = Typography,
        shapes = BloxdShapes,
        content = content
    )
}
