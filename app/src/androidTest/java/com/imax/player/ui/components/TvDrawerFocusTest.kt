package com.imax.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import com.imax.player.core.designsystem.theme.ImaxTheme
import com.imax.player.ui.navigation.Routes
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class TvDrawerFocusTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rightDpadMovesFromDrawerToContentWithoutEscapingTheActivity() {
        composeRule.setContent {
            ImaxTheme(isTv = true) {
                TvDrawerLayout(
                    isExpanded = true,
                    selectedRoute = Routes.HOME,
                    onToggle = {},
                    onNavigate = {}
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .focusable()
                            .testTag("tv_drawer_content_target")
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tv_drawer_item_${Routes.HOME}").assertIsFocused()

        composeRule.onNodeWithTag("tv_drawer_item_${Routes.HOME}").performKeyInput {
            keyDown(Key.DirectionRight)
        }

        composeRule.onNodeWithTag("tv_drawer_content_target").assertIsFocused()
    }
}
