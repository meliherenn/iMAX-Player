package com.imax.player.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration

private val ImaxDarkColorScheme = darkColorScheme(
    primary = ImaxColors.Primary,
    onPrimary = ImaxColors.TextOnPrimary,
    primaryContainer = ImaxColors.PrimaryPressed,
    onPrimaryContainer = ImaxColors.TextPrimary,
    secondary = ImaxColors.Secondary,
    onSecondary = ImaxColors.TextOnPrimary,
    secondaryContainer = ImaxColors.SurfaceSelected,
    onSecondaryContainer = ImaxColors.TextPrimary,
    tertiary = ImaxColors.Info,
    onTertiary = ImaxColors.Background,
    background = ImaxColors.Background,
    onBackground = ImaxColors.TextPrimary,
    surface = ImaxColors.Surface,
    onSurface = ImaxColors.TextPrimary,
    surfaceVariant = ImaxColors.SurfaceElevated,
    onSurfaceVariant = ImaxColors.TextSecondary,
    error = ImaxColors.Error,
    onError = ImaxColors.TextOnPrimary,
    outline = ImaxColors.CardBorder,
    outlineVariant = ImaxColors.DividerColor,
    scrim = ImaxColors.OverlayDark
)

@Composable
fun ImaxTheme(
    isTv: Boolean = false,
    content: @Composable () -> Unit
) {
    val config = LocalConfiguration.current
    val platformTheme = remember(isTv, config.smallestScreenWidthDp) {
        when {
            isTv -> TvDimens to TvImaxTypography
            config.smallestScreenWidthDp >= 600 -> TabletDimens to TabletImaxTypography
            else -> MobileDimens to MobileImaxTypography
        }
    }

    CompositionLocalProvider(LocalImaxDimens provides platformTheme.first) {
        MaterialTheme(
            colorScheme = ImaxDarkColorScheme,
            typography = platformTheme.second,
            shapes = ImaxShapes,
            content = content
        )
    }
}
