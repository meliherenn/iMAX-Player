package com.imax.player.ui.tv

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TvPlayerFocusSafetyTest {

    @Test
    fun `hidden vod direction is owned by seek without opening overlay navigation`() {
        assertThat(
            tvPlayerHiddenDirectionalAction(
                isLivePlayback = false,
                isSeekable = true,
                direction = TvPlayerPanelDirection.LEFT
            )
        ).isEqualTo(TvPlayerHiddenDirectionalAction.SEEK_BACKWARD)
        assertThat(
            tvPlayerHiddenDirectionalAction(
                isLivePlayback = false,
                isSeekable = true,
                direction = TvPlayerPanelDirection.RIGHT
            )
        ).isEqualTo(TvPlayerHiddenDirectionalAction.SEEK_FORWARD)
    }

    @Test
    fun `hidden live directions preserve channel and epg navigation`() {
        assertThat(
            tvPlayerHiddenDirectionalAction(
                isLivePlayback = true,
                isSeekable = false,
                direction = TvPlayerPanelDirection.LEFT
            )
        ).isEqualTo(TvPlayerHiddenDirectionalAction.OPEN_CHANNELS)
        assertThat(
            tvPlayerHiddenDirectionalAction(
                isLivePlayback = true,
                isSeekable = false,
                direction = TvPlayerPanelDirection.RIGHT
            )
        ).isEqualTo(TvPlayerHiddenDirectionalAction.OPEN_EPG)
    }

    @Test
    fun `hidden non seekable vod consumes direction without a seek action`() {
        assertThat(
            tvPlayerHiddenDirectionalAction(
                isLivePlayback = false,
                isSeekable = false,
                direction = TvPlayerPanelDirection.RIGHT
            )
        ).isEqualTo(TvPlayerHiddenDirectionalAction.NONE)
    }

    @Test
    fun `tv seek step label rounds partial seconds up`() {
        assertThat(tvSeekStepSeconds(10_000L)).isEqualTo(10L)
        assertThat(tvSeekStepSeconds(10_001L)).isEqualTo(11L)
        assertThat(tvSeekStepSeconds(0L)).isEqualTo(1L)
    }

    @Test
    fun `right from the live categories panel is always owned by the panel transition`() {
        assertThat(
            tvPlayerPanelDirectionalAction(
                isLivePlayback = true,
                activePanel = TvPlayerPanel.CATEGORIES,
                direction = TvPlayerPanelDirection.RIGHT
            )
        ).isEqualTo(TvPlayerPanelDirectionalAction.OPEN_CHANNELS)
    }

    @Test
    fun `panel direction only switches between live channel and category panels`() {
        assertThat(
            tvPlayerPanelDirectionalAction(
                isLivePlayback = true,
                activePanel = TvPlayerPanel.CHANNELS,
                direction = TvPlayerPanelDirection.LEFT
            )
        ).isEqualTo(TvPlayerPanelDirectionalAction.OPEN_CATEGORIES)

        assertThat(
            tvPlayerPanelDirectionalAction(
                isLivePlayback = false,
                activePanel = TvPlayerPanel.CATEGORIES,
                direction = TvPlayerPanelDirection.RIGHT
            )
        ).isEqualTo(TvPlayerPanelDirectionalAction.NONE)
    }

    @Test
    fun `panel keys remain unique when provider metadata repeats labels`() {
        assertThat(tvStablePlayerPanelKeys(listOf("audio:1", "audio:1", "", "")))
            .containsExactly("audio:1#0", "audio:1#1", "option:2#0", "option:3#0")
            .inOrder()
    }

    @Test
    fun `track panel initially focuses selected enabled option`() {
        assertThat(
            tvInitialPlayerPanelFocusIndex(
                selected = listOf(false, true, false),
                enabled = listOf(true, true, true)
            )
        ).isEqualTo(1)
    }

    @Test
    fun `track panel focuses first enabled option when selection is absent`() {
        assertThat(
            tvInitialPlayerPanelFocusIndex(
                selected = listOf(false, false, false),
                enabled = listOf(false, true, true)
            )
        ).isEqualTo(1)
    }

    @Test
    fun `track panel can recover focus after async list replaces empty state`() {
        val beforeTracks = tvInitialPlayerPanelFocusIndex(
            selected = listOf(false),
            enabled = listOf(false)
        )
        val afterTracks = tvInitialPlayerPanelFocusIndex(
            selected = listOf(false, true),
            enabled = listOf(true, true)
        )

        assertThat(beforeTracks).isNull()
        assertThat(afterTracks).isEqualTo(1)
    }
}
