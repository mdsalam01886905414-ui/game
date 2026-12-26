package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.game.logic.GameManager
import com.example.game.model.ActivePanel
import com.example.game.model.LivestockEntity
import com.example.game.model.LivestockKind
import com.example.game.ui.FarmPanelOverlay
import com.example.game.ui.HudOverlay
import com.example.ui.theme.HDPixelFarmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w720dp-h320dp-land-xhdpi")
class LivestockCrashTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clickAnimalsButton_andCorruptedLivestockState_doesNotCrash() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val gm = GameManager(app)
        composeRule.setContent {
            HDPixelFarmTheme {
                val state by gm.uiState.collectAsState()
                Box(modifier = Modifier.fillMaxSize()) {
                    HudOverlay(
                        state = state,
                        sprites = gm.sprites,
                        onOpenPanel = gm::openPanel,
                        onSelectTool = gm::selectTool,
                        onSelectSeed = gm::selectSeed,
                        onTogglePause = gm::togglePause,
                        onSetSpeed = gm::setSpeed,
                        onZoom = gm::zoomCamera,
                        onRecenter = gm::recenterCamera,
                        onMove = gm::setMoveInput,
                        onQuickAction = gm::interactNearestPlot,
                        onCancelDecor = gm::cancelPlacingDecor,
                    )
                    FarmPanelOverlay(
                        state = state,
                        sprites = gm.sprites,
                        gameManager = gm,
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_livestock").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_chicken_farm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_cow_farm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("refill_trough_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("buy_cow").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_panel_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun livestockPanel_handlesDuplicateIdsAndNaNValues_safely() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val gm = GameManager(app)
        val badAnimals = listOf(
            LivestockEntity(1, LivestockKind.COW, "Daisy", 2560f, 715f, 2560f, 715f, 2560f, 715f, hunger = Float.NaN, productProgress = Float.NaN),
            LivestockEntity(1, LivestockKind.COW, "Clone", 2600f, 725f, 2600f, 725f, 2600f, 725f, hunger = 0.1f, productProgress = 1.0f),
        )
        val badState = gm.uiState.value.copy(
            activePanel = ActivePanel.LIVESTOCK,
            livestock = badAnimals,
            cowTroughFood = Float.NaN,
            chickenTroughFood = Float.POSITIVE_INFINITY,
        )
        composeRule.setContent {
            HDPixelFarmTheme {
                FarmPanelOverlay(
                    state = badState,
                    sprites = gm.sprites,
                    gameManager = gm,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_chicken_farm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_cow_farm").performClick()
        composeRule.waitForIdle()
    }
}
