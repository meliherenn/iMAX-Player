package com.imax.player.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

internal const val A2_TV_REFERENCE_WIDTH_PX = 1920f

/**
 * The approved TV boards are authored on a 1920 px-wide canvas. Android TV commonly reports a
 * 960 dp-wide logical viewport at 2x density, so applying the Figma numbers as ordinary dp values
 * doubles every rail, card and type size. Normalize the TV composition to the reference canvas
 * while still scaling proportionally on 720p and 4K displays.
 */
internal fun a2TvDesignDensity(
    systemScreenWidthDp: Int,
    systemDensity: Float
): Float = ((systemScreenWidthDp * systemDensity) / A2_TV_REFERENCE_WIDTH_PX)
    .coerceIn(0.5f, 4f)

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
