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

private val RoyalEmeraldColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = EmeraldDarkText,
    primaryContainer = DeepBronzeGold,
    onPrimaryContainer = SoftChampagne,
    secondary = EmeraldAccent,
    onSecondary = IvoryText,
    secondaryContainer = EmeraldCardElevated,
    onSecondaryContainer = BrightGold,
    tertiary = BrightGold,
    onTertiary = EmeraldDarkText,
    background = EmeraldDeep,
    onBackground = IvoryText,
    surface = EmeraldVelvet,
    onSurface = IvoryText,
    surfaceVariant = EmeraldSurface,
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
            colorScheme = RoyalEmeraldColorScheme,
            typography = AppTypography,
            shapes = RoyalShapes,
            content = content
        )
    }
}
