package com.example.game.logic

import com.example.game.model.AnimalFeed
import com.example.game.model.CropType
import com.example.game.model.FarmPlot
import com.example.game.model.GrowthStage
import com.example.game.model.LandZone
import com.example.game.model.LivestockEntity
import com.example.game.model.LivestockKind
import com.example.game.model.WorkerRoleMode
import com.example.game.model.WorkerState
import com.example.game.model.WorkerStyle
import com.example.game.model.WorkerTaskType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Autonomous zone-balanced worker AI:
 * - Crop workers distribute evenly across ALL unlocked fields (2–3 per zone before stacking).
 * - Dedicated COW_CARE & CHICKEN_CARE workers stay at their respective farms to refill troughs,
 *   feed hungry animals, and automatically collect Milk & Eggs into storage!
 * - Strictly reserves target plots before the tick loop so two workers NEVER steal or share one plot.
 */
object WorkerAI {
    // 1 crop worker per land zone (8) + 1 Cow Farm + 1 Chicken Farm = 10 max total
    const val MAX_WORKERS = 10
    const val MAX_WORKERS_PER_ZONE_SOFT = 1

    /** Strictly 1 crop worker per unlocked field + 1 Cow Care + 1 Chicken Care. */
    fun maxWorkersFor(unlockedZones: Set<LandZone>): Int =
        (unlockedZones.size.coerceAtLeast(1) + 2).coerceAtMost(MAX_WORKERS)

    private val workerNames = listOf(
        "Mina", "Theo", "Bram", "Clara", "Otis",
        "Nora", "Leo", "Tessa", "Sam", "Iris",
        "Kavi", "Milo", "Rina", "Tariq", "Zara",
        "Lina", "Omar", "Pippa",
    )

    data class DropOffDepot(val x: Float, val y: Float, val roadX: Float, val label: String)

    val WEST_BARN_DEPOT = DropOffDepot(539f, 682f, 539f, "Barn")
    val CENTER_HOME_DEPOT = DropOffDepot(1180f, 745f, 1180f, "Home")
    val EAST_SHED_DEPOT = DropOffDepot(1469f, 682f, 1469f, "Shed")

    /**
     * Spreads crop workers across 3 separate Village buildings & paved roads
     * (West Barn x=539, Center Farmhouse x=1180, East Shed x=1469) so everyone
     * NEVER funnels through one congested lane!
     */
    fun dropOffDepotForWorker(workerId: Int, homeZone: LandZone): DropOffDepot = when (homeZone) {
        LandZone.WEST_TERRACE, LandZone.SOUTH_WEST_GARDEN -> WEST_BARN_DEPOT
        LandZone.NORTH_ORCHARD -> if (workerId % 2 == 0) WEST_BARN_DEPOT else CENTER_HOME_DEPOT
        LandZone.EAST_VINEYARD, LandZone.FAR_EAST_FIELD -> EAST_SHED_DEPOT
        LandZone.SOUTH_EAST_MEADOW -> if (workerId % 2 == 0) EAST_SHED_DEPOT else CENTER_HOME_DEPOT
        LandZone.STARTER, LandZone.SOUTH_RIVER -> when (workerId % 3) {
            0 -> WEST_BARN_DEPOT
            1 -> CENTER_HOME_DEPOT
            else -> EAST_SHED_DEPOT
        }
    }

    fun createWorker(
        id: Int,
        style: WorkerStyle,
        index: Int,
        roleMode: WorkerRoleMode = WorkerRoleMode.ALL,
        assignedZone: LandZone? = null,
    ): WorkerState {
        val name = workerNames[index % workerNames.size]
        val depot = when (id % 3) {
            0 -> WEST_BARN_DEPOT
            1 -> CENTER_HOME_DEPOT
            else -> EAST_SHED_DEPOT
        }
        val spawnX = when (roleMode) {
            WorkerRoleMode.COW_CARE -> FarmManager.COW_FARM_CENTER_X - 40f
            WorkerRoleMode.CHICKEN_CARE -> FarmManager.CHICKEN_FARM_CENTER_X - 40f
            else -> depot.x + ((index % 3) - 1) * 26f
        }
        val spawnY = when (roleMode) {
            WorkerRoleMode.COW_CARE -> FarmManager.COW_FARM_CENTER_Y + 70f
            WorkerRoleMode.CHICKEN_CARE -> FarmManager.CHICKEN_FARM_CENTER_Y + 60f
            else -> depot.y + ((index / 3) % 2) * 26f
        }
        return WorkerState(
            id = id,
            name = name,
            style = style,
            x = spawnX,
            y = spawnY,
            roleMode = roleMode,
            assignedZone = assignedZone,
            idleWanderX = spawnX,
            idleWanderY = spawnY,
            statusText = when (roleMode) {
                WorkerRoleMode.COW_CARE -> "[Cows] Heading to barn"
                WorkerRoleMode.CHICKEN_CARE -> "[Chicks] Heading to coop"
                else -> "Ready"
            },
        )
    }

    /**
     * Computes each CROP worker's effective home zone:
     * livestock workers (COW_CARE / CHICKEN_CARE) are excluded so they stay at their animal farms.
     */
    fun computeZoneAssignments(
        workers: List<WorkerState>,
        unlockedZones: Set<LandZone>,
    ): Map<Int, LandZone> {
        val orderedZones = LandZone.entries.filter { it in unlockedZones }.ifEmpty { listOf(LandZone.STARTER) }
        val result = mutableMapOf<Int, LandZone>()
        val counts = orderedZones.associateWith { 0 }.toMutableMap()

        val cropWorkers = workers.filter { !it.roleMode.isLivestockRole }

        // 1. Honor manually pinned crop workers first
        for (w in cropWorkers) {
            val pinned = w.assignedZone
            if (pinned != null && pinned in unlockedZones) {
                result[w.id] = pinned
                counts[pinned] = (counts[pinned] ?: 0) + 1
            }
        }

        // 2. Round-robin auto-balance remaining crop workers to the least-populated unlocked zone
        for (w in cropWorkers) {
            if (w.id in result) continue
            val chosen = orderedZones.minByOrNull { counts[it] ?: 0 } ?: orderedZones.first()
            result[w.id] = chosen
            counts[chosen] = (counts[chosen] ?: 0) + 1
        }
        return result
    }

    /**
     * Trims any oversized worker list (e.g., from older saves that allowed 18 workers)
     * down to at most 1 worker per unlocked land zone + 1 Cow Farm + 1 Chicken Farm.
     * Returns Pair(keptWorkers, removedWorkers).
     */
    fun trimToOnePerZone(
        workers: List<WorkerState>,
        unlockedZones: Set<LandZone>,
    ): Pair<List<WorkerState>, List<WorkerState>> {
        val kept = mutableListOf<WorkerState>()
        val removed = mutableListOf<WorkerState>()
        val occupiedZones = mutableSetOf<LandZone>()
        var keptCow = false
        var keptChicken = false
        val maxCrop = unlockedZones.size.coerceAtLeast(1)
        var cropCount = 0

        for (w in workers) {
            when (w.roleMode) {
                WorkerRoleMode.COW_CARE -> {
                    if (!keptCow) {
                        keptCow = true
                        kept += w
                    } else {
                        removed += w
                    }
                }
                WorkerRoleMode.CHICKEN_CARE -> {
                    if (!keptChicken) {
                        keptChicken = true
                        kept += w
                    } else {
                        removed += w
                    }
                }
                else -> {
                    if (cropCount < maxCrop) {
                        val freeZone = w.assignedZone?.takeIf { it in unlockedZones && it !in occupiedZones }
                            ?: LandZone.entries.firstOrNull { it in unlockedZones && it !in occupiedZones }
                        if (freeZone != null) {
                            occupiedZones += freeZone
                            kept += w.copy(assignedZone = freeZone)
                            cropCount++
                        } else {
                            removed += w
                        }
                    } else {
                        removed += w
                    }
                }
            }
        }
        return kept to removed
    }

    data class WorkerTickResult(
        val worker: WorkerState,
        val plotAction: PlotAction? = null,
        val depositedCrop: CropType? = null,
        val livestockAction: LivestockAction? = null,
    )

    sealed class PlotAction {
        data class Water(val plotId: Int) : PlotAction()
        data class Harvest(val plotId: Int, val crop: CropType) : PlotAction()
        data class Plant(val plotId: Int, val crop: CropType) : PlotAction()
    }

    sealed class LivestockAction {
        data class RefillTrough(val isCow: Boolean, val feed: AnimalFeed) : LivestockAction()
        data class FeedAnimal(val animalId: Int, val feed: AnimalFeed) : LivestockAction()
        data class CollectProduct(val animalId: Int) : LivestockAction()
    }

    fun chooseFeed(feedInventory: Map<AnimalFeed, Int>, isCow: Boolean): AnimalFeed? {
        val candidates = if (isCow) AnimalFeed.cowFeeds else AnimalFeed.chickenFeeds
        return candidates.firstOrNull { (feedInventory[it] ?: 0) > 0 }
    }

    fun updateLivestockWorker(
        worker: WorkerState,
        allWorkers: List<WorkerState>,
        livestock: List<LivestockEntity>,
        feedInventory: Map<AnimalFeed, Int>,
        cowTroughFood: Float,
        chickenTroughFood: Float,
        reservedLivestockIds: MutableSet<Int>,
        deltaSec: Float,
        speedBonus: Float = 1f,
    ): WorkerTickResult {
        val effDt = deltaSec * speedBonus
        val isCow = worker.roleMode == WorkerRoleMode.COW_CARE
        val targetKind = if (isCow) LivestockKind.COW else LivestockKind.CHICKEN
        val tag = if (isCow) "Cows" else "Chicks"
        val troughX = if (isCow) FarmManager.COW_TROUGH_X else FarmManager.CHICKEN_TROUGH_X
        val troughY = if (isCow) FarmManager.COW_TROUGH_Y else FarmManager.CHICKEN_TROUGH_Y
        val troughLevel = if (isCow) cowTroughFood else chickenTroughFood
        val minX = if (isCow) FarmManager.COW_PASTURE_MIN_X else FarmManager.CHICKEN_PASTURE_MIN_X
        val maxX = if (isCow) FarmManager.COW_PASTURE_MAX_X else FarmManager.CHICKEN_PASTURE_MAX_X
        val minY = if (isCow) FarmManager.COW_PASTURE_MIN_Y else FarmManager.CHICKEN_PASTURE_MIN_Y
        val maxY = if (isCow) FarmManager.COW_PASTURE_MAX_Y else FarmManager.CHICKEN_PASTURE_MAX_Y

        // Cap visual animation tick so 3x speed doesn't cause rapid sprite hopping/shaking
        val animStep = deltaSec.coerceIn(0f, 0.032f) * speedBonus.coerceAtMost(1.25f)
        var w = worker.copy(animTimer = worker.animTimer + animStep)
        val availFeed = chooseFeed(feedInventory, isCow)
        val herd = livestock.filter { it.kind == targetKind }

        // Ongoing care action timer
        if (w.actionTimer > 0f) {
            val remaining = w.actionTimer - effDt
            w = w.copy(actionTimer = remaining.coerceAtLeast(0f), isMoving = false)
            if (remaining <= 0f) {
                return when (w.task) {
                    WorkerTaskType.REFILL_COW_TROUGH, WorkerTaskType.REFILL_CHICKEN_TROUGH -> {
                        val f = chooseFeed(feedInventory, isCow)
                        if (f != null) {
                            WorkerTickResult(
                                worker = w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "[$tag] Filled trough"),
                                livestockAction = LivestockAction.RefillTrough(isCow, f),
                            )
                        } else {
                            WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "[$tag] Out of feed"))
                        }
                    }
                    WorkerTaskType.COLLECT_MILK, WorkerTaskType.COLLECT_EGG -> {
                        val aid = w.targetPlotId
                        val animal = herd.find { it.id == aid }
                        if (animal != null && animal.productReady) {
                            WorkerTickResult(
                                worker = w.copy(
                                    task = WorkerTaskType.IDLE,
                                    targetPlotId = null,
                                    statusText = if (isCow) "[Cows] Collected Milk!" else "[Chicks] Collected Egg!",
                                ),
                                livestockAction = LivestockAction.CollectProduct(animal.id),
                            )
                        } else {
                            WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "[$tag] Watching"))
                        }
                    }
                    WorkerTaskType.FEED_COW, WorkerTaskType.FEED_CHICKEN -> {
                        val aid = w.targetPlotId
                        val f = chooseFeed(feedInventory, isCow)
                        val animal = herd.find { it.id == aid }
                        if (animal != null && f != null) {
                            WorkerTickResult(
                                worker = w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "[$tag] Fed ${animal.name}"),
                                livestockAction = LivestockAction.FeedAnimal(animal.id, f),
                            )
                        } else {
                            WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "[$tag] Need feed"))
                        }
                    }
                    else -> WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null))
                }
            }
            return WorkerTickResult(w)
        }

        // Priority 1: Refill farm feeding trough if low (< 55%, or stay locked if already en route until >= 85%)
        val refillTask = if (isCow) WorkerTaskType.REFILL_COW_TROUGH else WorkerTaskType.REFILL_CHICKEN_TROUGH
        val keepRefill = w.task == refillTask && troughLevel < 85f && availFeed != null
        if ((troughLevel < 55f && availFeed != null) || keepRefill) {
            val dist = hypot(troughX - w.x, (troughY + 18f) - w.y)
            val facing = if (abs(troughX - w.x) > 18f) troughX >= w.x else w.facingRight
            if (dist < 46f) {
                return WorkerTickResult(
                    w.copy(task = refillTask, isMoving = false, facingRight = facing, actionTimer = 0.7f, statusText = "[$tag] Filling trough")
                )
            }
            val gateX = if (isCow) 2550f else 3350f
            w = moveTowards(w, troughX, troughY + 18f, allWorkers, effDt, preferredRoadX = gateX)
            return WorkerTickResult(w.copy(task = refillTask, targetPlotId = null, statusText = "[$tag] To trough (${availFeed?.displayName ?: "feed"})"))
        }

        // Priority 2: Collect ready Milk or Egg automatically (keep current target locked to avoid ping-ponging!)
        val collectTask = if (isCow) WorkerTaskType.COLLECT_MILK else WorkerTaskType.COLLECT_EGG
        val lockedReady = if (w.task == collectTask && w.targetPlotId != null) {
            herd.find { it.id == w.targetPlotId && it.productReady && it.id !in reservedLivestockIds }
        } else null
        val readyAnimal = lockedReady ?: herd.filter { it.productReady && it.id !in reservedLivestockIds }
            .minByOrNull { hypot(it.x - w.x, it.y - w.y) }
        if (readyAnimal != null) {
            reservedLivestockIds += readyAnimal.id
            val dist = hypot(readyAnimal.x - w.x, readyAnimal.y - w.y)
            val facing = if (abs(readyAnimal.x - w.x) > 18f) readyAnimal.x >= w.x else w.facingRight
            if (dist < 48f) {
                return WorkerTickResult(
                    w.copy(
                        task = collectTask,
                        targetPlotId = readyAnimal.id,
                        isMoving = false,
                        facingRight = facing,
                        actionTimer = 0.65f,
                        statusText = if (isCow) "[Cows] Milking ${readyAnimal.name}" else "[Chicks] Getting egg",
                    )
                )
            }
            val gateX = if (isCow) 2550f else 3350f
            w = moveTowards(w, readyAnimal.x, readyAnimal.y + 8f, allWorkers, effDt, preferredRoadX = gateX)
            return WorkerTickResult(w.copy(task = collectTask, targetPlotId = readyAnimal.id, statusText = if (isCow) "[Cows] Milk ready: ${readyAnimal.name}" else "[Chicks] Egg ready: ${readyAnimal.name}"))
        }

        // Priority 3: Directly feed hungry animal if player owns feed (keep current target locked!)
        val feedTask = if (isCow) WorkerTaskType.FEED_COW else WorkerTaskType.FEED_CHICKEN
        val lockedHungry = if (w.task == feedTask && w.targetPlotId != null) {
            herd.find { it.id == w.targetPlotId && it.isHungry && it.id !in reservedLivestockIds }
        } else null
        val hungryAnimal = lockedHungry ?: herd.filter { it.isHungry && it.id !in reservedLivestockIds }
            .minByOrNull { it.hunger }
        if (hungryAnimal != null && availFeed != null) {
            reservedLivestockIds += hungryAnimal.id
            val dist = hypot(hungryAnimal.x - w.x, hungryAnimal.y - w.y)
            val facing = if (abs(hungryAnimal.x - w.x) > 18f) hungryAnimal.x >= w.x else w.facingRight
            if (dist < 48f) {
                return WorkerTickResult(
                    w.copy(
                        task = feedTask,
                        targetPlotId = hungryAnimal.id,
                        isMoving = false,
                        facingRight = facing,
                        actionTimer = 0.6f,
                        statusText = "[$tag] Feeding ${hungryAnimal.name}",
                    )
                )
            }
            val gateX = if (isCow) 2550f else 3350f
            w = moveTowards(w, hungryAnimal.x, hungryAnimal.y + 8f, allWorkers, effDt, preferredRoadX = gateX)
            return WorkerTickResult(w.copy(task = feedTask, targetPlotId = hungryAnimal.id, statusText = "[$tag] To feed ${hungryAnimal.name}"))
        }

        // Idle patrol inside assigned livestock farm yard
        val status = when {
            availFeed == null && (troughLevel < 40f || herd.any { it.isHungry }) ->
                if (isCow) "[Cows] Buy Hay/Grass!" else "[Chicks] Buy Wheat/Feed!"
            herd.isEmpty() -> "[$tag] Farm empty"
            else -> if (isCow) "[Cows] Caring for herd" else "[Chicks] Caring for flock"
        }
        w = w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = status)

        val inYard = w.idleWanderX in minX..maxX && w.idleWanderY in minY..maxY
        if (!inYard) {
            val slot = (w.id * 2.1f) % 6.283f
            w = w.copy(
                idleWanderX = ((minX + maxX) * 0.5f + kotlin.math.cos(slot) * 140f).coerceIn(minX, maxX),
                idleWanderY = ((minY + maxY) * 0.5f + kotlin.math.sin(slot) * 65f).coerceIn(minY, maxY),
            )
        }
        val wait = w.idleWaitTimer - deltaSec
        val distHome = hypot(w.idleWanderX - w.x, w.idleWanderY - w.y)
        if (distHome > 22f) {
            val gateX = if (isCow) 2550f else 3350f
            w = moveTowards(w, w.idleWanderX, w.idleWanderY, allWorkers, effDt * 0.78f, preferredRoadX = gateX)
        } else if (wait <= 0f) {
            w = w.copy(
                isMoving = false,
                idleWaitTimer = 2.2f + Random.nextFloat() * 3.0f,
                idleWanderX = minX + Random.nextFloat() * (maxX - minX),
                idleWanderY = minY + Random.nextFloat() * (maxY - minY),
            )
        } else {
            w = w.copy(isMoving = false, idleWaitTimer = wait)
        }
        return WorkerTickResult(w)
    }

    fun updateWorker(
        worker: WorkerState,
        allWorkers: List<WorkerState>,
        plots: List<FarmPlot>,
        unlockedZones: Set<LandZone>,
        assignedHomeZone: LandZone,
        activeZoneCounts: MutableMap<LandZone, Int>,
        seedInventory: Map<CropType, Int>,
        preferredSeed: CropType,
        reservedPlotIds: MutableSet<Int>,
        deltaSec: Float,
        speedBonus: Float = 1f,
    ): WorkerTickResult {
        val effDt = deltaSec * speedBonus
        // Cap visual animation tick so 3x speed doesn't cause rapid sprite hopping/shaking
        val animStep = deltaSec.coerceIn(0f, 0.032f) * speedBonus.coerceAtMost(1.25f)
        var w = worker.copy(animTimer = worker.animTimer + animStep)

        // Helper to release this worker's old plot reservation when changing/clearing task
        fun releaseCurrentPlot() {
            w.targetPlotId?.let { oldId ->
                reservedPlotIds.remove(oldId)
                plots.find { it.id == oldId }?.zone?.let { oldZone ->
                    val prev = activeZoneCounts[oldZone] ?: 0
                    if (prev > 0) activeZoneCounts[oldZone] = prev - 1
                }
            }
        }

        // If carrying a harvested crop, always walk to farmhouse storage and deposit it!
        if (w.carriedCrop != null && w.task != WorkerTaskType.DEPOSIT_STORAGE) {
            releaseCurrentPlot()
            w = w.copy(
                task = WorkerTaskType.DEPOSIT_STORAGE,
                targetPlotId = null,
                statusText = "Storing ${w.carriedCrop.displayName}",
            )
        }

        // Perform ongoing work timer at target plot
        if (w.actionTimer > 0f) {
            val remaining = w.actionTimer - effDt
            w = w.copy(actionTimer = remaining.coerceAtLeast(0f), isMoving = false)
            if (remaining <= 0f) {
                val plot = plots.find { it.id == w.targetPlotId }
                return when (w.task) {
                    WorkerTaskType.WATER -> {
                        releaseCurrentPlot()
                        if (plot != null && plot.cropType != null && !plot.watered && plot.stage != GrowthStage.MATURE) {
                            WorkerTickResult(
                                worker = w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "Watered!"),
                                plotAction = PlotAction.Water(plot.id),
                            )
                        } else {
                            WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "Looking"))
                        }
                    }
                    WorkerTaskType.HARVEST -> {
                        releaseCurrentPlot()
                        val crop = plot?.cropType
                        if (plot != null && crop != null && plot.stage == GrowthStage.MATURE) {
                            WorkerTickResult(
                                worker = w.copy(
                                    task = WorkerTaskType.DEPOSIT_STORAGE,
                                    targetPlotId = null,
                                    carriedCrop = crop,
                                    statusText = "Storing ${crop.displayName}",
                                ),
                                plotAction = PlotAction.Harvest(plot.id, crop),
                            )
                        } else {
                            WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "Looking"))
                        }
                    }
                    WorkerTaskType.PLANT -> {
                        releaseCurrentPlot()
                        val seedToPlant = chooseSeed(seedInventory, preferredSeed)
                        if (plot != null && plot.stage == GrowthStage.EMPTY && seedToPlant != null) {
                            WorkerTickResult(
                                worker = w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "Planted!"),
                                plotAction = PlotAction.Plant(plot.id, seedToPlant),
                            )
                        } else {
                            WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = "Waiting for seeds"))
                        }
                    }
                    else -> {
                        releaseCurrentPlot()
                        WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null))
                    }
                }
            }
            return WorkerTickResult(w)
        }

        // Handle depositing crop into this worker's assigned Village building (Barn, Farmhouse, or Shed)
        if (w.task == WorkerTaskType.DEPOSIT_STORAGE && w.carriedCrop != null) {
            val depot = dropOffDepotForWorker(w.id, assignedHomeZone)
            val dist = hypot(depot.x - w.x, depot.y - w.y)
            if (dist < 46f) {
                val crop = w.carriedCrop
                return WorkerTickResult(
                    worker = w.copy(
                        carriedCrop = null,
                        task = WorkerTaskType.IDLE,
                        targetPlotId = null,
                        isMoving = false,
                        statusText = "Heading to ${assignedHomeZone.shortTitle}",
                    ),
                    depositedCrop = crop,
                )
            }
            w = moveTowards(w, depot.x, depot.y, allWorkers, effDt, preferredRoadX = depot.roadX)
            return WorkerTickResult(w)
        }

        val allowWater = w.roleMode == WorkerRoleMode.ALL || w.roleMode == WorkerRoleMode.WATER
        val allowHarvest = w.roleMode == WorkerRoleMode.ALL || w.roleMode == WorkerRoleMode.HARVEST
        val allowPlant = w.roleMode == WorkerRoleMode.ALL || w.roleMode == WorkerRoleMode.PLANT

        // Validate current target task
        val currentTarget = plots.find { it.id == w.targetPlotId }
        val targetValid = when (w.task) {
            WorkerTaskType.WATER -> allowWater && currentTarget != null && currentTarget.cropType != null && !currentTarget.watered && currentTarget.stage != GrowthStage.MATURE
            WorkerTaskType.HARVEST -> allowHarvest && currentTarget != null && currentTarget.stage == GrowthStage.MATURE
            WorkerTaskType.PLANT -> allowPlant && currentTarget != null && currentTarget.stage == GrowthStage.EMPTY && chooseSeed(seedInventory, preferredSeed) != null
            else -> false
        }

        if (!targetValid) {
            releaseCurrentPlot()
            val availablePlots = plots.filter { it.zone in unlockedZones && it.id !in reservedPlotIds }
            val otherWorkers = allWorkers.filter { it.id != w.id }

            fun pickSpreadPlot(candidates: List<FarmPlot>): FarmPlot? {
                if (candidates.isEmpty()) return null
                return candidates.minByOrNull { plot ->
                    val distMe = hypot(plot.x - w.x, plot.y - w.y)
                    val nearestOtherDist = otherWorkers.minOfOrNull { other ->
                        hypot(plot.x - other.x, plot.y - other.y)
                    } ?: 400f
                    // Prefer plots farther away from other workers so 2–3 workers cover opposite parts of the field!
                    val spreadBonus = nearestOtherDist.coerceAtMost(240f) * 0.72f
                    // Mild extra penalty if another worker already targets a directly adjacent plot
                    val nearbyTargetPenalty = otherWorkers.count { other ->
                        val ot = plots.find { it.id == other.targetPlotId }
                        ot != null && hypot(ot.x - plot.x, ot.y - plot.y) < 115f
                    } * 95f
                    distMe - spreadBonus + nearbyTargetPenalty
                }
            }

            fun pickTaskInPlots(zonePlots: List<FarmPlot>): Pair<WorkerTaskType, FarmPlot>? {
                if (allowWater) {
                    val dry = pickSpreadPlot(zonePlots.filter { it.cropType != null && !it.watered && it.stage != GrowthStage.MATURE })
                    if (dry != null) return WorkerTaskType.WATER to dry
                }
                if (allowHarvest) {
                    val mature = pickSpreadPlot(zonePlots.filter { it.stage == GrowthStage.MATURE && it.cropType != null })
                    if (mature != null) return WorkerTaskType.HARVEST to mature
                }
                if (allowPlant && chooseSeed(seedInventory, preferredSeed) != null) {
                    val empty = pickSpreadPlot(zonePlots.filter { it.stage == GrowthStage.EMPTY })
                    if (empty != null) return WorkerTaskType.PLANT to empty
                }
                return null
            }

            // STEP 1: Strictly prioritize worker's own assigned/balanced field first!
            val homePlots = availablePlots.filter { it.zone == assignedHomeZone }
            var picked = pickTaskInPlots(homePlots)

            // STEP 2: If home field is completely done, help another unlocked field that has < 3 active workers
            if (picked == null) {
                val otherZones = LandZone.entries
                    .filter { it in unlockedZones && it != assignedHomeZone && (activeZoneCounts[it] ?: 0) < MAX_WORKERS_PER_ZONE_SOFT }
                    .sortedBy { activeZoneCounts[it] ?: 0 }

                for (oz in otherZones) {
                    val candidate = pickTaskInPlots(availablePlots.filter { it.zone == oz })
                    if (candidate != null) {
                        picked = candidate
                        break
                    }
                }
            }

            if (picked != null) {
                val (taskType, plot) = picked
                reservedPlotIds += plot.id
                activeZoneCounts[plot.zone] = (activeZoneCounts[plot.zone] ?: 0) + 1
                val zoneTag = plot.zone.shortTitle
                val status = when (taskType) {
                    WorkerTaskType.WATER -> "[$zoneTag] Watering ${plot.cropType?.displayName}"
                    WorkerTaskType.HARVEST -> "[$zoneTag] Harvesting ${plot.cropType?.displayName}"
                    WorkerTaskType.PLANT -> {
                        val seedName = chooseSeed(seedInventory, preferredSeed)?.displayName ?: "Seed"
                        "[$zoneTag] Planting $seedName"
                    }
                    else -> "Working"
                }
                w = w.copy(
                    task = taskType,
                    targetPlotId = plot.id,
                    statusText = status,
                )
            } else {
                // Idle patrol cleanly around THIS worker's assigned zone (not huddled at STARTER!)
                val seed = if (allowPlant) chooseSeed(seedInventory, preferredSeed) else null
                val status = when {
                    allowPlant && seed == null && homePlots.any { it.stage == GrowthStage.EMPTY } -> "[${assignedHomeZone.shortTitle}] Need seeds"
                    w.roleMode == WorkerRoleMode.WATER -> "[${assignedHomeZone.shortTitle}] Water watch"
                    w.roleMode == WorkerRoleMode.HARVEST -> "[${assignedHomeZone.shortTitle}] Harvest watch"
                    w.roleMode == WorkerRoleMode.PLANT -> "[${assignedHomeZone.shortTitle}] Ready to plant"
                    else -> "[${assignedHomeZone.shortTitle}] Guarding field"
                }
                w = w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, statusText = status)

                val zonePlots = plots.filter { it.zone == assignedHomeZone }
                val minX = (zonePlots.minOfOrNull { it.x } ?: (assignedHomeZone.centerX - 110f)) - 30f
                val maxX = (zonePlots.maxOfOrNull { it.x } ?: (assignedHomeZone.centerX + 110f)) + 30f
                val minY = (zonePlots.minOfOrNull { it.y } ?: (assignedHomeZone.centerY - 90f)) - 20f
                val maxY = (zonePlots.maxOfOrNull { it.y } ?: (assignedHomeZone.centerY + 90f)) + 35f

                // If wander target isn't near assigned home zone, pick a fresh patrol spot in home zone immediately
                val wanderInZone = w.idleWanderX in minX..maxX && w.idleWanderY in minY..maxY
                if (!wanderInZone) {
                    val slotAngle = ((w.id * 1.9f) % 6.283f)
                    val cx = (minX + maxX) / 2f
                    val cy = (minY + maxY) / 2f
                    val rx = ((maxX - minX) * 0.42f).coerceAtLeast(40f)
                    val ry = ((maxY - minY) * 0.42f).coerceAtLeast(35f)
                    w = w.copy(
                        idleWanderX = cx + kotlin.math.cos(slotAngle) * rx,
                        idleWanderY = cy + kotlin.math.sin(slotAngle) * ry,
                    )
                }

                val wait = w.idleWaitTimer - deltaSec
                val distHome = hypot(w.idleWanderX - w.x, w.idleWanderY - w.y)
                if (distHome > 18f) {
                    val idleRoadX = dropOffDepotForWorker(w.id, assignedHomeZone).roadX
                    w = moveTowards(w, w.idleWanderX, w.idleWanderY, allWorkers, deltaSec * 0.72f, preferredRoadX = idleRoadX)
                } else if (wait <= 0f) {
                    w = w.copy(
                        isMoving = false,
                        idleWaitTimer = 2.4f + Random.nextFloat() * 3.2f,
                        idleWanderX = minX + Random.nextFloat() * (maxX - minX).coerceAtLeast(40f),
                        idleWanderY = minY + Random.nextFloat() * (maxY - minY).coerceAtLeast(40f),
                    )
                } else {
                    w = w.copy(isMoving = false, idleWaitTimer = wait)
                }
                return WorkerTickResult(w)
            }
        }

        val target = plots.find { it.id == w.targetPlotId } ?: run {
            releaseCurrentPlot()
            return WorkerTickResult(w.copy(task = WorkerTaskType.IDLE, targetPlotId = null, isMoving = false))
        }
        reservedPlotIds += target.id

        val dist = hypot(target.x - w.x, target.y - (w.y - 12f))
        if (dist < 36f) {
            val actionDur = when (w.task) {
                WorkerTaskType.WATER -> 0.85f
                WorkerTaskType.HARVEST -> 0.75f
                WorkerTaskType.PLANT -> 0.65f
                else -> 0.5f
            }
            return WorkerTickResult(
                w.copy(
                    isMoving = false,
                    facingRight = target.x >= w.x,
                    actionTimer = actionDur,
                )
            )
        }

        val workerRoadX = dropOffDepotForWorker(w.id, target.zone).roadX
        w = moveTowards(w, target.x, target.y + 12f, allWorkers, effDt, preferredRoadX = workerRoadX)
        return WorkerTickResult(w)
    }

    /**
     * Deadlock-free multi-road waypoint router:
     * - 3 separate Village-to-Fields roads: West Barn (x=539), Center Farmhouse (x=1180), East Shed (x=1469)
     * - Grand Horizontal Boulevard (y=1080)
     * - Field mid service lane (y=1648) & vertical aisles (539, 1004, 1469)
     * - Livestock gates: Cow Farm (x=2550), Chicken Farm (x=3350)
     * Uses strict monotonic transitions & generous tolerances so NO worker ever oscillates at an intersection!
     */
    private fun nextRoadWaypoint(
        fromX: Float,
        fromY: Float,
        tx: Float,
        ty: Float,
        preferredRoadX: Float,
    ): Pair<Float, Float> {
        val directDist = hypot(tx - fromX, ty - fromY)
        val crossesFence = (fromY < 995f && ty > 995f) || (fromY > 995f && ty < 995f)
        if (directDist < 175f && !crossesFence) return tx to ty

        val villageStreetY = 682f
        val boulevardY = 1080f
        val fieldMidLaneY = 1648f
        val cowGateX = 2550f
        val chickenGateX = 3350f
        val fieldAislesX = floatArrayOf(539f, 1004f, 1469f)

        // Fixed parallel rails: opposing workers walk laser-straight 22px apart with ZERO sway!
        fun vLane(roadX: Float, goingSouth: Boolean): Float = roadX + if (goingSouth) -11f else 11f
        fun hLane(roadY: Float, goingEast: Boolean): Float = roadY + if (goingEast) 10f else -10f
        fun nearestAisle(x: Float): Float = fieldAislesX.minByOrNull { abs(it - x) } ?: preferredRoadX

        val fromInVillage = fromX < 1945f && fromY < 980f
        val toInVillage = tx < 1945f && ty < 980f
        val fromInFields = fromX < 1945f && fromY > 1140f
        val toInFields = tx < 1945f && ty > 1140f
        val fromInCow = fromX in 2100f..2855f && fromY < 980f
        val toInCow = tx in 2100f..2855f && ty < 980f
        val fromInChicken = fromX > 2920f && fromY < 980f
        val toInChicken = tx > 2920f && ty < 980f

        // Same district shortcuts — clean & direct!
        if (fromInCow && toInCow) return tx to ty
        if (fromInChicken && toInChicken) return tx to ty
        if (fromInVillage && toInVillage) return tx to ty
        if (fromInFields && toInFields) {
            val crossingRows = (fromY < 1620f && ty > 1685f) || (fromY > 1685f && ty < 1620f)
            if (crossingRows && abs(fromX - tx) > 260f) {
                val aisle = nearestAisle((fromX + tx) * 0.5f)
                val laneX = vLane(aisle, ty > fromY)
                return if (abs(fromX - laneX) > 4f) laneX to fromY.coerceIn(1638f, 1658f) else tx to ty
            }
            return tx to ty
        }

        // 1. Exiting Village -> South straight down assigned paved road lane
        if (fromInVillage) {
            val laneX = vLane(preferredRoadX, goingSouth = true)
            if (abs(fromX - laneX) > 4f) {
                // Move purely horizontally onto the road rail first (staying on village street when far north)
                val railY = if (fromY < 735f) hLane(villageStreetY, laneX > fromX) else fromY
                return laneX to railY
            }
            return laneX to hLane(boulevardY, goingEast = tx >= fromX)
        }

        // 2. Exiting Crop Fields -> North straight up assigned paved road lane
        if (fromInFields) {
            if (fromY > 1680f) {
                val aisle = if (toInVillage && abs(fromX - preferredRoadX) < 300f) preferredRoadX else nearestAisle(fromX)
                val laneX = vLane(aisle, goingSouth = false)
                if (abs(fromX - laneX) > 4f) return laneX to fromY
                return laneX to hLane(fieldMidLaneY, goingEast = preferredRoadX >= fromX)
            }
            val exitRoad = if (toInVillage) preferredRoadX else nearestAisle(fromX)
            val laneX = vLane(exitRoad, goingSouth = false)
            if (abs(fromX - laneX) > 4f) return laneX to hLane(boulevardY, goingEast = laneX > fromX)
            return laneX to hLane(boulevardY, goingEast = tx >= fromX)
        }

        // 3. Exiting Livestock Yards straight through their south gates
        if (fromInCow) {
            val laneX = vLane(cowGateX, goingSouth = true)
            return if (abs(fromX - laneX) > 4f) laneX to fromY else laneX to hLane(boulevardY, goingEast = tx >= fromX)
        }
        if (fromInChicken) {
            val laneX = vLane(chickenGateX, goingSouth = true)
            return if (abs(fromX - laneX) > 4f) laneX to fromY else laneX to hLane(boulevardY, goingEast = tx >= fromX)
        }

        // 4. On Grand Boulevard (y = 980..1140) — laser-straight horizontal travel, then straight vertical turn!
        if (toInVillage) {
            val laneX = vLane(preferredRoadX, goingSouth = false)
            return if (abs(fromX - laneX) > 4f) {
                val railY = hLane(boulevardY, goingEast = laneX > fromX).coerceAtMost(fromY)
                laneX to railY
            } else {
                laneX to ty.coerceAtMost(fromY)
            }
        }
        if (toInFields) {
            val entryRoad = if (ty > 1680f) nearestAisle(tx) else preferredRoadX
            val laneX = vLane(entryRoad, goingSouth = true)
            return if (abs(fromX - laneX) > 4f) {
                laneX to hLane(boulevardY, goingEast = laneX > fromX)
            } else {
                laneX to ty
            }
        }
        if (toInCow) {
            val laneX = vLane(cowGateX, goingSouth = false)
            return if (abs(fromX - laneX) > 4f) laneX to hLane(boulevardY, goingEast = laneX > fromX) else tx to ty
        }
        if (toInChicken) {
            val laneX = vLane(chickenGateX, goingSouth = false)
            return if (abs(fromX - laneX) > 4f) laneX to hLane(boulevardY, goingEast = laneX > fromX) else tx to ty
        }

        return tx to ty
    }

    private fun moveTowards(
        w: WorkerState,
        tx: Float,
        ty: Float,
        allWorkers: List<WorkerState>,
        deltaSec: Float,
        preferredRoadX: Float = CENTER_HOME_DEPOT.roadX,
    ): WorkerState {
        val safeX = if (w.x.isFinite()) w.x else FarmManager.STORAGE_DROP_X
        val safeY = if (w.y.isFinite()) w.y else FarmManager.STORAGE_DROP_Y
        val safeTx = if (tx.isFinite()) tx else FarmManager.STORAGE_DROP_X
        val safeTy = if (ty.isFinite()) ty else FarmManager.STORAGE_DROP_Y

        val totalDt = deltaSec.coerceIn(0f, 0.25f)
        if (totalDt <= 0f) return w

        // Sub-step large frames (e.g. 3x speed) so corners snap cleanly without overshoot or sway!
        val maxSubDt = 0.032f
        val subSteps = ((totalDt / maxSubDt).toInt() + 1).coerceIn(1, 8)
        val subDt = totalDt / subSteps

        var curX = safeX
        var curY = safeY

        repeat(subSteps) {
            val (wpX, wpY) = nextRoadWaypoint(curX, curY, safeTx, safeTy, preferredRoadX)
            val dx = wpX - curX
            val dy = wpY - curY
            val dist = hypot(dx, dy)
            if (dist < 0.25f) return@repeat

            val step = w.style.walkSpeed * subDt
            if (dist <= step) {
                curX = wpX.coerceIn(130f, FarmManager.WORLD_WIDTH - 130f)
                curY = wpY.coerceIn(260f, FarmManager.WORLD_HEIGHT - 130f)
            } else {
                curX = (curX + (dx / dist) * step).coerceIn(130f, FarmManager.WORLD_WIDTH - 130f)
                curY = (curY + (dy / dist) * step).coerceIn(260f, FarmManager.WORLD_HEIGHT - 130f)
            }
        }

        // Strict facing hysteresis keeps sprite steady during vertical road travel
        val totalMoveX = curX - safeX
        val totalMoveY = curY - safeY
        val facingRight = if (abs(totalMoveX) > 1.5f && abs(totalMoveX) > abs(totalMoveY) * 0.40f) {
            totalMoveX >= 0f
        } else {
            w.facingRight
        }

        return w.copy(
            x = curX,
            y = curY,
            facingRight = facingRight,
            isMoving = true,
        )
    }

    fun chooseSeed(seeds: Map<CropType, Int>, preferred: CropType): CropType? {
        if ((seeds[preferred] ?: 0) > 0) return preferred
        return CropType.entries.firstOrNull { (seeds[it] ?: 0) > 0 }
    }
}
