package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.game.logic.GameManager
import com.example.game.model.CropType
import com.example.game.model.DecorCatalog
import com.example.game.model.PlotBrush
import com.example.game.ui.FarmPanelOverlay
import com.example.game.ui.HudOverlay
import com.example.ui.theme.HDPixelFarmTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w780dp-h360dp-land-xhdpi")
class FarmBuilderAndHudTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildPanel_customPlots_buildings_andRemoveRefundWorkCleanly() {
        assertEquals(20, CropType.entries.size)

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

        // Open Build & Decorate panel and verify tabs
        composeRule.onNodeWithTag("nav_decor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("build_tab_plot").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("place_plot_2x2").performClick()
        composeRule.waitForIdle()

        assertEquals(PlotBrush.BED_2X2, gm.uiState.value.pendingPlotBrush)

        // Place 2x2 plots on wide open grass in SW meadow below Far East Field
        val beforePlots = gm.uiState.value.plots.size
        gm.onWorldTap(1690f, 2120f)
        composeRule.waitForIdle()
        assertTrue("Expected custom plots to be added", gm.uiState.value.plots.size > beforePlots)
        val addedPlot = gm.uiState.value.plots.last()
        assertTrue(addedPlot.isCustom)

        // Verify clean 4-district organization (zero scattered items across zones!)
        val basePlots = gm.uiState.value.plots.filterNot { it.isCustom }
        assertTrue("All 108 base plots should be in SW Crop Fields district", basePlots.all { it.x < 1940f && it.y > 1180f })
        val villageBuildings = listOf("barn", "silo", "market_stall", "well", "farmhouse", "shed", "greenhouse", "windmill")
        villageBuildings.forEach { id ->
            val p = gm.uiState.value.props.first { it.id == id }
            assertTrue("Village building $id should be in NW district", p.x < 1940f && p.y < 1020f)
        }
        val cowFarm = gm.uiState.value.props.first { it.id == "cow_barn" }
        val coop = gm.uiState.value.props.first { it.id == "chicken_coop" }
        assertTrue("Cow Barn & Chicken Coop should be together in NE district", cowFarm.x > 2100f && cowFarm.y < 1020f && coop.x > 2100f && coop.y < 1020f)
        assertTrue("Cow Farm & Chicken Farm pastures must remain separated", com.example.game.logic.FarmManager.COW_PASTURE_MAX_X < com.example.game.logic.FarmManager.CHICKEN_PASTURE_MIN_X)
        val orchardTrees = gm.uiState.value.props.filter { it.id.startsWith("orchard_tree_") }
        assertEquals(12, orchardTrees.size)
        assertTrue("All orchard trees should be in SE Park district", orchardTrees.all { it.x > 2100f && it.y > 1180f })

        // Cancel placement banner via HUD button
        composeRule.onNodeWithTag("cancel_decor_button").performClick()
        composeRule.waitForIdle()
        assertNull(gm.uiState.value.pendingPlotBrush)

        // Switch to Houses & Barns tab: Farmhouse (650g) is safely blocked when funds are low (170g left)
        composeRule.onNodeWithTag("nav_decor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("build_tab_building").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("place_house_extra").performClick()
        composeRule.waitForIdle()
        assertNull(gm.uiState.value.pendingDecor)

        // Switch to Decor & Fences tab and place affordable new Veggie Trellis (70g)
        composeRule.onNodeWithTag("build_tab_decor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("place_veggie_trellis").performClick()
        composeRule.waitForIdle()
        assertEquals(DecorCatalog.VEGGIE_TRELLIS, gm.uiState.value.pendingDecor)

        val beforeDecor = gm.uiState.value.placedDecor.size
        gm.onWorldTap(2600f, 1900f)
        composeRule.waitForIdle()
        assertEquals(beforeDecor + 1, gm.uiState.value.placedDecor.size)

        // Toggle Remove (50%) mode via Build panel
        composeRule.onNodeWithTag("nav_decor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("build_tab_decor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_remove_mode").performClick()
        composeRule.waitForIdle()
        assertTrue(gm.uiState.value.removeModeEnabled)

        val moneyBeforeRefund = gm.uiState.value.money
        gm.onWorldTap(2600f, 1900f)
        composeRule.waitForIdle()
        assertEquals(beforeDecor, gm.uiState.value.placedDecor.size)
        assertEquals(moneyBeforeRefund + 35, gm.uiState.value.money)

        // Also remove a custom plot (+12g refund)
        val plotsBefore = gm.uiState.value.plots.size
        val moneyBeforePlotRefund = gm.uiState.value.money
        gm.onWorldTap(addedPlot.x, addedPlot.y)
        composeRule.waitForIdle()
        assertEquals(plotsBefore - 1, gm.uiState.value.plots.size)
        assertEquals(moneyBeforePlotRefund + 12, gm.uiState.value.money)

        // Remove banner Done button turns off removeModeEnabled
        composeRule.onNodeWithTag("cancel_decor_button").performClick()
        composeRule.waitForIdle()
        assertFalse(gm.uiState.value.removeModeEnabled)

        // Open Shop panel with all 20 crops without crashing
        composeRule.onNodeWithTag("nav_shop").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_panel_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun topHudNavChips_doNotOverlapRightControls() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val gm = GameManager(app)
        composeRule.setContent {
            HDPixelFarmTheme {
                val state by gm.uiState.collectAsState()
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
            }
        }
        composeRule.waitForIdle()

        val pauseBounds = composeRule.onNodeWithTag("pause_button").getUnclippedBoundsInRoot()
        listOf("nav_shop", "nav_workers", "nav_livestock", "nav_market", "nav_orders", "nav_decor", "nav_upgrades")
            .forEach { tag ->
                val bounds = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                assertNotNull(bounds)
                assertTrue(
                    "Chip $tag right (${bounds.right}) should stay strictly left of pause_button (${pauseBounds.left})",
                    bounds.right <= pauseBounds.left,
                )
            }
    }
}
