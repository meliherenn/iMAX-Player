package com.imax.player.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

internal const val A2_TV_COMFORTABLE_WIDTH_UNITS = 1536f

/**
 * TV manufacturers expose inconsistent logical densities. Mapping the approved 1920 px boards
 * one-to-one made 96 dp navigation and 56 dp focus targets only 96/56 physical pixels on common
 * 1080p televisions, which is too small at viewing distance. Use a 1536-unit comfortable viewport:
 * 1080p renders at 1.25x, while 720p and 4K remain proportional and readable.
 */
internal fun a2TvDesignDensity(
    systemScreenWidthDp: Int,
    systemDensity: Float
): Float = ((systemScreenWidthDp * systemDensity) / A2_TV_COMFORTABLE_WIDTH_UNITS)
    .coerceIn(0.75f, 4f)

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
    val systemDensity = LocalDensity.current
    val platformTheme = remember(isTv, config.smallestScreenWidthDp) {
        when {
            isTv -> TvDimens to TvImaxTypography
            config.smallestScreenWidthDp >= 600 -> TabletDimens to TabletImaxTypography
            else -> MobileDimens to MobileImaxTypography
        }
    }
    val contentDensity = remember(
        isTv,
        config.screenWidthDp,
        systemDensity.density,
        systemDensity.fontScale
    ) {
        if (isTv) {
            Density(
                density = a2TvDesignDensity(
                    systemScreenWidthDp = config.screenWidthDp,
                    systemDensity = systemDensity.density
                ),
                fontScale = systemDensity.fontScale
            )
        } else {
            systemDensity
        }
    }

    CompositionLocalProvider(
        LocalImaxDimens provides platformTheme.first,
        LocalDensity provides contentDensity
    ) {
        MaterialTheme(
            colorScheme = ImaxDarkColorScheme,
            typography = platformTheme.second,
            shapes = ImaxShapes,
            content = content
        )
    }
}
