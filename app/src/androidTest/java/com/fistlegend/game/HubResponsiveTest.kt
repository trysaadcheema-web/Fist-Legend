package com.fistlegend.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fistlegend.game.data.save.PlayerSave
import com.fistlegend.game.game.engine.Screen
import com.fistlegend.game.ui.screens.GameHubScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HubResponsiveTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compactLandscapeAtLargeTextScaleRendersHub() {
        renderHub(width = 800, height = 360, fontScale = 1.3f)
        compose.onNodeWithText("FIST LEGEND").assertExists()
        compose.onNodeWithText("TEAM FIGHT").assertExists()
    }

    @Test fun tabletLandscapeRendersHub() {
        renderHub(width = 1280, height = 800, fontScale = 1f)
        compose.onNodeWithText("FIST LEGEND").assertExists()
        compose.onNodeWithText("CLAIM DAILY REWARD").assertExists()
    }

    private fun renderHub(width: Int, height: Int, fontScale: Float) {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                Box(Modifier.size(width.dp, height.dp)) {
                    GameHubScreen(
                        screen = Screen.HOME,
                        player = PlayerSave(created = true),
                        matchHistory = emptyList(),
                        onBack = {},
                        onNavigate = {},
                        onSave = {},
                        onStory = {},
                        onQuickFight = {},
                        onTeamFight = {},
                        onBeginStory = {},
                        storyIndex = 0
                    )
                }
            }
        }
    }
}
