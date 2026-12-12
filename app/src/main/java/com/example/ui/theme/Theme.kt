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

private val RoyalDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepBronzeGold,
    onPrimaryContainer = SoftChampagne,
    secondary = EmeraldAccent,
    onSecondary = IvoryText,
    secondaryContainer = OnyxElevated,
    onSecondaryContainer = BrightGold,
    tertiary = BrightGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = RoyalCharcoal,
    onSurface = IvoryText,
    surfaceVariant = OnyxSurface,
    onSurfaceVariant = MutedSandText,
    outline = RoyalGold,
    outlineVariant = DeepBronzeGold,
    error = ErrorCrimson,
    onError = IvoryText
)

val RoyalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AldeenAlIslamiTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = RoyalDarkColorScheme,
            typography = AppTypography,
            shapes = RoyalShapes,
            content = content
        )
    }
}
