package com.imax.player.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class A2FoundationContractTest {

    @Test
    fun `semantic colors use the exact approved A2 ARGB roles`() {
        val actualArgbByRole = linkedMapOf(
            "Background" to ImaxColors.Background,
            "Surface" to ImaxColors.Surface,
            "SurfaceVariant" to ImaxColors.SurfaceVariant,
            "SurfaceElevated" to ImaxColors.SurfaceElevated,
            "SurfaceFocus" to ImaxColors.SurfaceFocus,
            "SurfaceSelected" to ImaxColors.SurfaceSelected,
            "CardBackground" to ImaxColors.CardBackground,
            "CardBorder" to ImaxColors.CardBorder,
            "Primary" to ImaxColors.Primary,
            "PrimaryPressed" to ImaxColors.PrimaryPressed,
            "PrimaryVariant" to ImaxColors.PrimaryVariant,
            "Secondary" to ImaxColors.Secondary,
            "SecondaryPressed" to ImaxColors.SecondaryPressed,
            "SecondaryVariant" to ImaxColors.SecondaryVariant,
            "GradientStart" to ImaxColors.GradientStart,
            "GradientEnd" to ImaxColors.GradientEnd,
            "Accent" to ImaxColors.Accent,
            "GradientPurple" to ImaxColors.GradientPurple,
            "TextPrimary" to ImaxColors.TextPrimary,
            "TextSecondary" to ImaxColors.TextSecondary,
            "TextTertiary" to ImaxColors.TextTertiary,
            "TextOnPrimary" to ImaxColors.TextOnPrimary,
            "DividerColor" to ImaxColors.DividerColor,
            "Shimmer" to ImaxColors.Shimmer,
            "ShimmerHighlight" to ImaxColors.ShimmerHighlight,
            "Success" to ImaxColors.Success,
            "Warning" to ImaxColors.Warning,
            "Error" to ImaxColors.Error,
            "Info" to ImaxColors.Info,
            "Disabled" to ImaxColors.Disabled,
            "FocusBorder" to ImaxColors.FocusBorder,
            "SelectedBorder" to ImaxColors.SelectedBorder,
            "FocusGlow" to ImaxColors.FocusGlow,
            "GlassBackground" to ImaxColors.GlassBackground,
            "GlassBorder" to ImaxColors.GlassBorder,
            "RatingStarColor" to ImaxColors.RatingStarColor,
            "OverlayDark" to ImaxColors.OverlayDark,
            "OverlayPlayer" to ImaxColors.OverlayPlayer,
            "OverlayGradient" to ImaxColors.OverlayGradient
        ).mapValues { (_, color) -> color.argbHex() }

        assertThat(actualArgbByRole).containsExactlyEntriesIn(
            linkedMapOf(
                "Background" to "FF0A0A0F",
                "Surface" to "FF12121A",
                "SurfaceVariant" to "FF171724",
                "SurfaceElevated" to "FF1E1E30",
                "SurfaceFocus" to "FF24131A",
                "SurfaceSelected" to "FF10264A",
                "CardBackground" to "FF161625",
                "CardBorder" to "FF2A2A3E",
                "Primary" to "FFFF1744",
                "PrimaryPressed" to "FFC41136",
                "PrimaryVariant" to "FFC41136",
                "Secondary" to "FF2979FF",
                "SecondaryPressed" to "FF1D5CCF",
                "SecondaryVariant" to "FF1D5CCF",
                "GradientStart" to "FFFF1744",
                "GradientEnd" to "FF2979FF",
                "Accent" to "FF2979FF",
                "GradientPurple" to "FF2979FF",
                "TextPrimary" to "FFF5F5F5",
                "TextSecondary" to "FFB0B0C0",
                "TextTertiary" to "FF8A8AA0",
                "TextOnPrimary" to "FFFFFFFF",
                "DividerColor" to "FF2A2A3E",
                "Shimmer" to "FF2A2A3E",
                "ShimmerHighlight" to "FF3A3A50",
                "Success" to "FF33D17A",
                "Warning" to "FFFFB020",
                "Error" to "FFFF5252",
                "Info" to "FF40C4FF",
                "Disabled" to "FF545466",
                "FocusBorder" to "FFFF1744",
                "SelectedBorder" to "FF2979FF",
                "FocusGlow" to "24FF1744",
                "GlassBackground" to "1AFFFFFF",
                "GlassBorder" to "33FFFFFF",
                "RatingStarColor" to "FFFFB020",
                "OverlayDark" to "B8000000",
                "OverlayPlayer" to "E0000000",
                "OverlayGradient" to "00000000"
            )
        )
    }

    @Test
    fun `production semantic palette contains no legacy purple value`() {
        val semanticColors = listOf(
            ImaxColors.Background,
            ImaxColors.Surface,
            ImaxColors.SurfaceVariant,
            ImaxColors.SurfaceElevated,
            ImaxColors.SurfaceFocus,
            ImaxColors.SurfaceSelected,
            ImaxColors.CardBackground,
            ImaxColors.CardBorder,
            ImaxColors.Primary,
            ImaxColors.PrimaryPressed,
            ImaxColors.Secondary,
            ImaxColors.SecondaryPressed,
            ImaxColors.TextPrimary,
            ImaxColors.TextSecondary,
            ImaxColors.TextTertiary,
            ImaxColors.TextOnPrimary,
            ImaxColors.ShimmerHighlight,
            ImaxColors.Success,
            ImaxColors.Warning,
            ImaxColors.Error,
            ImaxColors.Info,
            ImaxColors.Disabled,
            ImaxColors.FocusGlow,
            ImaxColors.GlassBackground,
            ImaxColors.GlassBorder,
            ImaxColors.OverlayDark,
            ImaxColors.OverlayPlayer,
            ImaxColors.OverlayGradient
        )

        assertThat(semanticColors.map(Color::toArgb))
            .doesNotContain(0xFF7C4DFF.toInt())
    }

    @Test
    fun `legacy purple-named aliases resolve to selected blue`() {
        assertThat(ImaxColors.Accent).isEqualTo(ImaxColors.Secondary)
        assertThat(ImaxColors.GradientPurple).isEqualTo(ImaxColors.Secondary)
        assertThat(ImaxColors.Accent.toArgb()).isNotEqualTo(0xFF7C4DFF.toInt())
        assertThat(ImaxColors.GradientPurple.toArgb()).isNotEqualTo(0xFF7C4DFF.toInt())
    }

    @Test
    fun `mobile and tablet targets are 48dp while TV targets are 56dp`() {
        assertThat(MobileDimens.buttonHeight).isEqualTo(48.dp)
        assertThat(MobileDimens.touchTargetMin).isEqualTo(48.dp)
        assertThat(TabletDimens.buttonHeight).isEqualTo(48.dp)
        assertThat(TabletDimens.touchTargetMin).isEqualTo(48.dp)
        assertThat(TvDimens.buttonHeight).isEqualTo(56.dp)
        assertThat(TvDimens.touchTargetMin).isEqualTo(56.dp)
    }

    @Test
    fun `TV navigation dimensions match the A2 drawer and category contract`() {
        assertThat(TvDimens.drawerCollapsedWidth).isEqualTo(96.dp)
        assertThat(TvDimens.drawerWidth).isEqualTo(232.dp)
        assertThat(TvDimens.drawerGutter).isEqualTo(24.dp)
        assertThat(TvDimens.categoryPanelWidth).isEqualTo(242.dp)
    }

    @Test
    fun `platform grids use approved column counts`() {
        assertThat(MobileDimens.gridColumns).isEqualTo(2)
        assertThat(TabletDimens.gridColumns).isEqualTo(4)
        assertThat(TvDimens.gridColumns).isEqualTo(5)
    }

    @Test
    fun `platform metadata minimums scale from 12sp through 16sp`() {
        assertThat(MobileDimens.metadataTextSize).isEqualTo(12.sp)
        assertThat(TabletDimens.metadataTextSize).isEqualTo(14.sp)
        assertThat(TvDimens.metadataTextSize).isEqualTo(16.sp)
    }

    @Test
    fun `TV design density keeps the approved canvas proportional across resolutions`() {
        assertThat(a2TvDesignDensity(systemScreenWidthDp = 960, systemDensity = 2f))
            .isEqualTo(1f)
        assertThat(a2TvDesignDensity(systemScreenWidthDp = 960, systemDensity = 4f))
            .isEqualTo(2f)
        assertThat(a2TvDesignDensity(systemScreenWidthDp = 960, systemDensity = 1.5f))
            .isEqualTo(0.75f)
    }

    private fun Color.argbHex(): String =
        toArgb().toUInt().toString(radix = 16).uppercase().padStart(8, '0')
}
