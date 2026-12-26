package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.game.logic.GameManager
import com.example.game.logic.WorkerAI
import com.example.game.model.ActivePanel
import com.example.game.model.WorkerRoleMode
import com.example.game.model.WorkerState
import com.example.game.model.WorkerStyle
import com.example.game.ui.FarmPanelOverlay
import com.example.game.ui.HudOverlay
import com.example.ui.theme.HDPixelFarmTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w720dp-h320dp-land-xhdpi")
class WorkerHireAndRoadsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun crewPanel_hireWorkers_andDuplicateIdsOrNaN_neverCrash() {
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

        // Open Crew panel and click hire button for each worker style
        composeRule.onNodeWithTag("nav_workers").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hire_girl").performClick()
        composeRule.waitForIdle()
        assertEquals(1, gm.uiState.value.workers.size)

        // Toggle zone, role, and auto settings without crashing
        val firstWorkerId = gm.uiState.value.workers.first().id
        composeRule.onNodeWithTag("worker_zone_$firstWorkerId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("worker_role_$firstWorkerId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_auto_replant").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_auto_buy").performClick()
        composeRule.waitForIdle()

        // Test calling hireWorker across all styles (including low-funds gating)
        com.example.game.model.WorkerStyle.entries.forEach { style ->
            gm.hireWorker(style)
        }
        composeRule.waitForIdle()
        val ids = gm.uiState.value.workers.map { it.id }
        assertEquals("All worker IDs must stay unique", ids.size, ids.toSet().size)

        // Advance simulation and verify worker walks neatly down its assigned Village-to-Field road
        repeat(20) { gm.stepFrame(0.05f) }
        val w = gm.uiState.value.workers.first()
        val expectedRoad = WorkerAI.dropOffDepotForWorker(w.id, com.example.game.model.LandZone.STARTER).roadX
        assertTrue("Worker X (${w.x}) should remain finite", w.x.isFinite())
        assertTrue("Worker Y (${w.y}) should remain finite", w.y.isFinite())
        assertTrue("Worker should travel along its assigned road ($expectedRoad), got x=${w.x}", abs(w.x - expectedRoad) < 160f)

        composeRule.onNodeWithTag("close_panel_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun crewPanel_handlesDuplicateWorkerIdsAndNaNCoords_safely() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val gm = GameManager(app)
        val badWorkers = listOf(
            WorkerState(1, "Mina", WorkerStyle.GIRL, Float.NaN, Float.POSITIVE_INFINITY, roleMode = WorkerRoleMode.ALL),
            WorkerState(1, "Duplicate", WorkerStyle.GREEN, 1180f, 750f, roleMode = WorkerRoleMode.WATER),
        )
        val badState = gm.uiState.value.copy(
            activePanel = ActivePanel.WORKERS,
            workers = badWorkers,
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

        // Confirm WorkerAI.createWorker spreads spawns across all 3 Village depots (Barn, Farmhouse, Shed)
        val barnWorker = WorkerAI.createWorker(3, WorkerStyle.BLUE, 0)
        assertEquals(WorkerAI.WEST_BARN_DEPOT.x - 26f, barnWorker.x, 1f)
        assertEquals(WorkerAI.WEST_BARN_DEPOT.y, barnWorker.y, 1f)

        val homeWorker = WorkerAI.createWorker(1, WorkerStyle.GIRL, 0)
        assertEquals(WorkerAI.CENTER_HOME_DEPOT.x - 26f, homeWorker.x, 1f)
        assertEquals(WorkerAI.CENTER_HOME_DEPOT.y, homeWorker.y, 1f)

        val shedWorker = WorkerAI.createWorker(2, WorkerStyle.GREEN, 0)
        assertEquals(WorkerAI.EAST_SHED_DEPOT.x - 26f, shedWorker.x, 1f)
        assertEquals(WorkerAI.EAST_SHED_DEPOT.y, shedWorker.y, 1f)
    }

    @Test
    fun workersSpreadAcrossThreeRoads_andPassHeadOnWithoutDeadlock() {
        // 1. Verify 6 STARTER workers distribute evenly across all 3 distinct roads (539, 1180, 1469)
        val distinctRoads = (1..6).map { id ->
            WorkerAI.dropOffDepotForWorker(id, com.example.game.model.LandZone.STARTER).roadX
        }.toSet()
        assertEquals(
            setOf(
                WorkerAI.WEST_BARN_DEPOT.roadX,
                WorkerAI.CENTER_HOME_DEPOT.roadX,
                WorkerAI.EAST_SHED_DEPOT.roadX,
            ),
            distinctRoads,
        )

        // 2. Head-on opposing pair on Center Road (id=1 carrying crop north to Home, id=4 heading south to harvest)
        val plot = com.example.game.model.FarmPlot(
            id = 999,
            gridCol = 0,
            gridRow = 0,
            x = 1180f,
            y = 1320f,
            zone = com.example.game.model.LandZone.STARTER,
            cropType = com.example.game.model.CropType.CARROT,
            progress = 1f,
            watered = true,
            stage = com.example.game.model.GrowthStage.MATURE,
        )
        var southBound = WorkerState(
            id = 4,
            name = "Theo",
            style = WorkerStyle.GREEN,
            x = 1180f,
            y = 860f,
            roleMode = WorkerRoleMode.HARVEST,
            task = com.example.game.model.WorkerTaskType.HARVEST,
            targetPlotId = plot.id,
        )
        var northBound = WorkerState(
            id = 1,
            name = "Mina",
            style = WorkerStyle.GIRL,
            x = 1180f,
            y = 1280f,
            roleMode = WorkerRoleMode.ALL,
            task = com.example.game.model.WorkerTaskType.DEPOSIT_STORAGE,
            carriedCrop = com.example.game.model.CropType.CARROT,
        )

        val zones = setOf(com.example.game.model.LandZone.STARTER)
        var deposited = false
        var passedEachOther = false
        var maxSouthY = southBound.y
        var minNorthY = northBound.y
        var maxLaneGapWhenNear = 0f

        repeat(100) {
            val all = listOf(southBound, northBound)
            val resS = WorkerAI.updateWorker(
                worker = southBound,
                allWorkers = all,
                plots = listOf(plot),
                unlockedZones = zones,
                assignedHomeZone = com.example.game.model.LandZone.STARTER,
                activeZoneCounts = mutableMapOf(),
                seedInventory = emptyMap(),
                preferredSeed = com.example.game.model.CropType.CARROT,
                reservedPlotIds = mutableSetOf(),
                deltaSec = 0.08f,
                speedBonus = 1f,
            )
            val resN = WorkerAI.updateWorker(
                worker = northBound,
                allWorkers = all,
                plots = listOf(plot),
                unlockedZones = zones,
                assignedHomeZone = com.example.game.model.LandZone.STARTER,
                activeZoneCounts = mutableMapOf(),
                seedInventory = emptyMap(),
                preferredSeed = com.example.game.model.CropType.CARROT,
                reservedPlotIds = mutableSetOf(plot.id),
                deltaSec = 0.08f,
                speedBonus = 1f,
            )
            southBound = resS.worker
            northBound = resN.worker
            if (southBound.y > maxSouthY) maxSouthY = southBound.y
            if (northBound.y < minNorthY) minNorthY = northBound.y
            if (abs(southBound.y - northBound.y) < 35f) {
                val gap = abs(southBound.x - northBound.x)
                if (gap > maxLaneGapWhenNear) maxLaneGapWhenNear = gap
            }
            if (resN.depositedCrop != null) deposited = true
            if (southBound.y > northBound.y) passedEachOther = true
        }

        assertTrue("Opposing workers must smoothly pass each other without deadlocking", passedEachOther)
        assertTrue("Opposing workers must separate laterally into two lanes (gap=$maxLaneGapWhenNear)", maxLaneGapWhenNear >= 18f)
        assertTrue("South-bound worker must reach plot south (maxSouthY=$maxSouthY)", maxSouthY > 1250f)
        assertTrue("North-bound worker must deposit crop at Home Depot (deposited=$deposited, minNorthY=$minNorthY)", deposited || minNorthY < 800f)
    }

    @Test
    fun workersAt3xSpeed_doNotJitterOrFlipFacingErratically() {
        val zones = setOf(com.example.game.model.LandZone.STARTER)
        val plot = com.example.game.model.FarmPlot(
            id = 501,
            gridCol = 0,
            gridRow = 0,
            x = 1180f,
            y = 1350f,
            zone = com.example.game.model.LandZone.STARTER,
            cropType = com.example.game.model.CropType.CARROT,
            progress = 1f,
            watered = true,
            stage = com.example.game.model.GrowthStage.MATURE,
        )

        // Two workers placed near the Village Gate & Boulevard transition (x=1110..1180, y=1040)
        // heading north to Home Depot at 3x speed (deltaSec=0.16f, speedBonus=1.35f)
        var w1 = WorkerState(
            id = 1,
            name = "Mina",
            style = WorkerStyle.GIRL,
            x = 1110f,
            y = 1045f,
            facingRight = true,
            task = com.example.game.model.WorkerTaskType.DEPOSIT_STORAGE,
            carriedCrop = com.example.game.model.CropType.CARROT,
        )
        var w2 = WorkerState(
            id = 4,
            name = "Theo",
            style = WorkerStyle.GREEN,
            x = 1126f,
            y = 1052f,
            facingRight = true,
            task = com.example.game.model.WorkerTaskType.DEPOSIT_STORAGE,
            carriedCrop = com.example.game.model.CropType.CARROT,
        )

        var w1FacingFlips = 0
        var w2FacingFlips = 0
        var w1BackwardSteps = 0
        var prevW1Y = w1.y
        var prevW1Facing = w1.facingRight
        var prevW2Facing = w2.facingRight
        var deposited = false

        for (step in 0 until 40) {
            val all = listOf(w1, w2)
            val r1 = WorkerAI.updateWorker(
                worker = w1,
                allWorkers = all,
                plots = listOf(plot),
                unlockedZones = zones,
                assignedHomeZone = com.example.game.model.LandZone.STARTER,
                activeZoneCounts = mutableMapOf(),
                seedInventory = emptyMap(),
                preferredSeed = com.example.game.model.CropType.CARROT,
                reservedPlotIds = mutableSetOf(),
                deltaSec = 0.16f,
                speedBonus = 1.35f,
            )
            val r2 = WorkerAI.updateWorker(
                worker = w2,
                allWorkers = all,
                plots = listOf(plot),
                unlockedZones = zones,
                assignedHomeZone = com.example.game.model.LandZone.STARTER,
                activeZoneCounts = mutableMapOf(),
                seedInventory = emptyMap(),
                preferredSeed = com.example.game.model.CropType.CARROT,
                reservedPlotIds = mutableSetOf(),
                deltaSec = 0.16f,
                speedBonus = 1.35f,
            )
            w1 = r1.worker
            w2 = r2.worker
            if (r1.depositedCrop != null || r2.depositedCrop != null) {
                deposited = true
                break
            }

            if (w1.facingRight != prevW1Facing) w1FacingFlips++
            if (w2.facingRight != prevW2Facing) w2FacingFlips++
            if (w1.y > prevW1Y + 2f) w1BackwardSteps++
            prevW1Y = w1.y
            prevW1Facing = w1.facingRight
            prevW2Facing = w2.facingRight
        }

        assertTrue("Worker should reach Home Depot and deposit crop cleanly", deposited)
        assertTrue("Worker 1 must not rapidly flip facing direction (flips=$w1FacingFlips)", w1FacingFlips <= 1)
        assertTrue("Worker 2 must not rapidly flip facing direction (flips=$w2FacingFlips)", w2FacingFlips <= 1)
        assertEquals("Worker 1 must never bounce southward while entering Village gate", 0, w1BackwardSteps)
        assertTrue("Walk animation timer must be capped at 3x speed (got ${w1.animTimer})", w1.animTimer <= 2.0f)
    }

    @Test
    fun oneWorkerPerZoneCap_andLaserStraightRoadTravel() {
        val oneZone = setOf(com.example.game.model.LandZone.STARTER)
        val allZones = com.example.game.model.LandZone.entries.toSet()
        assertEquals(3, WorkerAI.maxWorkersFor(oneZone))
        assertEquals(10, WorkerAI.maxWorkersFor(allZones))
        assertEquals(1, WorkerAI.MAX_WORKERS_PER_ZONE_SOFT)

        // Trim an oversized 14-worker save cleanly to 1 per unlocked zone + 1 Cow + 1 Chicken
        val oversized = (1..14).map { id ->
            val role = when (id) {
                12, 13 -> WorkerRoleMode.COW_CARE
                14 -> WorkerRoleMode.CHICKEN_CARE
                else -> WorkerRoleMode.ALL
            }
            WorkerAI.createWorker(id, WorkerStyle.GREEN, id, roleMode = role)
        }
        val (keptOne, removedOne) = WorkerAI.trimToOnePerZone(oversized, oneZone)
        assertEquals(3, keptOne.size)
        assertEquals(11, removedOne.size)
        assertEquals(1, keptOne.count { it.roleMode == WorkerRoleMode.COW_CARE })
        assertEquals(1, keptOne.count { it.roleMode == WorkerRoleMode.CHICKEN_CARE })
        assertEquals(1, keptOne.count { !it.roleMode.isLivestockRole })

        val (keptAll, removedAll) = WorkerAI.trimToOnePerZone(oversized, allZones)
        assertEquals(10, keptAll.size)
        assertEquals(4, removedAll.size)
        assertEquals(8, keptAll.count { !it.roleMode.isLivestockRole })

        // Verify laser-straight road rail travel: south-bound worker on Center Road locks to x = 1169f with ZERO sway
        val plot = com.example.game.model.FarmPlot(
            id = 777,
            gridCol = 0,
            gridRow = 0,
            x = 1169f,
            y = 1340f,
            zone = com.example.game.model.LandZone.STARTER,
            cropType = com.example.game.model.CropType.CARROT,
            progress = 1f,
            watered = true,
            stage = com.example.game.model.GrowthStage.MATURE,
        )
        var walker = WorkerState(
            id = 1,
            name = "Mina",
            style = WorkerStyle.GIRL,
            x = 1169f,
            y = 780f,
            task = com.example.game.model.WorkerTaskType.HARVEST,
            targetPlotId = plot.id,
        )
        repeat(20) {
            val res = WorkerAI.updateWorker(
                worker = walker,
                allWorkers = listOf(walker),
                plots = listOf(plot),
                unlockedZones = oneZone,
                assignedHomeZone = com.example.game.model.LandZone.STARTER,
                activeZoneCounts = mutableMapOf(),
                seedInventory = emptyMap(),
                preferredSeed = com.example.game.model.CropType.CARROT,
                reservedPlotIds = mutableSetOf(),
                deltaSec = 0.08f,
                speedBonus = 1f,
            )
            walker = res.worker
            assertEquals("Worker on road must walk laser-straight with zero lateral sway", 1169f, walker.x, 0.01f)
        }
    }

    @Test
    fun livestockWorkerLocksTarget_andWorkerSpritesDoNotFlashMismatchedOutfits() {
        // GREEN, BLUE, STRAW must never strobe between mismatched outfits/hats while walking
        assertEquals(listOf(WorkerStyle.GREEN.idleSprite), WorkerStyle.GREEN.walkSprites)
        assertEquals(listOf(WorkerStyle.BLUE.idleSprite), WorkerStyle.BLUE.walkSprites)
        assertEquals(listOf(WorkerStyle.STRAW.idleSprite), WorkerStyle.STRAW.walkSprites)
        assertEquals(WorkerStyle.GREEN.idleSprite, WorkerStyle.GREEN.waterSprite)
        assertEquals(WorkerStyle.GREEN.idleSprite, WorkerStyle.GREEN.harvestSprite)
        assertEquals(WorkerStyle.GREEN.idleSprite, WorkerStyle.GREEN.carrySprite)

        // Two ready cows on opposite sides of the Cow Farm worker
        val cowA = com.example.game.model.LivestockEntity(
            id = 10,
            kind = com.example.game.model.LivestockKind.COW,
            name = "Bessie",
            x = 2420f,
            y = 760f,
            homeX = 2420f,
            homeY = 760f,
            targetX = 2420f,
            targetY = 760f,
            hunger = 0.9f,
            productProgress = 1f,
        )
        val cowBCloser = com.example.game.model.LivestockEntity(
            id = 11,
            kind = com.example.game.model.LivestockKind.COW,
            name = "Daisy",
            x = 2560f,
            y = 760f,
            homeX = 2560f,
            homeY = 760f,
            targetX = 2560f,
            targetY = 760f,
            hunger = 0.9f,
            productProgress = 1f,
        )
        // Worker is already locked onto cowA (id=10), even though cowB (id=11) is closer!
        val worker = WorkerState(
            id = 5,
            name = "Otis",
            style = WorkerStyle.BLUE,
            x = 2520f,
            y = 760f,
            roleMode = WorkerRoleMode.COW_CARE,
            task = com.example.game.model.WorkerTaskType.COLLECT_MILK,
            targetPlotId = cowA.id,
            facingRight = false,
        )
        val res = WorkerAI.updateLivestockWorker(
            worker = worker,
            allWorkers = listOf(worker),
            livestock = listOf(cowA, cowBCloser),
            feedInventory = mapOf(com.example.game.model.AnimalFeed.HAY to 10),
            cowTroughFood = 90f,
            chickenTroughFood = 90f,
            reservedLivestockIds = mutableSetOf(),
            deltaSec = 0.08f,
            speedBonus = 1f,
        )
        assertEquals("Livestock worker must keep its locked target instead of ping-ponging", cowA.id, res.worker.targetPlotId)
        assertTrue("Worker must keep moving smoothly west toward locked cowA", res.worker.x < worker.x)
    }
}
