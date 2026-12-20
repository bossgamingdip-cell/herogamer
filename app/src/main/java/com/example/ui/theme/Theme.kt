package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DragonDarkColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = OnGold,
    primaryContainer = DeepGoldContainer,
    onPrimaryContainer = BrightGold,
    secondary = LuminousEmerald,
    onSecondary = OnEmerald,
    secondaryContainer = DeepEmeraldContainer,
    onSecondaryContainer = LuminousEmerald,
    tertiary = JackpotAmber,
    onTertiary = OnGold,
    background = ObsidianEmerald,
    onBackground = RoyalIvory,
    surface = DeepJadeSurface,
    onSurface = RoyalIvory,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = MutedJade,
    surfaceContainerHigh = EmeraldCardElevated,
    outline = EmeraldBorder,
    error = ErrorCrimson,
    onError = OnGold
)

val DragonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DragonSignalTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DragonDarkColorScheme,
        typography = DragonTypography,
        shapes = DragonShapes,
        content = content
    )
}
