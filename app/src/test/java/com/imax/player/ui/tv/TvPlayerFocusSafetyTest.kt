package com.imax.player.ui.tv

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TvPlayerFocusSafetyTest {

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
