package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NegmDarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonSurface,
    onPrimaryContainer = CrimsonBright,
    secondary = ElevatedGraphite,
    onSecondary = PureWhite,
    secondaryContainer = DarkGraphite,
    onSecondaryContainer = MutedSilver,
    tertiary = CyanTech,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DeepCarbon,
    onSurface = PureWhite,
    surfaceVariant = DarkGraphite,
    onSurfaceVariant = MutedSilver,
    surfaceContainer = DarkGraphite,
    surfaceContainerHigh = ElevatedGraphite,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = CrimsonBright,
    onError = ObsidianBlack
)

val NegmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NegmTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NegmDarkColorScheme,
        typography = NegmTypography,
        shapes = NegmShapes,
        content = content
    )
}
