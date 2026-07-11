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
}
