package com.example.game.logic

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.assets.SpriteBank
import com.example.game.model.ActivePanel
import com.example.game.model.AmbientAnimal
import com.example.game.model.AnimalFeed
import com.example.game.model.AnimalProduct
import com.example.game.model.BuildCategory
import com.example.game.model.CameraState
import com.example.game.model.CropType
import com.example.game.model.CustomPlotSaveDto
import com.example.game.model.DecorCatalog
import com.example.game.model.FarmOrder
import com.example.game.model.FarmOrderSaveDto
import com.example.game.model.FarmPlot
import com.example.game.model.FarmUpgrades
import com.example.game.model.FeedbackKind
import com.example.game.model.FloatingFeedback
import com.example.game.model.GameSaveDto
import com.example.game.model.GameSettings
import com.example.game.model.GameUiState
import com.example.game.model.GrowthStage
import com.example.game.model.LandZone
import com.example.game.model.LivestockEntity
import com.example.game.model.LivestockKind
import com.example.game.model.LivestockSaveDto
import com.example.game.model.ParticleKind
import com.example.game.model.PlacedDecor
import com.example.game.model.PlacedDecorSaveDto
import com.example.game.model.PlayerState
import com.example.game.model.PlotBrush
import com.example.game.model.PlotSaveDto
import com.example.game.model.Season
import com.example.game.model.TimeState
import com.example.game.model.ToolType
import com.example.game.model.WeatherType
import com.example.game.model.WorkerRoleMode
import com.example.game.model.WorkerSaveDto
import com.example.game.model.WorkerState
import com.example.game.model.WorkerStyle
import com.example.game.model.WorldParticle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Central coordinator ViewModel linking FarmManager, CropManager, WorkerAI,
 * EconomyManager, TimeManager, SaveManager, SoundManager, and SpriteBank.
 *
 * Simulation is driven externally by VSYNC-locked Compose withFrameNanos via [stepFrame]
 * for silky frame-rate-independent 60/90/120 FPS motion.
 */
class GameManager(application: Application) : AndroidViewModel(application) {
    val sprites = SpriteBank(application)
    val sound = SoundManager(application)
    private val saveManager = SaveManager(application)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var moveInputX: Float = 0f

    @Volatile
    private var moveInputY: Float = 0f

    private var nextFeedbackId = 1
    private var nextParticleId = 1
    private var nextWorkerId = 1
    private var nextOrderId = 1
    private var nextLivestockId = 1
    private var autoSaveAccum = 0f
    private var isForeground = true

    init {
        syncSoundSettings(_uiState.value.settings)
        viewModelScope.launch {
            sprites.preloadAll()
        }
    }

    private fun syncSoundSettings(s: GameSettings) {
        sound.sfxEnabled = s.sfxEnabled
        sound.hapticsEnabled = s.hapticsEnabled
    }

    private fun buildInitialState(): GameUiState {
        val loaded = saveManager.load()
        if (loaded != null) {
            return restoreFromSave(loaded)
        }
        return createFreshFarmState()
    }

    private fun createFreshFarmState(): GameUiState {
        val basePlots = FarmManager.createInitialPlots().map { plot ->
            if (plot.zone != LandZone.STARTER) return@map plot
            when (plot.id) {
                1 -> plot.copy(cropType = CropType.TOMATO, progress = 1f, stage = GrowthStage.MATURE, watered = true, waterLevel = 1f)
                2 -> plot.copy(cropType = CropType.TOMATO, progress = 1f, stage = GrowthStage.MATURE, watered = true, waterLevel = 1f)
                5 -> plot.copy(cropType = CropType.CARROT, progress = 0.72f, stage = GrowthStage.GROWING, watered = true, waterLevel = 0.85f)
                6 -> plot.copy(cropType = CropType.CARROT, progress = 0.42f, stage = GrowthStage.SMALL, watered = false, waterLevel = 0f)
                9 -> plot.copy(cropType = CropType.POTATO, progress = 0.16f, stage = GrowthStage.SEED, watered = false, waterLevel = 0f)
                else -> plot
            }
        }
        nextWorkerId = 1
        nextOrderId = 1
        return GameUiState(
            money = 260,
            player = PlayerState(x = 1180f, y = 890f, selectedSeed = CropType.TOMATO),
            time = TimeState(day = 1, minutesOfDay = 480f, weather = WeatherType.SUNNY, speedMultiplier = 1),
            camera = CameraState(x = 1180f, y = 960f, zoom = 0.80f, followPlayer = true),
            plots = basePlots,
            unlockedZones = setOf(LandZone.STARTER),
            workers = emptyList(),
            seedInventory = mapOf(
                CropType.TOMATO to 6,
                CropType.CARROT to 6,
                CropType.POTATO to 4,
                CropType.CORN to 2,
            ),
            cropStorage = mapOf(CropType.TOMATO to 2),
            productStorage = emptyMap(),
            feedInventory = mapOf(
                AnimalFeed.HAY to 8,
                AnimalFeed.GRASS to 8,
                AnimalFeed.WHEAT to 8,
                AnimalFeed.CHICKEN_FEED to 8,
            ),
            livestock = FarmManager.createStarterLivestock(),
            cowTroughFood = 80f,
            chickenTroughFood = 80f,
            cowFarmLevel = 1,
            chickenFarmLevel = 1,
            orders = generateDailyOrders(day = 1, season = Season.SPRING),
            placedDecor = emptyList(),
            props = FarmManager.createWorldProps(),
            animals = FarmManager.createAmbientAnimals(),
            lastSavedLabel = "New farm",
        ).also {
            nextLivestockId = (it.livestock.maxOfOrNull { a -> a.id } ?: 0) + 1
        }
    }

    private fun restoreFromSave(dto: GameSaveDto): GameUiState {
        val plotMap = dto.plots.associateBy { it.id }
        val basePlots = FarmManager.createInitialPlots().map { base ->
            val s = plotMap[base.id] ?: return@map base
            val crop = CropType.fromId(s.cropId)
            val prog = if (s.progress.isFinite()) s.progress.coerceIn(0f, 1f) else 0f
            val wl = if (s.waterLevel.isFinite()) s.waterLevel.coerceIn(0f, 1f) else 0f
            base.copy(
                cropType = crop,
                progress = prog,
                stage = CropManager.stageForProgress(crop, prog),
                watered = s.watered,
                waterLevel = wl,
            )
        }
        val usedCustomIds = mutableSetOf<Int>()
        var nextCustId = 10_000
        val customPlots = dto.customPlots.mapNotNull { cp ->
            if (!cp.x.isFinite() || !cp.y.isFinite()) return@mapNotNull null
            val cid = if (cp.id >= 10_000 && usedCustomIds.add(cp.id)) cp.id else nextCustId++.also { while (!usedCustomIds.add(it)) { nextCustId++ } }
            val crop = CropType.fromId(cp.cropId)
            val prog = if (cp.progress.isFinite()) cp.progress.coerceIn(0f, 1f) else 0f
            val wl = if (cp.waterLevel.isFinite()) cp.waterLevel.coerceIn(0f, 1f) else 0f
            FarmPlot(
                id = cid,
                gridCol = 0,
                gridRow = 0,
                x = cp.x.coerceIn(130f, FarmManager.WORLD_WIDTH - 130f),
                y = cp.y.coerceIn(260f, FarmManager.WORLD_HEIGHT - 130f),
                zone = LandZone.STARTER,
                cropType = crop,
                progress = prog,
                watered = cp.watered,
                waterLevel = wl,
                stage = CropManager.stageForProgress(crop, prog),
                swayOffset = (cid * 0.73f) % 6.28f,
                isCustom = true,
            )
        }
        val plots = basePlots + customPlots
        val unlocked = dto.unlockedZoneIds.mapNotNull { LandZone.fromId(it) }.toSet().ifEmpty { setOf(LandZone.STARTER) }
        val isOldLayout = dto.version < 6
        val usedWorkerIds = mutableSetOf<Int>()
        var fallbackWorkerId = (dto.workers.maxOfOrNull { it.id } ?: 0).coerceAtLeast(0) + 1
        val rawWorkers = dto.workers.mapIndexed { idx, w ->
            val uniqueId = if (w.id > 0 && usedWorkerIds.add(w.id)) w.id else fallbackWorkerId++.also { usedWorkerIds.add(it) }
            val roleMode = WorkerRoleMode.fromName(w.roleModeName)
            val zone = LandZone.fromId(w.assignedZoneId)?.takeIf { it in unlocked }
            val safeX = if (w.x.isFinite()) w.x.coerceIn(130f, FarmManager.WORLD_WIDTH - 130f) else FarmManager.STORAGE_DROP_X
            val safeY = if (w.y.isFinite()) w.y.coerceIn(260f, FarmManager.WORLD_HEIGHT - 130f) else FarmManager.STORAGE_DROP_Y
            val (wx, wy) = if (isOldLayout) {
                when (roleMode) {
                    WorkerRoleMode.COW_CARE -> (FarmManager.COW_FARM_CENTER_X - 40f) to (FarmManager.COW_FARM_CENTER_Y + 40f)
                    WorkerRoleMode.CHICKEN_CARE -> (FarmManager.CHICKEN_FARM_CENTER_X - 40f) to (FarmManager.CHICKEN_FARM_CENTER_Y + 40f)
                    else -> {
                        val targetZone = zone ?: LandZone.STARTER
                        (targetZone.centerX + (idx % 3 - 1) * 44f) to (targetZone.centerY - 40f)
                    }
                }
            } else safeX to safeY
            WorkerState(
                id = uniqueId,
                name = w.name.ifBlank { "Worker $uniqueId" },
                style = WorkerStyle.fromId(w.styleId),
                x = wx,
                y = wy,
                roleMode = roleMode,
                assignedZone = zone,
                carriedCrop = CropType.fromId(w.carriedCropId),
                idleWanderX = wx,
                idleWanderY = wy,
                statusText = if (w.carriedCropId != null) "Storing crop" else "Ready",
            )
        }
        val (workers, trimmedWorkers) = WorkerAI.trimToOnePerZone(rawWorkers, unlocked)
        val trimmedRefund = trimmedWorkers.sumOf { it.style.basePrice }
        nextWorkerId = (workers.maxOfOrNull { it.id } ?: 0) + 1
        val seeds = dto.seeds.mapNotNull { (k, v) -> CropType.fromId(k)?.takeIf { v > 0 }?.to(v) }.toMap()
        val storage = dto.storage.mapNotNull { (k, v) -> CropType.fromId(k)?.takeIf { v > 0 }?.to(v) }.toMap()
        val products = dto.products.mapNotNull { (k, v) -> AnimalProduct.fromId(k)?.takeIf { v > 0 }?.to(v) }.toMap()
        val feedMap = dto.feedInventory.mapNotNull { (k, v) -> AnimalFeed.fromId(k)?.takeIf { v > 0 }?.to(v) }.toMap()
            .ifEmpty {
                mapOf(
                    AnimalFeed.HAY to 8,
                    AnimalFeed.GRASS to 8,
                    AnimalFeed.WHEAT to 8,
                    AnimalFeed.CHICKEN_FEED to 8,
                )
            }
        val usedLivestockIds = mutableSetOf<Int>()
        var fallbackLsId = (dto.livestock.maxOfOrNull { it.id } ?: 0) + 1
        val restoredLivestock = dto.livestock.mapNotNull { ls ->
            val kind = LivestockKind.fromId(ls.kindId) ?: return@mapNotNull null
            val uniqueId = if (ls.id > 0 && usedLivestockIds.add(ls.id)) ls.id else fallbackLsId++.also { usedLivestockIds.add(it) }
            val minX = if (kind == LivestockKind.COW) FarmManager.COW_PASTURE_MIN_X else FarmManager.CHICKEN_PASTURE_MIN_X
            val maxX = if (kind == LivestockKind.COW) FarmManager.COW_PASTURE_MAX_X else FarmManager.CHICKEN_PASTURE_MAX_X
            val minY = if (kind == LivestockKind.COW) FarmManager.COW_PASTURE_MIN_Y else FarmManager.CHICKEN_PASTURE_MIN_Y
            val maxY = if (kind == LivestockKind.COW) FarmManager.COW_PASTURE_MAX_Y else FarmManager.CHICKEN_PASTURE_MAX_Y
            val safeX = if (ls.x.isFinite() && !isOldLayout) ls.x.coerceIn(minX, maxX)
                else if (kind == LivestockKind.COW) FarmManager.COW_FARM_CENTER_X else FarmManager.CHICKEN_FARM_CENTER_X
            val safeY = if (ls.y.isFinite() && !isOldLayout) ls.y.coerceIn(minY, maxY)
                else if (kind == LivestockKind.COW) FarmManager.COW_FARM_CENTER_Y else FarmManager.CHICKEN_FARM_CENTER_Y
            val safeHunger = if (ls.hunger.isFinite()) ls.hunger.coerceIn(0f, 1f) else 0.8f
            val safeProg = if (ls.productProgress.isFinite()) ls.productProgress.coerceIn(0f, 1f) else 0f
            LivestockEntity(
                id = uniqueId,
                kind = kind,
                name = ls.name.ifBlank { kind.displayName },
                x = safeX,
                y = safeY,
                homeX = safeX,
                homeY = safeY,
                targetX = safeX,
                targetY = safeY,
                hunger = safeHunger,
                productProgress = safeProg,
                spriteVariant = ls.spriteVariant,
            )
        }.ifEmpty { FarmManager.createStarterLivestock() }
        nextLivestockId = (restoredLivestock.maxOfOrNull { it.id } ?: 0) + 1

        val weather = runCatching { WeatherType.valueOf(dto.weatherName) }.getOrDefault(WeatherType.SUNNY)
        val day = dto.day.coerceAtLeast(1)
        val restoredOrders = dto.orders.mapNotNull { o ->
            val crop = CropType.fromId(o.cropId) ?: return@mapNotNull null
            FarmOrder(o.id, crop, o.requiredCount, o.rewardCoins, o.rewardXp, o.claimed)
        }.ifEmpty { generateDailyOrders(day, Season.forDay(day)) }
        nextOrderId = (restoredOrders.maxOfOrNull { it.id } ?: 0) + 1

        val placedDecor = dto.placedDecor.mapNotNull { d ->
            if (DecorCatalog.fromId(d.decorId) == null) null
            else PlacedDecor(d.id, d.decorId, d.x, d.y)
        }
        val savedTime = SimpleDateFormat("h:mm a", Locale.US).format(Date(dto.savedAtEpochMs))

        val restoredPlayerX = if (isOldLayout) 1180f else dto.playerX
        val restoredPlayerY = if (isOldLayout) 890f else dto.playerY
        return GameUiState(
            money = dto.money + trimmedRefund,
            totalEarned = dto.totalEarned,
            totalHarvested = dto.totalHarvested,
            player = PlayerState(
                x = restoredPlayerX,
                y = restoredPlayerY,
                xp = dto.playerXp,
                level = dto.playerLevel.coerceAtLeast(1),
                selectedSeed = CropType.fromId(dto.selectedSeedId) ?: CropType.TOMATO,
            ),
            time = TimeState(
                day = day,
                minutesOfDay = dto.minutesOfDay,
                weather = weather,
                speedMultiplier = 1,
                hotCrop = CropType.fromId(dto.hotCropId) ?: CropType.TOMATO,
            ),
            camera = CameraState(x = restoredPlayerX, y = if (isOldLayout) 960f else restoredPlayerY, zoom = dto.cameraZoom.coerceIn(0.68f, 1.65f), followPlayer = true),
            plots = plots,
            unlockedZones = unlocked,
            workers = workers,
            seedInventory = seeds,
            cropStorage = storage,
            productStorage = products,
            feedInventory = feedMap,
            livestock = restoredLivestock,
            cowTroughFood = if (dto.cowTroughFood.isFinite()) dto.cowTroughFood.coerceIn(0f, 100f) else 75f,
            chickenTroughFood = if (dto.chickenTroughFood.isFinite()) dto.chickenTroughFood.coerceIn(0f, 100f) else 75f,
            cowFarmLevel = dto.cowFarmLevel.coerceIn(1, 3),
            chickenFarmLevel = dto.chickenFarmLevel.coerceIn(1, 3),
            orders = restoredOrders,
            placedDecor = placedDecor,
            ordersCompletedTotal = dto.ordersCompletedTotal,
            upgrades = FarmUpgrades(
                wateringCanLevel = dto.wateringCanLevel.coerceIn(1, 3),
                harvestBasketLevel = dto.harvestBasketLevel.coerceIn(1, 3),
                bootsLevel = dto.bootsLevel.coerceIn(1, 3),
                workerTrainingLevel = dto.workerTrainingLevel.coerceIn(1, 3),
                greenhouseLevel = dto.greenhouseLevel.coerceIn(1, 3),
                windmillLevel = dto.windmillLevel.coerceIn(1, 3),
                barnLevel = dto.barnLevel.coerceIn(1, 3),
                sprinklerUnlocked = dto.sprinklerUnlocked,
            ),
            props = FarmManager.createWorldProps(),
            animals = FarmManager.createAmbientAnimals(),
            settings = GameSettings(
                autoSellEnabled = dto.autoSellEnabled,
                autoReplantEnabled = dto.autoReplantEnabled,
                autoBuySeedsEnabled = dto.autoBuySeedsEnabled,
                dayNightCycleEnabled = dto.dayNightCycleEnabled,
                showJoystick = dto.showJoystick,
                showPlotHints = dto.showPlotHints,
                showMinimap = dto.showMinimap,
                sfxEnabled = dto.sfxEnabled,
                hapticsEnabled = dto.hapticsEnabled,
            ),
            lastSavedLabel = "Restored ($savedTime)",
        )
    }

    private fun generateDailyOrders(day: Int, season: Season): List<FarmOrder> {
        val unlockedPool = when {
            day <= 1 -> listOf(CropType.TOMATO, CropType.CARROT, CropType.POTATO, CropType.CORN)
            day <= 3 -> CropType.entries.take(7)
            else -> CropType.entries
        }
        val preferred = unlockedPool.filter { it.preferredSeason == season }
        val pool = (preferred + unlockedPool).distinct()
        val chosen = pool.shuffled(Random(day * 9973L + 42L)).take(3)
        return chosen.mapIndexed { idx, crop ->
            val count = when (crop) {
                CropType.WATERMELON, CropType.GRAPES -> 2
                CropType.STRAWBERRY, CropType.EGGPLANT -> 2 + (idx % 2)
                else -> 3 + (idx % 2)
            }
            val bonusMult = 1.65f + idx * 0.12f
            val rewardCoins = (crop.sellPrice * count * bonusMult).toInt()
            FarmOrder(
                id = nextOrderId++,
                cropType = crop,
                requiredCount = count,
                rewardCoins = rewardCoins,
                rewardXp = count * 6,
                claimed = false,
            )
        }
    }

    /**
     * Driven directly by Compose withFrameNanos for silky VSYNC-locked 60/90/120 FPS motion.
     */
    fun stepFrame(rawDt: Float) {
        if (!isForeground) return
        val dt = rawDt.coerceIn(0.004f, 0.05f)
        stepSimulation(dt)
        autoSaveAccum += dt
        if (autoSaveAccum >= 12f) {
            autoSaveAccum = 0f
            saveNow(silent = true)
        }
    }

    fun onResume() {
        isForeground = true
    }

    fun onPause() {
        isForeground = false
        moveInputX = 0f
        moveInputY = 0f
        saveNow(silent = true)
    }

    fun setMoveInput(dx: Float, dy: Float) {
        moveInputX = dx
        moveInputY = dy
        if (abs(dx) > 0.1f || abs(dy) > 0.1f) {
            _uiState.update {
                it.copy(player = it.player.copy(walkTargetX = null, walkTargetY = null, targetPlotId = null))
            }
        }
    }

    private fun stepSimulation(realDt: Float) {
        var sfxToPlay: SfxEvent? = null
        _uiState.update { state ->
            sfxToPlay = null
            val timeTick = TimeManager.advance(state.time, realDt)
            val simDt = if (state.time.isPaused) 0f else realDt * state.time.speedMultiplier
            val currentSeason = timeTick.time.season

            // 1. Update player movement & action animation
            var player = state.player.copy(
                animTimer = state.player.animTimer + realDt,
                actionTimer = (state.player.actionTimer - realDt).coerceAtLeast(0f),
            )
            if (player.actionTimer <= 0f && player.actionAnim != null) {
                player = player.copy(actionAnim = null)
            }

            var plots = state.plots
            var seeds = state.seedInventory
            var storage = state.cropStorage
            var money = state.money
            var totalEarned = state.totalEarned
            var totalHarvested = state.totalHarvested
            var orders = state.orders
            val feedback = state.feedback.toMutableList()
            val particles = state.particles.toMutableList()
            var harvestStreak = state.harvestStreak
            var harvestStreakTimer = (state.harvestStreakTimer - realDt).coerceAtLeast(0f)
            if (harvestStreakTimer <= 0f) harvestStreak = 0
            var statusBanner = state.statusBanner
            var statusBannerAge = state.statusBannerAge

            if (statusBanner != null) {
                statusBannerAge += realDt
                if (statusBannerAge > 2.8f) {
                    statusBanner = null
                    statusBannerAge = 0f
                }
            }

            if (timeTick.newDayStarted) {
                val hotName = timeTick.time.hotCrop.displayName
                val newSeason = timeTick.time.season
                orders = generateDailyOrders(timeTick.time.day, newSeason)
                val msg = when (timeTick.time.weather) {
                    WeatherType.RAINY -> "${newSeason.label} Day ${timeTick.time.day} • Rain! Hot: $hotName (1.5×) • New Orders"
                    WeatherType.BREEZE -> "${newSeason.label} Day ${timeTick.time.day} • Breezy • Hot: $hotName (1.5×) • New Orders"
                    WeatherType.SUNNY -> "${newSeason.label} Day ${timeTick.time.day} • Sunny • Hot: $hotName (1.5×) • New Orders"
                }
                statusBanner = msg
                statusBannerAge = 0f
            }

            // Player speed scales smoothly with Speed Boots upgrade!
            val playerSpeed = state.upgrades.playerWalkSpeed
            val jx = moveInputX
            val jy = moveInputY
            if (abs(jx) > 0.08f || abs(jy) > 0.08f) {
                val len = hypot(jx, jy).coerceAtLeast(1f)
                val nx = player.x + (jx / len) * playerSpeed * realDt
                val ny = player.y + (jy / len) * playerSpeed * realDt
                val finalX = if (FarmManager.isWalkable(nx, player.y)) nx else player.x
                val finalY = if (FarmManager.isWalkable(player.x, ny)) ny else player.y
                player = player.copy(
                    x = finalX,
                    y = finalY,
                    facingRight = if (abs(jx) > 0.08f) jx >= 0f else player.facingRight,
                    facingBack = jy < -0.45f && abs(jx) < 0.55f,
                    isMoving = true,
                )
            } else if (player.walkTargetX != null && player.walkTargetY != null) {
                val dx = player.walkTargetX - player.x
                val dy = player.walkTargetY - player.y
                val dist = hypot(dx, dy)
                if (dist <= 22f) {
                    val arrivedPlotId = player.targetPlotId
                    player = player.copy(walkTargetX = null, walkTargetY = null, targetPlotId = null, isMoving = false)
                    if (arrivedPlotId != null) {
                        val actionPair = applyPlayerPlotAction(
                            state.copy(
                                player = player,
                                plots = plots,
                                seedInventory = seeds,
                                cropStorage = storage,
                                money = money,
                                totalEarned = totalEarned,
                                totalHarvested = totalHarvested,
                                feedback = feedback,
                                particles = particles,
                                harvestStreak = harvestStreak,
                                harvestStreakTimer = harvestStreakTimer,
                            ),
                            arrivedPlotId
                        )
                        val res = actionPair.first
                        sfxToPlay = actionPair.second
                        player = res.player
                        plots = res.plots
                        seeds = res.seedInventory
                        storage = res.cropStorage
                        money = res.money
                        totalEarned = res.totalEarned
                        totalHarvested = res.totalHarvested
                        feedback.clear()
                        feedback.addAll(res.feedback)
                        particles.clear()
                        particles.addAll(res.particles)
                        harvestStreak = res.harvestStreak
                        harvestStreakTimer = res.harvestStreakTimer
                        if (res.statusBanner != null && res.statusBanner != state.statusBanner) {
                            statusBanner = res.statusBanner
                            statusBannerAge = 0f
                        }
                    }
                } else {
                    val step = (playerSpeed * realDt).coerceAtMost(dist)
                    val nx = player.x + (dx / dist) * step
                    val ny = player.y + (dy / dist) * step
                    player = player.copy(
                        x = if (FarmManager.isWalkable(nx, ny)) nx else nx.coerceIn(90f, FarmManager.WORLD_WIDTH - 90f),
                        y = if (FarmManager.isWalkable(nx, ny)) ny else ny.coerceIn(220f, FarmManager.WORLD_HEIGHT - 110f),
                        facingRight = if (abs(dx) > 3f) dx >= 0f else player.facingRight,
                        facingBack = dy < -0.5f * dist && abs(dx) < 0.55f * dist,
                        isMoving = true,
                    )
                }
            } else {
                player = player.copy(isMoving = false)
            }

            // 2. Advance crops independently using game clock (+ Seasons + Greenhouse + Auto-Sprinkler!)
            if (simDt > 0f) {
                plots = plots.map { plot ->
                    if (plot.zone in state.unlockedZones) {
                        CropManager.advancePlot(
                            plot = plot,
                            gameDeltaSec = simDt,
                            weather = timeTick.time.weather,
                            season = currentSeason,
                            sprinklerActive = state.upgrades.sprinklerUnlocked,
                            growthMultiplier = state.upgrades.growthSpeedMultiplier,
                        )
                    } else plot
                }
            }

            // 3. Advance autonomous workers (crop zone-balanced + dedicated Cow/Chicken Farm caretakers!)
            var feedMap = state.feedInventory.toMutableMap()
            var prodStorage = state.productStorage.toMutableMap()
            var livestockList = state.livestock.toMutableList()
            var cowTrough = state.cowTroughFood
            var chickenTrough = state.chickenTroughFood

            val workers = if (simDt > 0f && state.workers.isNotEmpty()) {
                val plotMap = plots.associateBy { it.id }.toMutableMap()
                val zoneAssignments = WorkerAI.computeZoneAssignments(state.workers, state.unlockedZones)
                val reserved = state.workers.filter { !it.roleMode.isLivestockRole }.mapNotNull { it.targetPlotId }.toMutableSet()
                val reservedLivestock = state.workers.filter { it.roleMode.isLivestockRole }.mapNotNull { it.targetPlotId }.toMutableSet()
                val activeZoneCounts = mutableMapOf<LandZone, Int>()
                for (w in state.workers) {
                    if (w.roleMode.isLivestockRole) continue
                    val tz = w.targetPlotId?.let { plotMap[it]?.zone }
                    if (tz != null) activeZoneCounts[tz] = (activeZoneCounts[tz] ?: 0) + 1
                }

                val liveWorkers = state.workers.toMutableList()
                val seedMap = seeds.toMutableMap()
                val storageMap = storage.toMutableMap()

                for (i in liveWorkers.indices) {
                    val worker = liveWorkers[i]
                    if (worker.roleMode.isLivestockRole) {
                        val lres = WorkerAI.updateLivestockWorker(
                            worker = worker,
                            allWorkers = liveWorkers,
                            livestock = livestockList,
                            feedInventory = feedMap,
                            cowTroughFood = cowTrough,
                            chickenTroughFood = chickenTrough,
                            reservedLivestockIds = reservedLivestock,
                            deltaSec = simDt.coerceAtMost(0.18f),
                            speedBonus = state.upgrades.workerSpeedBonus,
                        )
                        liveWorkers[i] = lres.worker
                        when (val act = lres.livestockAction) {
                            is WorkerAI.LivestockAction.RefillTrough -> {
                                val avail = feedMap[act.feed] ?: 0
                                if (avail > 0) {
                                    if (avail - 1 <= 0) feedMap.remove(act.feed) else feedMap[act.feed] = avail - 1
                                    if (act.isCow) {
                                        cowTrough = (cowTrough + act.feed.troughFill).coerceAtMost(100f)
                                        feedback += FloatingFeedback(nextFeedbackId++, "+${act.feed.displayName}", FarmManager.COW_TROUGH_X, FarmManager.COW_TROUGH_Y - 38f, kind = FeedbackKind.PLANT)
                                    } else {
                                        chickenTrough = (chickenTrough + act.feed.troughFill).coerceAtMost(100f)
                                        feedback += FloatingFeedback(nextFeedbackId++, "+${act.feed.displayName}", FarmManager.CHICKEN_TROUGH_X, FarmManager.CHICKEN_TROUGH_Y - 38f, kind = FeedbackKind.PLANT)
                                    }
                                }
                            }
                            is WorkerAI.LivestockAction.FeedAnimal -> {
                                val avail = feedMap[act.feed] ?: 0
                                val aIdx = livestockList.indexOfFirst { it.id == act.animalId }
                                if (avail > 0 && aIdx >= 0) {
                                    if (avail - 1 <= 0) feedMap.remove(act.feed) else feedMap[act.feed] = avail - 1
                                    val a = livestockList[aIdx]
                                    livestockList[aIdx] = a.copy(hunger = (a.hunger + act.feed.nutrition).coerceAtMost(1f))
                                    feedback += FloatingFeedback(nextFeedbackId++, "Fed ${a.name}!", a.x, a.y - 46f, kind = FeedbackKind.PLANT)
                                }
                            }
                            is WorkerAI.LivestockAction.CollectProduct -> {
                                val aIdx = livestockList.indexOfFirst { it.id == act.animalId }
                                if (aIdx >= 0 && livestockList[aIdx].productReady) {
                                    val a = livestockList[aIdx]
                                    val prod = a.kind.product
                                    val doubleChance = when (state.upgrades.barnLevel) { 1 -> 0f; 2 -> 0.25f; else -> 0.50f }
                                    val qty = if (Random.nextFloat() < doubleChance) 2 else 1
                                    livestockList[aIdx] = a.copy(productProgress = 0f)
                                    particles.addAll(spawnParticles(a.x, a.y - 28f, ParticleKind.SPARKLE, 7))
                                    if (state.settings.autoSellEnabled) {
                                        val earned = state.effectiveProductPrice(prod) * qty
                                        money += earned
                                        totalEarned += earned
                                        feedback += FloatingFeedback(nextFeedbackId++, "+${earned}g ${prod.displayName}", a.x, a.y - 52f, kind = FeedbackKind.GOLD)
                                    } else {
                                        prodStorage[prod] = (prodStorage[prod] ?: 0) + qty
                                        feedback += FloatingFeedback(nextFeedbackId++, "+$qty ${prod.displayName}", a.x, a.y - 52f, kind = FeedbackKind.HARVEST)
                                    }
                                }
                            }
                            null -> {}
                        }
                        continue
                    }

                    val homeZone = zoneAssignments[worker.id] ?: LandZone.STARTER
                    val res = WorkerAI.updateWorker(
                        worker = worker,
                        allWorkers = liveWorkers,
                        plots = plotMap.values.toList(),
                        unlockedZones = state.unlockedZones,
                        assignedHomeZone = homeZone,
                        activeZoneCounts = activeZoneCounts,
                        seedInventory = seedMap,
                        preferredSeed = player.selectedSeed,
                        reservedPlotIds = reserved,
                        deltaSec = simDt.coerceAtMost(0.18f),
                        speedBonus = state.upgrades.workerSpeedBonus,
                    )
                    liveWorkers[i] = res.worker

                    when (val action = res.plotAction) {
                        is WorkerAI.PlotAction.Water -> {
                            plotMap[action.plotId]?.let { p ->
                                plotMap[action.plotId] = CropManager.waterPlot(p)
                                feedback += FloatingFeedback(nextFeedbackId++, "Watered", p.x, p.y - 36f, kind = FeedbackKind.WATER)
                                particles.addAll(spawnParticles(p.x, p.y - 10f, ParticleKind.WATER_DROP, 6))
                            }
                        }
                        is WorkerAI.PlotAction.Harvest -> {
                            plotMap[action.plotId]?.let { p ->
                                var nextPlot = CropManager.harvestPlot(p)
                                totalHarvested += 1
                                if (state.settings.autoReplantEnabled) {
                                    val haveSeed = (seedMap[action.crop] ?: 0) > 0
                                    if (haveSeed) {
                                        val left = (seedMap[action.crop] ?: 1) - 1
                                        if (left <= 0) seedMap.remove(action.crop) else seedMap[action.crop] = left
                                        nextPlot = CropManager.plantSeed(nextPlot, action.crop)
                                    } else if (state.settings.autoBuySeedsEnabled && money >= action.crop.seedPrice) {
                                        money -= action.crop.seedPrice
                                        nextPlot = CropManager.plantSeed(nextPlot, action.crop)
                                    }
                                }
                                plotMap[action.plotId] = nextPlot
                                feedback += FloatingFeedback(nextFeedbackId++, "+1 ${action.crop.displayName}", p.x, p.y - 40f, kind = FeedbackKind.HARVEST)
                                particles.addAll(spawnParticles(p.x, p.y - 14f, ParticleKind.SPARKLE, 7))
                            }
                        }
                        is WorkerAI.PlotAction.Plant -> {
                            val avail = seedMap[action.crop] ?: 0
                            if (avail > 0) {
                                plotMap[action.plotId]?.let { p ->
                                    plotMap[action.plotId] = CropManager.plantSeed(p, action.crop)
                                    val left = avail - 1
                                    if (left <= 0) seedMap.remove(action.crop) else seedMap[action.crop] = left
                                    feedback += FloatingFeedback(nextFeedbackId++, "Planted", p.x, p.y - 34f, kind = FeedbackKind.PLANT)
                                    particles.addAll(spawnParticles(p.x, p.y, ParticleKind.DIRT_PUFF, 5))
                                }
                            }
                        }
                        null -> {}
                    }

                    res.depositedCrop?.let { crop ->
                        val depot = WorkerAI.dropOffDepotForWorker(worker.id, homeZone)
                        if (state.settings.autoSellEnabled) {
                            val sellVal = state.copy(time = timeTick.time).effectiveSellPrice(crop)
                            money += sellVal
                            totalEarned += sellVal
                            feedback += FloatingFeedback(nextFeedbackId++, "+${sellVal}g", depot.x, depot.y - 50f, kind = FeedbackKind.GOLD)
                            particles.addAll(spawnParticles(depot.x, depot.y - 26f, ParticleKind.COIN_DOT, 5))
                        } else {
                            storageMap[crop] = (storageMap[crop] ?: 0) + 1
                            feedback += FloatingFeedback(nextFeedbackId++, "Stored ${crop.displayName}", depot.x, depot.y - 46f, kind = FeedbackKind.INFO)
                        }
                    }
                }
                plots = plots.map { plotMap[it.id] ?: it }
                seeds = seedMap
                storage = storageMap
                liveWorkers
            } else {
                state.workers
            }

            // 4. Advance ambient farm animals & dedicated livestock (hunger drain, trough auto-eat, Milk/Egg production)
            val animals = if (simDt > 0f) {
                state.animals.map { advanceAnimal(it, realDt, simDt, state.upgrades.animalSpeedMultiplier) }
            } else state.animals

            if (simDt > 0f) {
                for (i in livestockList.indices) {
                    var a = livestockList[i]
                    val isCow = a.kind == LivestockKind.COW
                    var hunger = (a.hunger - simDt * a.kind.hungerDrainPerSec).coerceAtLeast(0f)
                    if (hunger < 0.52f) {
                        if (isCow && cowTrough >= 14f) {
                            cowTrough = (cowTrough - 14f).coerceAtLeast(0f)
                            hunger = 1f
                        } else if (!isCow && chickenTrough >= 10f) {
                            chickenTrough = (chickenTrough - 10f).coerceAtLeast(0f)
                            hunger = 1f
                        }
                    }
                    val prodMult = state.upgrades.animalSpeedMultiplier * (if (isCow) 1f + (state.cowFarmLevel - 1) * 0.25f else 1f + (state.chickenFarmLevel - 1) * 0.25f)
                    val nextProd = if (hunger > 0.15f && !a.productReady) {
                        (a.productProgress + (simDt * prodMult) / a.kind.produceIntervalSec).coerceAtMost(1f)
                    } else a.productProgress

                    val dx = a.targetX - a.x
                    val dy = a.targetY - a.y
                    val dist = hypot(dx, dy)
                    a = if (dist < 6f) {
                        val wait = a.waitTimer - realDt
                        if (wait <= 0f) {
                            val minX = if (isCow) FarmManager.COW_PASTURE_MIN_X else FarmManager.CHICKEN_PASTURE_MIN_X
                            val maxX = if (isCow) FarmManager.COW_PASTURE_MAX_X else FarmManager.CHICKEN_PASTURE_MAX_X
                            val minY = if (isCow) FarmManager.COW_PASTURE_MIN_Y else FarmManager.CHICKEN_PASTURE_MIN_Y
                            val maxY = if (isCow) FarmManager.COW_PASTURE_MAX_Y else FarmManager.CHICKEN_PASTURE_MAX_Y
                            a.copy(
                                targetX = minX + Random.nextFloat() * (maxX - minX),
                                targetY = minY + Random.nextFloat() * (maxY - minY),
                                waitTimer = 2.0f + Random.nextFloat() * 3.5f,
                                hunger = hunger,
                                productProgress = nextProd,
                            )
                        } else {
                            a.copy(waitTimer = wait, hunger = hunger, productProgress = nextProd)
                        }
                    } else {
                        val spd = (if (isCow) 22f else 30f) * realDt
                        a.copy(
                            x = a.x + (dx / dist) * spd,
                            y = a.y + (dy / dist) * spd,
                            facingRight = if (abs(dx) > 2f) dx >= 0f else a.facingRight,
                            hopPhase = a.hopPhase + realDt * (if (isCow) 4.5f else 6.8f),
                            hunger = hunger,
                            productProgress = nextProd,
                        )
                    }
                    livestockList[i] = a
                }
            }

            // 5. Update floating popups & particles
            val aliveFeedback = feedback.mapNotNull { fb ->
                val age = fb.age + realDt
                if (age >= fb.duration) null else fb.copy(age = age, y = fb.y - realDt * 34f)
            }.takeLast(20)

            val aliveParticles = particles.mapNotNull { pt ->
                val age = pt.age + realDt
                if (age >= pt.maxAge) null
                else pt.copy(
                    age = age,
                    x = pt.x + pt.vx * realDt,
                    y = pt.y + pt.vy * realDt,
                    vy = pt.vy + (if (pt.kind == ParticleKind.WATER_DROP || pt.kind == ParticleKind.DIRT_PUFF) 190f * realDt else 40f * realDt),
                )
            }.takeLast(72)

            // 6. Smooth camera follow player when enabled
            val cam = if (state.camera.followPlayer) {
                val lerp = (realDt * 6.5f).coerceIn(0f, 1f)
                state.camera.copy(
                    x = (state.camera.x + (player.x - state.camera.x) * lerp).coerceIn(320f, FarmManager.WORLD_WIDTH - 320f),
                    y = (state.camera.y + (player.y - 30f - state.camera.y) * lerp).coerceIn(260f, FarmManager.WORLD_HEIGHT - 220f),
                )
            } else state.camera

            state.copy(
                money = money,
                totalEarned = totalEarned,
                totalHarvested = totalHarvested,
                player = player,
                time = timeTick.time,
                camera = cam,
                plots = plots,
                workers = workers,
                seedInventory = seeds,
                cropStorage = storage,
                productStorage = prodStorage,
                feedInventory = feedMap,
                livestock = livestockList,
                cowTroughFood = cowTrough,
                chickenTroughFood = chickenTrough,
                orders = orders,
                animals = animals,
                feedback = aliveFeedback,
                particles = aliveParticles,
                harvestStreak = harvestStreak,
                harvestStreakTimer = harvestStreakTimer,
                statusBanner = statusBanner,
                statusBannerAge = statusBannerAge,
                tickNonce = state.tickNonce + 1,
                animTimeSec = state.animTimeSec + realDt,
            )
        }
        sfxToPlay?.let { triggerSfx(it) }
    }

    private fun advanceAnimal(a: AmbientAnimal, moveDt: Float, simDt: Float, speedMult: Float): AmbientAnimal {
        val nextProgress = if (a.product != null && !a.productReady) {
            (a.productProgress + (simDt * speedMult) / a.product.produceIntervalSec).coerceAtMost(1f)
        } else a.productProgress

        val dx = a.targetX - a.x
        val dy = a.targetY - a.y
        val dist = hypot(dx, dy)
        if (dist < 6f) {
            val wait = a.waitTimer - moveDt
            return if (wait <= 0f) {
                val angle = Random.nextFloat() * 6.283f
                val r = 18f + Random.nextFloat() * a.wanderRadius
                a.copy(
                    targetX = a.homeX + cos(angle) * r,
                    targetY = a.homeY + sin(angle) * r * 0.65f,
                    waitTimer = 2.0f + Random.nextFloat() * 3.5f,
                    productProgress = nextProgress,
                )
            } else {
                a.copy(waitTimer = wait, productProgress = nextProgress)
            }
        }
        val spd = 24f * moveDt
        return a.copy(
            x = a.x + (dx / dist) * spd,
            y = a.y + (dy / dist) * spd,
            facingRight = if (abs(dx) > 2f) dx >= 0f else a.facingRight,
            hopPhase = a.hopPhase + moveDt * 5f,
            productProgress = nextProgress,
        )
    }

    // ---------- Player Interactions ----------

    fun onWorldTap(worldX: Float, worldY: Float) {
        val state = _uiState.value
        if (state.activePanel != ActivePanel.NONE) return

        // 0. Handle custom Remove/Refund mode!
        if (state.removeModeEnabled) {
            removeAtWorldPoint(worldX, worldY)
            return
        }

        // 0b. Handle custom soil plot brush placement!
        state.pendingPlotBrush?.let { brush ->
            placeCustomPlotsAt(brush, worldX, worldY)
            return
        }

        // 0c. Handle building / house / decor placement mode!
        state.pendingDecor?.let { decor ->
            placePendingDecorAt(decor, worldX, worldY)
            return
        }

        // 1. Check tapped livestock animal (collect Milk/Egg if ready, feed if hungry!)
        val tappedLivestock = state.livestock.firstOrNull {
            hypot(it.x - worldX, (it.y - 26f) - worldY) < 58f
        }
        if (tappedLivestock != null) {
            if (tappedLivestock.productReady) {
                collectLivestockProduct(tappedLivestock.id)
                return
            } else if (tappedLivestock.isHungry) {
                feedLivestock(tappedLivestock.id)
                return
            }
        }

        // 1b. Check tapped ambient animal with ready product (Egg / Milk / Wool)
        val readyAnimal = state.animals.firstOrNull {
            it.productReady && hypot(it.x - worldX, (it.y - 26f) - worldY) < 60f
        }
        if (readyAnimal != null) {
            collectAnimalProduct(readyAnimal.id)
            return
        }

        // 2. Check tapped soil plot
        val tappedPlot = state.plots.minByOrNull { hypot(it.x - worldX, it.y - worldY) }
            ?.takeIf { hypot(it.x - worldX, it.y - worldY) < 54f }

        if (tappedPlot != null) {
            if (tappedPlot.zone !in state.unlockedZones) {
                openPanel(ActivePanel.UPGRADES)
                return
            }
            val distToPlayer = hypot(tappedPlot.x - state.player.x, tappedPlot.y - state.player.y)
            _uiState.update { it.copy(selectedPlotId = tappedPlot.id) }
            if (distToPlayer <= 165f) {
                var sfx: SfxEvent? = null
                _uiState.update {
                    val pair = applyPlayerPlotAction(it, tappedPlot.id)
                    sfx = pair.second
                    pair.first
                }
                sfx?.let { triggerSfx(it) }
            } else {
                _uiState.update {
                    it.copy(
                        player = it.player.copy(
                            walkTargetX = tappedPlot.x,
                            walkTargetY = tappedPlot.y + 20f,
                            targetPlotId = tappedPlot.id,
                        )
                    )
                }
            }
            return
        }

        // 3. Check tapped locked expansion zone sign
        for (zone in LandZone.entries) {
            if (zone !in state.unlockedZones && hypot(zone.centerX - worldX, zone.centerY - worldY) < 110f) {
                openPanel(ActivePanel.UPGRADES)
                return
            }
        }

        // 4. Check tapped interactive building (handcrafted or player-placed!)
        val tappedBuilding = state.props.firstOrNull { prop ->
            prop.interactivePanel != ActivePanel.NONE &&
                abs(worldX - prop.x) < prop.width * 0.48f &&
                worldY in (prop.y - prop.height * 0.92f)..(prop.y + 20f)
        }
        if (tappedBuilding != null) {
            openPanel(tappedBuilding.interactivePanel)
            return
        }
        val tappedPlacedBuilding = state.placedDecor.lastOrNull { placed ->
            val cat = DecorCatalog.fromId(placed.decorId) ?: return@lastOrNull false
            cat.interactivePanel != ActivePanel.NONE &&
                abs(worldX - placed.x) < cat.width * 0.48f &&
                worldY in (placed.y - cat.width * cat.heightRatio * 0.92f)..(placed.y + 20f)
        }
        if (tappedPlacedBuilding != null) {
            val cat = DecorCatalog.fromId(tappedPlacedBuilding.decorId)
            if (cat != null && cat.interactivePanel != ActivePanel.NONE) {
                openPanel(cat.interactivePanel)
                return
            }
        }

        // 5. Otherwise gently walk to tapped spot
        _uiState.update {
            it.copy(
                selectedPlotId = null,
                player = it.player.copy(
                    walkTargetX = worldX.coerceIn(110f, FarmManager.WORLD_WIDTH - 110f),
                    walkTargetY = worldY.coerceIn(240f, FarmManager.WORLD_HEIGHT - 120f),
                    targetPlotId = null,
                )
            )
        }
    }

    private fun collectAnimalProduct(animalId: Int) {
        var collected = false
        _uiState.update { state ->
            collected = false
            val idx = state.animals.indexOfFirst { it.id == animalId }
            if (idx < 0) return@update state
            val animal = state.animals[idx]
            val product = animal.product ?: return@update state
            if (!animal.productReady) return@update state

            collected = true
            val doubleChance = when (state.upgrades.barnLevel) {
                1 -> 0f
                2 -> 0.25f
                else -> 0.50f
            }
            val qty = if (Random.nextFloat() < doubleChance) 2 else 1
            val updatedAnimals = state.animals.toMutableList()
            updatedAnimals[idx] = animal.copy(productProgress = 0f)

            val fb = state.feedback.toMutableList()
            val pts = state.particles.toMutableList()
            pts.addAll(spawnParticles(animal.x, animal.y - 28f, ParticleKind.SPARKLE, 8))

            val xpPair = EconomyManager.addXp(state.player.xp, state.player.level, 8 * qty)
            var money = state.money
            var totalEarned = state.totalEarned
            val prodStorage = state.productStorage.toMutableMap()

            if (state.settings.autoSellEnabled) {
                val earned = state.effectiveProductPrice(product) * qty
                money += earned
                totalEarned += earned
                pts.addAll(spawnParticles(animal.x, animal.y - 36f, ParticleKind.COIN_DOT, 6))
                fb += FloatingFeedback(
                    nextFeedbackId++,
                    if (qty > 1) "2× ${product.displayName} +${earned}g!" else "+${earned}g!",
                    animal.x,
                    animal.y - 52f,
                    kind = if (qty > 1) FeedbackKind.BONUS else FeedbackKind.GOLD,
                )
            } else {
                prodStorage[product] = (prodStorage[product] ?: 0) + qty
                fb += FloatingFeedback(
                    nextFeedbackId++,
                    if (qty > 1) "2× ${product.displayName}!" else "+1 ${product.displayName}",
                    animal.x,
                    animal.y - 52f,
                    kind = if (qty > 1) FeedbackKind.BONUS else FeedbackKind.HARVEST,
                )
            }

            state.copy(
                money = money,
                totalEarned = totalEarned,
                player = state.player.copy(xp = xpPair.first, level = xpPair.second),
                animals = updatedAnimals,
                productStorage = prodStorage,
                feedback = fb,
                particles = pts,
            )
        }
        if (collected) {
            sound.playHarvest()
            saveNow(silent = true)
        }
    }

    private fun applyPlayerPlotAction(state: GameUiState, plotId: Int): Pair<GameUiState, SfxEvent?> {
        val idx = state.plots.indexOfFirst { it.id == plotId }
        if (idx < 0) return state to null
        val plot = state.plots[idx]
        if (plot.zone !in state.unlockedZones) return state to null

        val tool = state.player.selectedTool
        val plots = state.plots.toMutableList()
        val seeds = state.seedInventory.toMutableMap()
        val storage = state.cropStorage.toMutableMap()
        val fb = state.feedback.toMutableList()
        val pts = state.particles.toMutableList()
        var money = state.money
        var totalEarned = state.totalEarned
        var totalHarvested = state.totalHarvested
        var xp = state.player.xp
        var level = state.player.level
        var streak = state.harvestStreak
        var streakTimer = state.harvestStreakTimer
        var actionAnim: ToolType? = null
        var banner: String? = null
        var sfx: SfxEvent? = null

        val doHarvest = plot.stage == GrowthStage.MATURE && (tool == ToolType.SMART || tool == ToolType.HARVEST)
        val doWater = plot.cropType != null && !plot.watered && plot.stage != GrowthStage.MATURE && (tool == ToolType.SMART || tool == ToolType.WATER)
        val doPlant = plot.stage == GrowthStage.EMPTY && (tool == ToolType.SMART || tool == ToolType.PLANT)

        when {
            doHarvest -> {
                val crop = plot.cropType ?: return state to null
                var nextPlot = CropManager.harvestPlot(plot)
                val bonusDouble = Random.nextFloat() < state.upgrades.doubleHarvestChance
                val yieldQty = if (bonusDouble) 2 else 1
                totalHarvested += yieldQty
                streak += 1
                streakTimer = 4.2f
                actionAnim = ToolType.HARVEST
                sfx = SfxEvent.HARVEST
                val xpPair = EconomyManager.addXp(xp, level, crop.xpReward * yieldQty)
                xp = xpPair.first
                level = xpPair.second
                pts.addAll(spawnParticles(plot.x, plot.y - 16f, ParticleKind.SPARKLE, if (bonusDouble) 12 else 8))
                if (state.settings.autoSellEnabled) {
                    val unitVal = state.effectiveSellPrice(crop)
                    val earned = unitVal * yieldQty
                    money += earned
                    totalEarned += earned
                    val txt = if (bonusDouble) "2× BONUS +${earned}g!" else "+${earned}g"
                    fb += FloatingFeedback(nextFeedbackId++, txt, plot.x, plot.y - 44f, kind = if (bonusDouble) FeedbackKind.BONUS else FeedbackKind.GOLD)
                    pts.addAll(spawnParticles(plot.x, plot.y - 24f, ParticleKind.COIN_DOT, 6))
                } else {
                    storage[crop] = (storage[crop] ?: 0) + yieldQty
                    val txt = when {
                        bonusDouble -> "2× ${crop.displayName}!"
                        streak >= 3 -> "+1 ${crop.displayName} (${streak}×!)"
                        else -> "+1 ${crop.displayName}"
                    }
                    fb += FloatingFeedback(nextFeedbackId++, txt, plot.x, plot.y - 44f, kind = if (bonusDouble) FeedbackKind.BONUS else FeedbackKind.HARVEST)
                }

                // Auto-Replant (+ optional Auto-Buy Seeds)
                if (state.settings.autoReplantEnabled) {
                    val haveSeed = (seeds[crop] ?: 0) > 0
                    if (haveSeed) {
                        val left = (seeds[crop] ?: 1) - 1
                        if (left <= 0) seeds.remove(crop) else seeds[crop] = left
                        nextPlot = CropManager.plantSeed(nextPlot, crop)
                        fb += FloatingFeedback(nextFeedbackId++, "Replanted", plot.x, plot.y - 24f, kind = FeedbackKind.PLANT)
                    } else if (state.settings.autoBuySeedsEnabled && money >= crop.seedPrice) {
                        money -= crop.seedPrice
                        nextPlot = CropManager.plantSeed(nextPlot, crop)
                        fb += FloatingFeedback(nextFeedbackId++, "Auto -${crop.seedPrice}g", plot.x, plot.y - 24f, kind = FeedbackKind.PLANT)
                    }
                }
                plots[idx] = nextPlot
            }
            doWater -> {
                plots[idx] = CropManager.waterPlot(plot)
                pts.addAll(spawnParticles(plot.x, plot.y - 10f, ParticleKind.WATER_DROP, 9))
                var extraWatered = 0
                if (state.upgrades.splashWaterCount > 0) {
                    val range = state.upgrades.splashWaterRange
                    val candidates = plots.indices
                        .filter { i ->
                            i != idx &&
                                plots[i].zone in state.unlockedZones &&
                                plots[i].cropType != null &&
                                !plots[i].watered &&
                                plots[i].stage != GrowthStage.MATURE &&
                                hypot(plots[i].x - plot.x, plots[i].y - plot.y) <= range
                        }
                        .take(state.upgrades.splashWaterCount)
                    for (ci in candidates) {
                        val cp = plots[ci]
                        plots[ci] = CropManager.waterPlot(cp)
                        pts.addAll(spawnParticles(cp.x, cp.y - 8f, ParticleKind.WATER_DROP, 6))
                        extraWatered += 1
                    }
                }
                actionAnim = ToolType.WATER
                sfx = SfxEvent.WATER
                val label = if (extraWatered > 0) "Splash +${extraWatered + 1}!" else "Watered!"
                fb += FloatingFeedback(nextFeedbackId++, label, plot.x, plot.y - 38f, kind = FeedbackKind.WATER)
            }
            doPlant -> {
                val desired = state.player.selectedSeed
                val seedToUse = if ((seeds[desired] ?: 0) > 0) desired else WorkerAI.chooseSeed(seeds, desired)
                if (seedToUse != null) {
                    plots[idx] = CropManager.plantSeed(plot, seedToUse)
                    val left = (seeds[seedToUse] ?: 1) - 1
                    if (left <= 0) seeds.remove(seedToUse) else seeds[seedToUse] = left
                    actionAnim = ToolType.PLANT
                    sfx = SfxEvent.PLANT
                    pts.addAll(spawnParticles(plot.x, plot.y + 4f, ParticleKind.DIRT_PUFF, 7))
                    fb += FloatingFeedback(nextFeedbackId++, "Planted ${seedToUse.displayName}", plot.x, plot.y - 38f, kind = FeedbackKind.PLANT)
                } else {
                    banner = "Out of seeds! Visit the Shop to buy more."
                }
            }
            plot.cropType != null && plot.watered && plot.stage != GrowthStage.MATURE -> {
                val pct = (plot.progress * 100f).toInt()
                val seasonTag = if (plot.cropType.preferredSeason == state.time.season) " ★" else ""
                fb += FloatingFeedback(nextFeedbackId++, "${plot.cropType.displayName} $pct%$seasonTag", plot.x, plot.y - 36f, kind = FeedbackKind.INFO)
            }
        }

        return state.copy(
            money = money,
            totalEarned = totalEarned,
            totalHarvested = totalHarvested,
            player = state.player.copy(
                xp = xp,
                level = level,
                facingRight = plot.x >= state.player.x,
                actionAnim = actionAnim ?: state.player.actionAnim,
                actionTimer = if (actionAnim != null) 0.42f else state.player.actionTimer,
            ),
            plots = plots,
            seedInventory = seeds,
            cropStorage = storage,
            feedback = fb,
            particles = pts,
            harvestStreak = streak,
            harvestStreakTimer = streakTimer,
            statusBanner = banner ?: state.statusBanner,
            statusBannerAge = if (banner != null) 0f else state.statusBannerAge,
        ) to sfx
    }

    fun interactNearestPlot() {
        val state = _uiState.value
        // Check if any ready animal is nearby first
        val readyAnimal = state.animals.firstOrNull { it.productReady }
        if (readyAnimal != null && state.matureCount == 0 && state.dryCount == 0) {
            collectAnimalProduct(readyAnimal.id)
            return
        }
        val nearest = state.plots
            .filter { it.zone in state.unlockedZones }
            .minByOrNull { hypot(it.x - state.player.x, it.y - state.player.y) }
            ?: return
        if (hypot(nearest.x - state.player.x, nearest.y - state.player.y) < 165f) {
            var sfx: SfxEvent? = null
            _uiState.update {
                val pair = applyPlayerPlotAction(it, nearest.id)
                sfx = pair.second
                pair.first
            }
            sfx?.let { triggerSfx(it) }
        } else {
            onWorldTap(nearest.x, nearest.y)
        }
    }

    // ---------- Build Mode: Custom Plots, Houses, Barns & Decorations ----------

    fun startPlacingPlots(brush: PlotBrush) {
        if (_uiState.value.money < brush.cost) {
            _uiState.update { it.copy(statusBanner = "Need ${brush.cost - it.money}g more for ${brush.title}", statusBannerAge = 0f) }
            return
        }
        sound.playTap()
        _uiState.update {
            it.copy(
                activePanel = ActivePanel.NONE,
                pendingDecor = null,
                pendingPlotBrush = brush,
                removeModeEnabled = false,
                statusBanner = "Tap open grass to place ${brush.title} (${brush.cost}g)",
                statusBannerAge = 0f,
            )
        }
    }

    fun startPlacingDecor(decor: DecorCatalog) {
        if (_uiState.value.money < decor.cost) {
            _uiState.update { it.copy(statusBanner = "Need ${decor.cost - it.money}g more for ${decor.title}", statusBannerAge = 0f) }
            return
        }
        sound.playTap()
        _uiState.update {
            it.copy(
                activePanel = ActivePanel.NONE,
                pendingDecor = decor,
                pendingPlotBrush = null,
                removeModeEnabled = false,
                statusBanner = "Tap open land to place ${decor.title} (${decor.cost}g)",
                statusBannerAge = 0f,
            )
        }
    }

    fun toggleRemoveMode() {
        sound.playTap()
        _uiState.update {
            val next = !it.removeModeEnabled
            it.copy(
                activePanel = ActivePanel.NONE,
                pendingDecor = null,
                pendingPlotBrush = null,
                removeModeEnabled = next,
                statusBanner = if (next) "Tap any placed house, decor, or custom plot to remove (50% refund)" else null,
                statusBannerAge = 0f,
            )
        }
    }

    fun cancelPlacingDecor() {
        sound.playTap()
        _uiState.update { it.copy(pendingDecor = null, pendingPlotBrush = null, removeModeEnabled = false, statusBanner = null) }
    }

    private fun placeCustomPlotsAt(brush: PlotBrush, worldX: Float, worldY: Float) {
        var placed = false
        _uiState.update { state ->
            placed = false
            if (state.money < brush.cost) {
                return@update state.copy(pendingPlotBrush = null, statusBanner = "Not enough coins!", statusBannerAge = 0f)
            }
            val step = 94f
            // Snap cleanly to a grid so multiple custom beds align neatly!
            val snappedX = (kotlin.math.round(worldX / step) * step).coerceIn(180f, FarmManager.WORLD_WIDTH - 240f)
            val snappedY = (kotlin.math.round(worldY / step) * step).coerceIn(280f, FarmManager.WORLD_HEIGHT - 200f)

            val candidateCoords = mutableListOf<Pair<Float, Float>>()
            val startOffX = -((brush.cols - 1) * step) / 2f
            val startOffY = -((brush.rows - 1) * step) / 2f
            for (r in 0 until brush.rows) {
                for (c in 0 until brush.cols) {
                    val px = snappedX + startOffX + c * step
                    val py = snappedY + startOffY + r * step
                    if (!FarmManager.isWalkable(px, py)) continue
                    val overlapsPlot = state.plots.any { abs(it.x - px) < 76f && abs(it.y - py) < 76f }
                    if (!overlapsPlot) {
                        candidateCoords += px to py
                    }
                }
            }
            if (candidateCoords.isEmpty()) {
                return@update state.copy(
                    statusBanner = "Can't place plots here — tap clear open grass!",
                    statusBannerAge = 0f,
                )
            }
            placed = true
            var nextId = ((state.plots.maxOfOrNull { it.id } ?: 10_000) + 1).coerceAtLeast(10_000)
            val newPlots = candidateCoords.map { (px, py) ->
                val id = nextId++
                FarmPlot(
                    id = id,
                    gridCol = 0,
                    gridRow = 0,
                    x = px,
                    y = py,
                    zone = LandZone.STARTER,
                    swayOffset = (id * 0.73f) % 6.28f,
                    bounceAnim = 1f,
                    isCustom = true,
                )
            }
            val remainingMoney = state.money - brush.cost
            state.copy(
                money = remainingMoney,
                plots = state.plots + newPlots,
                pendingPlotBrush = if (remainingMoney >= brush.cost) brush else null,
                particles = state.particles + spawnParticles(snappedX, snappedY, ParticleKind.DIRT_PUFF, 10),
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${newPlots.size} Soil Plots!", snappedX, snappedY - 44f, kind = FeedbackKind.PLANT),
                statusBanner = if (remainingMoney >= brush.cost) "Placed ${newPlots.size} plots! Tap again for more." else "Placed ${newPlots.size} plots!",
                statusBannerAge = 0f,
            )
        }
        if (placed) {
            sound.playPlant()
            saveNow(silent = true)
        }
    }

    private fun placePendingDecorAt(decor: DecorCatalog, worldX: Float, worldY: Float) {
        var placed = false
        _uiState.update { state ->
            placed = false
            if (state.money < decor.cost) {
                return@update state.copy(pendingDecor = null, statusBanner = "Not enough coins!", statusBannerAge = 0f)
            }
            placed = true
            val px = worldX.coerceIn(130f, FarmManager.WORLD_WIDTH - 130f)
            val py = worldY.coerceIn(260f, FarmManager.WORLD_HEIGHT - 130f)
            val item = PlacedDecor(UUID.randomUUID().toString(), decor.id, px, py)
            val remainingMoney = state.money - decor.cost
            val keepPlacing = decor.category != BuildCategory.BUILDING && remainingMoney >= decor.cost
            state.copy(
                money = remainingMoney,
                placedDecor = state.placedDecor + item,
                pendingDecor = if (keepPlacing) decor else null,
                particles = state.particles + spawnParticles(px, py - 8f, ParticleKind.DIRT_PUFF, 10),
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "Built ${decor.title}!", px, py - 42f, kind = FeedbackKind.PLANT),
                statusBanner = if (keepPlacing) "Placed ${decor.title}! Tap to place another." else "Built ${decor.title}!",
                statusBannerAge = 0f,
            )
        }
        if (placed) {
            sound.playPlant()
            saveNow(silent = true)
        }
    }

    private fun removeAtWorldPoint(worldX: Float, worldY: Float) {
        var removed = false
        _uiState.update { state ->
            removed = false
            // 1. Check custom placed decor / houses first (topmost first)
            val hitDecor = state.placedDecor.lastOrNull { placed ->
                val cat = DecorCatalog.fromId(placed.decorId) ?: return@lastOrNull false
                abs(worldX - placed.x) < (cat.width * 0.55f).coerceAtLeast(48f) &&
                    worldY in (placed.y - cat.width * cat.heightRatio)..(placed.y + 30f)
            }
            if (hitDecor != null) {
                removed = true
                val refund = (DecorCatalog.fromId(hitDecor.decorId)?.cost ?: 0) / 2
                return@update state.copy(
                    money = state.money + refund,
                    placedDecor = state.placedDecor.filterNot { it.id == hitDecor.id },
                    feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${refund}g Refund", hitDecor.x, hitDecor.y - 36f, kind = FeedbackKind.GOLD),
                    statusBanner = "Removed item (+${refund}g refund)",
                    statusBannerAge = 0f,
                )
            }
            // 2. Check custom player-created soil plots
            val hitPlot = state.plots.firstOrNull { p ->
                p.isCustom && hypot(p.x - worldX, p.y - worldY) < 52f
            }
            if (hitPlot != null) {
                removed = true
                val refund = 12
                return@update state.copy(
                    money = state.money + refund,
                    plots = state.plots.filterNot { it.id == hitPlot.id },
                    feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${refund}g Refund", hitPlot.x, hitPlot.y - 36f, kind = FeedbackKind.GOLD),
                    statusBanner = "Removed custom soil plot (+${refund}g refund)",
                    statusBannerAge = 0f,
                )
            }
            state.copy(statusBanner = "Tap a placed item or custom plot to remove it", statusBannerAge = 0f)
        }
        if (removed) {
            sound.playTap()
            saveNow(silent = true)
        }
    }

    fun removeDecor(id: String) {
        sound.playTap()
        _uiState.update { state ->
            state.copy(placedDecor = state.placedDecor.filterNot { it.id == id })
        }
        saveNow(silent = true)
    }

    fun clearAllDecor() {
        sound.playTap()
        _uiState.update { it.copy(placedDecor = emptyList(), statusBanner = "Cleared custom buildings & decor", statusBannerAge = 0f) }
        saveNow(silent = true)
    }

    fun clearAllCustomPlots() {
        sound.playTap()
        _uiState.update { state ->
            state.copy(
                plots = state.plots.filterNot { it.isCustom },
                statusBanner = "Cleared custom soil plots",
                statusBannerAge = 0f,
            )
        }
        saveNow(silent = true)
    }

    // ---------- Daily Orders ----------

    fun claimOrder(orderId: Int) {
        var claimedOk = false
        _uiState.update { state ->
            claimedOk = false
            val idx = state.orders.indexOfFirst { it.id == orderId }
            if (idx < 0) return@update state
            val order = state.orders[idx]
            if (order.claimed) return@update state
            val owned = state.cropStorage[order.cropType] ?: 0
            if (owned < order.requiredCount) return@update state

            claimedOk = true
            val storage = state.cropStorage.toMutableMap()
            val left = owned - order.requiredCount
            if (left <= 0) storage.remove(order.cropType) else storage[order.cropType] = left
            val nextOrders = state.orders.toMutableList()
            nextOrders[idx] = order.copy(claimed = true)
            val xpPair = EconomyManager.addXp(state.player.xp, state.player.level, order.rewardXp)
            state.copy(
                money = state.money + order.rewardCoins,
                totalEarned = state.totalEarned + order.rewardCoins,
                ordersCompletedTotal = state.ordersCompletedTotal + 1,
                player = state.player.copy(xp = xpPair.first, level = xpPair.second),
                cropStorage = storage,
                orders = nextOrders,
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${order.rewardCoins}g ORDER!", state.player.x, state.player.y - 54f, kind = FeedbackKind.BONUS),
                particles = state.particles + spawnParticles(state.player.x, state.player.y - 34f, ParticleKind.COIN_DOT, 14),
                statusBanner = "Order complete! Earned ${order.rewardCoins}g + ${order.rewardXp} XP",
                statusBannerAge = 0f,
            )
        }
        if (claimedOk) {
            sound.playUpgrade()
            saveNow(silent = true)
        }
    }

    // ---------- Camera & Controls ----------

    fun panCamera(deltaScreenX: Float, deltaScreenY: Float) {
        _uiState.update { state ->
            val z = state.camera.zoom.coerceAtLeast(0.5f)
            val nx = (state.camera.x - deltaScreenX / z).coerceIn(280f, FarmManager.WORLD_WIDTH - 280f)
            val ny = (state.camera.y - deltaScreenY / z).coerceIn(260f, FarmManager.WORLD_HEIGHT - 220f)
            state.copy(camera = state.camera.copy(x = nx, y = ny, followPlayer = false))
        }
    }

    fun zoomCamera(factor: Float) {
        _uiState.update { state ->
            val nz = (state.camera.zoom * factor).coerceIn(0.62f, 1.55f)
            state.copy(camera = state.camera.copy(zoom = nz))
        }
    }

    fun recenterCamera() {
        sound.playTap()
        _uiState.update { state ->
            state.copy(camera = state.camera.copy(x = state.player.x, y = state.player.y - 25f, followPlayer = true))
        }
    }

    fun jumpCameraToZone(zone: LandZone) {
        sound.playTap()
        _uiState.update { state ->
            state.copy(
                activePanel = ActivePanel.NONE,
                camera = state.camera.copy(x = zone.centerX, y = zone.centerY, followPlayer = false)
            )
        }
    }

    fun jumpCameraToWorld(worldX: Float, worldY: Float) {
        _uiState.update { state ->
            state.copy(
                camera = state.camera.copy(
                    x = worldX.coerceIn(280f, FarmManager.WORLD_WIDTH - 280f),
                    y = worldY.coerceIn(260f, FarmManager.WORLD_HEIGHT - 220f),
                    followPlayer = false,
                )
            )
        }
    }

    // ---------- Tool, Seed, Time, Panel ----------

    fun selectTool(tool: ToolType) {
        sound.playTap()
        _uiState.update { it.copy(player = it.player.copy(selectedTool = tool)) }
    }

    fun selectSeed(crop: CropType) {
        sound.playTap()
        _uiState.update { it.copy(player = it.player.copy(selectedSeed = crop, selectedTool = ToolType.PLANT)) }
    }

    fun openPanel(panel: ActivePanel) {
        sound.playTap()
        _uiState.update {
            it.copy(
                pendingDecor = null,
                activePanel = if (it.activePanel == panel) ActivePanel.NONE else panel,
            )
        }
    }

    fun closePanel() {
        _uiState.update { it.copy(activePanel = ActivePanel.NONE) }
    }

    fun togglePause() {
        sound.playTap()
        _uiState.update { state ->
            val nextSpeed = if (state.time.isPaused) 1 else 0
            state.copy(time = state.time.copy(speedMultiplier = nextSpeed))
        }
    }

    fun setSpeed(multiplier: Int) {
        sound.playTap()
        _uiState.update { it.copy(time = it.time.copy(speedMultiplier = multiplier.coerceIn(0, 4))) }
    }

    // ---------- Economy: Shop, Market, Workers, Upgrades, Expansion ----------

    fun buySeeds(crop: CropType, count: Int) {
        val cost = EconomyManager.seedBundleCost(crop, count)
        var bought = false
        _uiState.update { state ->
            bought = false
            if (state.money < cost) {
                return@update state.copy(statusBanner = "Need ${cost - state.money}g more for ${crop.displayName} seeds", statusBannerAge = 0f)
            }
            bought = true
            val seeds = state.seedInventory.toMutableMap()
            seeds[crop] = (seeds[crop] ?: 0) + count
            state.copy(
                money = state.money - cost,
                seedInventory = seeds,
                player = state.player.copy(selectedSeed = crop),
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+$count ${crop.displayName} seeds", state.player.x, state.player.y - 48f, kind = FeedbackKind.PLANT),
            )
        }
        if (bought) {
            sound.playCoin()
            saveNow(silent = true)
        }
    }

    fun sellCrop(crop: CropType, count: Int) {
        var sold = false
        _uiState.update { state ->
            sold = false
            val owned = state.cropStorage[crop] ?: 0
            val qty = count.coerceAtMost(owned)
            if (qty <= 0) return@update state
            sold = true
            val earned = state.effectiveSellPrice(crop) * qty
            val storage = state.cropStorage.toMutableMap()
            val left = owned - qty
            if (left <= 0) storage.remove(crop) else storage[crop] = left
            val hotTag = if (crop == state.time.hotCrop) " (HOT 1.5×!)" else ""
            state.copy(
                money = state.money + earned,
                totalEarned = state.totalEarned + earned,
                cropStorage = storage,
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${earned}g!", state.player.x, state.player.y - 52f, kind = FeedbackKind.GOLD),
                particles = state.particles + spawnParticles(state.player.x, state.player.y - 34f, ParticleKind.COIN_DOT, 8),
                statusBanner = "Sold $qty ${crop.displayName}$hotTag for ${earned}g",
                statusBannerAge = 0f,
            )
        }
        if (sold) {
            sound.playCoin()
            saveNow(silent = true)
        }
    }

    fun sellProduct(product: AnimalProduct, count: Int) {
        var sold = false
        _uiState.update { state ->
            sold = false
            val owned = state.productStorage[product] ?: 0
            val qty = count.coerceAtMost(owned)
            if (qty <= 0) return@update state
            sold = true
            val earned = state.effectiveProductPrice(product) * qty
            val prodStorage = state.productStorage.toMutableMap()
            val left = owned - qty
            if (left <= 0) prodStorage.remove(product) else prodStorage[product] = left
            state.copy(
                money = state.money + earned,
                totalEarned = state.totalEarned + earned,
                productStorage = prodStorage,
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${earned}g!", state.player.x, state.player.y - 52f, kind = FeedbackKind.GOLD),
                particles = state.particles + spawnParticles(state.player.x, state.player.y - 34f, ParticleKind.COIN_DOT, 8),
                statusBanner = "Sold $qty ${product.displayName} for ${earned}g",
                statusBannerAge = 0f,
            )
        }
        if (sold) {
            sound.playCoin()
            saveNow(silent = true)
        }
    }

    fun sellAllCrops() {
        var sold = false
        _uiState.update { state ->
            sold = false
            val total = state.totalStorageValue
            if (total <= 0) return@update state
            sold = true
            val count = state.totalStoredItems
            state.copy(
                money = state.money + total,
                totalEarned = state.totalEarned + total,
                cropStorage = emptyMap(),
                productStorage = emptyMap(),
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "+${total}g!", state.player.x, state.player.y - 55f, kind = FeedbackKind.GOLD),
                particles = state.particles + spawnParticles(state.player.x, state.player.y - 38f, ParticleKind.COIN_DOT, 14),
                statusBanner = "Sold $count items for ${total}g!",
                statusBannerAge = 0f,
            )
        }
        if (sold) {
            sound.playCoin()
            saveNow(silent = true)
        }
    }

    // ---------- Livestock & Animal Feed Economy ----------

    fun buyFeed(feed: AnimalFeed, count: Int) {
        val cost = feed.buyPrice * count
        var bought = false
        _uiState.update { state ->
            bought = false
            if (state.money < cost) {
                return@update state.copy(statusBanner = "Need ${cost - state.money}g more for ${feed.displayName}", statusBannerAge = 0f)
            }
            bought = true
            val nextFeed = state.feedInventory.toMutableMap()
            nextFeed[feed] = (nextFeed[feed] ?: 0) + count
            state.copy(
                money = state.money - cost,
                feedInventory = nextFeed,
                statusBanner = "Bought $count× ${feed.displayName}",
                statusBannerAge = 0f,
            )
        }
        if (bought) {
            sound.playCoin()
            saveNow(silent = true)
        }
    }

    fun sellFeed(feed: AnimalFeed, count: Int) {
        var sold = false
        _uiState.update { state ->
            sold = false
            val owned = state.feedInventory[feed] ?: 0
            val qty = count.coerceAtMost(owned)
            if (qty <= 0) return@update state
            sold = true
            val earned = feed.sellPrice * qty
            val nextFeed = state.feedInventory.toMutableMap()
            if (owned - qty <= 0) nextFeed.remove(feed) else nextFeed[feed] = owned - qty
            state.copy(
                money = state.money + earned,
                totalEarned = state.totalEarned + earned,
                feedInventory = nextFeed,
                statusBanner = "Sold $qty× ${feed.displayName} for ${earned}g",
                statusBannerAge = 0f,
            )
        }
        if (sold) {
            sound.playCoin()
            saveNow(silent = true)
        }
    }

    fun buyLivestock(kind: LivestockKind) {
        var bought = false
        val cowNames = listOf("Clover", "Rosie", "Bella", "Molly", "Luna", "Pearl", "Maple", "Poppy")
        val chickNames = listOf("Cluck", "Peep", "Ginger", "Dot", "Goldie", "Fluff", "Betsy", "Ruby", "Nibbles")
        _uiState.update { state ->
            bought = false
            val cur = state.livestock.count { it.kind == kind }
            val cap = if (kind == LivestockKind.COW) state.cowCapacity else state.chickenCapacity
            if (cur >= cap) {
                return@update state.copy(statusBanner = "${kind.pluralLabel} barn full! Upgrade capacity first.", statusBannerAge = 0f)
            }
            if (state.money < kind.buyCost) {
                return@update state.copy(statusBanner = "Need ${kind.buyCost - state.money}g more for ${kind.displayName}", statusBannerAge = 0f)
            }
            bought = true
            val isCow = kind == LivestockKind.COW
            val minX = if (isCow) FarmManager.COW_PASTURE_MIN_X else FarmManager.CHICKEN_PASTURE_MIN_X
            val maxX = if (isCow) FarmManager.COW_PASTURE_MAX_X else FarmManager.CHICKEN_PASTURE_MAX_X
            val minY = if (isCow) FarmManager.COW_PASTURE_MIN_Y else FarmManager.CHICKEN_PASTURE_MIN_Y
            val maxY = if (isCow) FarmManager.COW_PASTURE_MAX_Y else FarmManager.CHICKEN_PASTURE_MAX_Y
            val px = minX + 60f + Random.nextFloat() * (maxX - minX - 120f)
            val py = minY + 40f + Random.nextFloat() * (maxY - minY - 80f)
            val variant = if (isCow) {
                listOf("animals/cow_walk", "animals/cow_calf", "animals/cow_rest")[cur % 3]
            } else {
                listOf("animals/hen", "animals/rooster", "animals/chick_1", "animals/chick_2")[cur % 4]
            }
            val name = if (isCow) cowNames[cur % cowNames.size] else chickNames[cur % chickNames.size]
            val newId = ((state.livestock.maxOfOrNull { it.id } ?: 0) + 1).coerceAtLeast(nextLivestockId)
            nextLivestockId = newId + 1
            val animal = LivestockEntity(
                id = newId,
                kind = kind,
                name = name,
                x = px, y = py,
                homeX = px, homeY = py,
                targetX = px + 20f, targetY = py,
                hunger = 1f,
                productProgress = 0.1f,
                spriteVariant = variant,
            )
            state.copy(
                money = state.money - kind.buyCost,
                livestock = state.livestock + animal,
                statusBanner = "Welcomed $name to your ${if (isCow) "Cow Farm" else "Chicken Farm"}!",
                statusBannerAge = 0f,
            )
        }
        if (bought) {
            sound.playUpgrade()
            saveNow(silent = true)
        }
    }

    fun refillTrough(isCow: Boolean) {
        var filled = false
        _uiState.update { state ->
            filled = false
            val feed = WorkerAI.chooseFeed(state.feedInventory, isCow) ?: return@update state.copy(
                statusBanner = if (isCow) "Buy Hay or Fresh Grass in the Shop!" else "Buy Wheat or Chicken Feed in the Shop!",
                statusBannerAge = 0f,
            )
            val cur = if (isCow) state.cowTroughFood else state.chickenTroughFood
            if (cur >= 98f) return@update state.copy(statusBanner = "Trough is already full!", statusBannerAge = 0f)
            filled = true
            val nextFeed = state.feedInventory.toMutableMap()
            val left = (nextFeed[feed] ?: 1) - 1
            if (left <= 0) nextFeed.remove(feed) else nextFeed[feed] = left
            val nextTrough = (cur + feed.troughFill).coerceAtMost(100f)
            state.copy(
                feedInventory = nextFeed,
                cowTroughFood = if (isCow) nextTrough else state.cowTroughFood,
                chickenTroughFood = if (!isCow) nextTrough else state.chickenTroughFood,
                statusBanner = "Added ${feed.displayName} to ${if (isCow) "Cow" else "Chicken"} trough!",
                statusBannerAge = 0f,
            )
        }
        if (filled) {
            sound.playPlant()
            saveNow(silent = true)
        }
    }

    fun feedLivestock(animalId: Int) {
        var fed = false
        _uiState.update { state ->
            fed = false
            val idx = state.livestock.indexOfFirst { it.id == animalId }
            if (idx < 0) return@update state
            val animal = state.livestock[idx]
            val isCow = animal.kind == LivestockKind.COW
            val feed = WorkerAI.chooseFeed(state.feedInventory, isCow) ?: return@update state.copy(
                statusBanner = if (isCow) "Need Hay or Grass! Buy in Shop." else "Need Wheat or Chicken Feed! Buy in Shop.",
                statusBannerAge = 0f,
            )
            fed = true
            val nextFeed = state.feedInventory.toMutableMap()
            val left = (nextFeed[feed] ?: 1) - 1
            if (left <= 0) nextFeed.remove(feed) else nextFeed[feed] = left
            val nextList = state.livestock.toMutableList()
            nextList[idx] = animal.copy(hunger = (animal.hunger + feed.nutrition).coerceAtMost(1f))
            state.copy(
                feedInventory = nextFeed,
                livestock = nextList,
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "Fed ${animal.name}!", animal.x, animal.y - 44f, kind = FeedbackKind.PLANT),
            )
        }
        if (fed) {
            sound.playPlant()
            saveNow(silent = true)
        }
    }

    fun collectLivestockProduct(animalId: Int) {
        var ok = false
        _uiState.update { state ->
            ok = false
            val idx = state.livestock.indexOfFirst { it.id == animalId }
            if (idx < 0) return@update state
            val animal = state.livestock[idx]
            if (!animal.productReady) return@update state
            ok = true
            val prod = animal.kind.product
            val doubleChance = when (state.upgrades.barnLevel) { 1 -> 0f; 2 -> 0.25f; else -> 0.50f }
            val qty = if (Random.nextFloat() < doubleChance) 2 else 1
            val nextList = state.livestock.toMutableList()
            nextList[idx] = animal.copy(productProgress = 0f)
            val xpPair = EconomyManager.addXp(state.player.xp, state.player.level, 8 * qty)
            var money = state.money
            var earnedTotal = state.totalEarned
            val prodStorage = state.productStorage.toMutableMap()
            val fbText: String
            if (state.settings.autoSellEnabled) {
                val earned = state.effectiveProductPrice(prod) * qty
                money += earned
                earnedTotal += earned
                fbText = "+${earned}g ${prod.displayName}"
            } else {
                prodStorage[prod] = (prodStorage[prod] ?: 0) + qty
                fbText = "+$qty ${prod.displayName}"
            }
            state.copy(
                money = money,
                totalEarned = earnedTotal,
                player = state.player.copy(xp = xpPair.first, level = xpPair.second),
                livestock = nextList,
                productStorage = prodStorage,
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, fbText, animal.x, animal.y - 50f, kind = FeedbackKind.HARVEST),
                particles = state.particles + spawnParticles(animal.x, animal.y - 26f, ParticleKind.SPARKLE, 8),
            )
        }
        if (ok) {
            sound.playHarvest()
            saveNow(silent = true)
        }
    }

    fun collectAllLivestockProducts(isCowOnly: Boolean? = null) {
        var count = 0
        _uiState.update { state ->
            count = 0
            val nextList = state.livestock.toMutableList()
            val prodStorage = state.productStorage.toMutableMap()
            var money = state.money
            var earnedTotal = state.totalEarned
            var xp = state.player.xp
            var level = state.player.level
            for (i in nextList.indices) {
                val a = nextList[i]
                if (!a.productReady) continue
                if (isCowOnly == true && a.kind != LivestockKind.COW) continue
                if (isCowOnly == false && a.kind != LivestockKind.CHICKEN) continue
                count++
                nextList[i] = a.copy(productProgress = 0f)
                val prod = a.kind.product
                val xpPair = EconomyManager.addXp(xp, level, 8)
                xp = xpPair.first; level = xpPair.second
                if (state.settings.autoSellEnabled) {
                    val e = state.effectiveProductPrice(prod)
                    money += e; earnedTotal += e
                } else {
                    prodStorage[prod] = (prodStorage[prod] ?: 0) + 1
                }
            }
            if (count == 0) return@update state
            state.copy(
                money = money,
                totalEarned = earnedTotal,
                player = state.player.copy(xp = xp, level = level),
                livestock = nextList,
                productStorage = prodStorage,
                statusBanner = "Collected $count fresh farm product${if (count > 1) "s" else ""}!",
                statusBannerAge = 0f,
            )
        }
        if (count > 0) {
            sound.playHarvest()
            saveNow(silent = true)
        }
    }

    fun upgradeCowFarm() {
        val state = _uiState.value
        val cost = when (state.cowFarmLevel) { 1 -> 380; 2 -> 760; else -> return }
        if (state.money < cost) {
            _uiState.update { it.copy(statusBanner = "Need ${cost - state.money}g more to upgrade Cow Farm", statusBannerAge = 0f) }
            return
        }
        _uiState.update {
            val nl = it.cowFarmLevel + 1
            it.copy(
                money = it.money - cost,
                cowFarmLevel = nl,
                statusBanner = "Cow Farm Lv.$nl! Capacity +2 cows & +25% Milk speed!",
                statusBannerAge = 0f,
            )
        }
        sound.playUpgrade()
        saveNow(silent = true)
    }

    fun upgradeChickenFarm() {
        val state = _uiState.value
        val cost = when (state.chickenFarmLevel) { 1 -> 280; 2 -> 560; else -> return }
        if (state.money < cost) {
            _uiState.update { it.copy(statusBanner = "Need ${cost - state.money}g more to upgrade Chicken Farm", statusBannerAge = 0f) }
            return
        }
        _uiState.update {
            val nl = it.chickenFarmLevel + 1
            it.copy(
                money = it.money - cost,
                chickenFarmLevel = nl,
                statusBanner = "Chicken Farm Lv.$nl! Capacity +3 hens & +25% Egg speed!",
                statusBannerAge = 0f,
            )
        }
        sound.playUpgrade()
        saveNow(silent = true)
    }

    fun jumpCameraToCowFarm() {
        sound.playTap()
        _uiState.update {
            it.copy(
                activePanel = ActivePanel.NONE,
                camera = it.camera.copy(x = FarmManager.COW_FARM_CENTER_X, y = FarmManager.COW_FARM_CENTER_Y, followPlayer = false),
            )
        }
    }

    fun jumpCameraToChickenFarm() {
        sound.playTap()
        _uiState.update {
            it.copy(
                activePanel = ActivePanel.NONE,
                camera = it.camera.copy(x = FarmManager.CHICKEN_FARM_CENTER_X, y = FarmManager.CHICKEN_FARM_CENTER_Y, followPlayer = false),
            )
        }
    }

    fun upgradeWateringCan() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.wateringCanLevel) { 1 -> 140; 2 -> 340; else -> Int.MAX_VALUE },
        canBuy = { it.wateringCanLevel < 3 },
        apply = { it.copy(wateringCanLevel = it.wateringCanLevel + 1) },
        msg = { "Watering Can Lv.${it.wateringCanLevel} — splashes nearby dry plots!" },
    )

    fun upgradeHarvestBasket() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.harvestBasketLevel) { 1 -> 180; 2 -> 420; else -> Int.MAX_VALUE },
        canBuy = { it.harvestBasketLevel < 3 },
        apply = { it.copy(harvestBasketLevel = it.harvestBasketLevel + 1) },
        msg = { "Harvest Basket Lv.${it.harvestBasketLevel} — ${(it.doubleHarvestChance * 100).toInt()}% double yield!" },
    )

    fun upgradeBoots() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.bootsLevel) { 1 -> 120; 2 -> 280; else -> Int.MAX_VALUE },
        canBuy = { it.bootsLevel < 3 },
        apply = { it.copy(bootsLevel = it.bootsLevel + 1) },
        msg = { "Swift Boots Lv.${it.bootsLevel} — faster walking speed!" },
    )

    fun upgradeWorkerTraining() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.workerTrainingLevel) { 1 -> 220; 2 -> 480; else -> Int.MAX_VALUE },
        canBuy = { it.workerTrainingLevel < 3 },
        apply = { it.copy(workerTrainingLevel = it.workerTrainingLevel + 1) },
        msg = { "Worker Training Lv.${it.workerTrainingLevel} — faster crew!" },
    )

    fun upgradeGreenhouse() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.greenhouseLevel) { 1 -> 260; 2 -> 560; else -> Int.MAX_VALUE },
        canBuy = { it.greenhouseLevel < 3 },
        apply = { it.copy(greenhouseLevel = it.greenhouseLevel + 1) },
        msg = { "Greenhouse Lv.${it.greenhouseLevel} — crops grow ${((it.growthSpeedMultiplier - 1f) * 100).toInt()}% faster!" },
    )

    fun upgradeWindmill() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.windmillLevel) { 1 -> 280; 2 -> 600; else -> Int.MAX_VALUE },
        canBuy = { it.windmillLevel < 3 },
        apply = { it.copy(windmillLevel = it.windmillLevel + 1) },
        msg = { "Windmill Lv.${it.windmillLevel} — +${((it.marketPriceMultiplier - 1f) * 100).toInt()}% Market prices!" },
    )

    fun upgradeBarn() = purchaseUpgrade(
        cost = when (_uiState.value.upgrades.barnLevel) { 1 -> 240; 2 -> 520; else -> Int.MAX_VALUE },
        canBuy = { it.barnLevel < 3 },
        apply = { it.copy(barnLevel = it.barnLevel + 1) },
        msg = { "Barn Lv.${it.barnLevel} — faster eggs, milk & wool!" },
    )

    fun unlockSprinkler() = purchaseUpgrade(
        cost = 520,
        canBuy = { !it.sprinklerUnlocked },
        apply = { it.copy(sprinklerUnlocked = true) },
        msg = { "Auto-Sprinkler unlocked! All plots stay hydrated!" },
    )

    private fun purchaseUpgrade(
        cost: Int,
        canBuy: (FarmUpgrades) -> Boolean,
        apply: (FarmUpgrades) -> FarmUpgrades,
        msg: (FarmUpgrades) -> String,
    ) {
        var bought = false
        _uiState.update { state ->
            bought = false
            if (!canBuy(state.upgrades)) return@update state
            if (state.money < cost) {
                return@update state.copy(statusBanner = "Need ${cost - state.money}g more for this upgrade", statusBannerAge = 0f)
            }
            bought = true
            val next = apply(state.upgrades)
            state.copy(
                money = state.money - cost,
                upgrades = next,
                particles = state.particles + spawnParticles(state.player.x, state.player.y - 30f, ParticleKind.SPARKLE, 14),
                statusBanner = msg(next),
                statusBannerAge = 0f,
            )
        }
        if (bought) {
            sound.playUpgrade()
            saveNow(silent = true)
        }
    }

    private fun spawnParticles(x: Float, y: Float, kind: ParticleKind, count: Int): List<WorldParticle> {
        return List(count) { i ->
            val angle = (i.toFloat() / count) * 6.283f + Random.nextFloat() * 0.6f
            val spd = when (kind) {
                ParticleKind.WATER_DROP -> 45f + Random.nextFloat() * 65f
                ParticleKind.DIRT_PUFF -> 28f + Random.nextFloat() * 48f
                else -> 40f + Random.nextFloat() * 75f
            }
            WorldParticle(
                id = nextParticleId++,
                x = x + (Random.nextFloat() - 0.5f) * 14f,
                y = y + (Random.nextFloat() - 0.5f) * 10f,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd * 0.65f - (if (kind == ParticleKind.WATER_DROP) 85f else 52f),
                size = when (kind) {
                    ParticleKind.SPARKLE -> 5f + Random.nextFloat() * 3.5f
                    ParticleKind.COIN_DOT -> 5.5f + Random.nextFloat() * 2.5f
                    ParticleKind.WATER_DROP -> 4.5f + Random.nextFloat() * 2.5f
                    else -> 5f + Random.nextFloat() * 3f
                },
                maxAge = 0.45f + Random.nextFloat() * 0.3f,
                kind = kind,
            )
        }
    }

    fun hireWorker(style: WorkerStyle) {
        var hired = false
        _uiState.update { state ->
            hired = false
            val maxAllowed = WorkerAI.maxWorkersFor(state.unlockedZones)
            if (state.workers.size >= maxAllowed) {
                return@update state.copy(
                    statusBanner = "1 worker per field (${state.workers.size}/$maxAllowed). Unlock more land!",
                    statusBannerAge = 0f,
                )
            }
            val cost = workerHireCost(style, state.workers.size)
            if (state.money < cost) {
                return@update state.copy(statusBanner = "Need ${cost - state.money}g more to hire ${style.roleLabel}", statusBannerAge = 0f)
            }
            hired = true
            val newId = ((state.workers.maxOfOrNull { it.id } ?: 0).coerceAtLeast(nextWorkerId - 1)) + 1
            nextWorkerId = newId + 1
            val currentAssignments = WorkerAI.computeZoneAssignments(state.workers, state.unlockedZones)
            val freeCropZone = LandZone.entries.firstOrNull { z -> z in state.unlockedZones && z !in currentAssignments.values }
            val roleMode = when {
                freeCropZone != null -> com.example.game.model.WorkerRoleMode.ALL
                state.cowWorkerCount == 0 -> com.example.game.model.WorkerRoleMode.COW_CARE
                state.chickenWorkerCount == 0 -> com.example.game.model.WorkerRoleMode.CHICKEN_CARE
                else -> com.example.game.model.WorkerRoleMode.ALL
            }
            val w = WorkerAI.createWorker(
                id = newId,
                style = style,
                index = state.workers.size,
                roleMode = roleMode,
                assignedZone = freeCropZone,
            )
            val nextList = state.workers + w
            val assignedLabel = when (roleMode) {
                com.example.game.model.WorkerRoleMode.COW_CARE -> "Cow Farm"
                com.example.game.model.WorkerRoleMode.CHICKEN_CARE -> "Chicken Farm"
                else -> (freeCropZone ?: LandZone.STARTER).title
            }
            state.copy(
                money = state.money - cost,
                workers = nextList,
                feedback = state.feedback + FloatingFeedback(nextFeedbackId++, "Hired ${w.name}!", w.x, w.y - 48f, kind = FeedbackKind.INFO),
                statusBanner = "${w.name} assigned to $assignedLabel!",
                statusBannerAge = 0f,
            )
        }
        if (hired) {
            sound.playUpgrade()
            saveNow(silent = true)
        }
    }

    fun cycleWorkerRole(workerId: Int) {
        sound.playTap()
        _uiState.update { state ->
            val nextWorkers = state.workers.map { w ->
                if (w.id == workerId) {
                    val nextRole = w.roleMode.next()
                    w.copy(roleMode = nextRole, task = com.example.game.model.WorkerTaskType.IDLE, targetPlotId = null, statusText = "Role: ${nextRole.label}")
                } else w
            }
            state.copy(workers = nextWorkers)
        }
        saveNow(silent = true)
    }

    fun cycleWorkerZone(workerId: Int) {
        sound.playTap()
        _uiState.update { state ->
            val unlockedList = LandZone.entries.filter { it in state.unlockedZones }
            val nextWorkers = state.workers.map { w ->
                if (w.id == workerId) {
                    val nextZone: LandZone? = when (val cur = w.assignedZone) {
                        null -> unlockedList.firstOrNull()
                        else -> {
                            val idx = unlockedList.indexOf(cur)
                            if (idx < 0 || idx >= unlockedList.lastIndex) null else unlockedList[idx + 1]
                        }
                    }
                    val label = nextZone?.shortTitle ?: "Auto"
                    w.copy(
                        assignedZone = nextZone,
                        task = com.example.game.model.WorkerTaskType.IDLE,
                        targetPlotId = null,
                        statusText = "Field: $label",
                    )
                } else w
            }
            state.copy(workers = nextWorkers)
        }
        saveNow(silent = true)
    }

    fun workerHireCost(style: WorkerStyle, currentCount: Int): Int = style.basePrice + currentCount.coerceAtMost(8) * 40

    fun unlockZone(zone: LandZone) {
        var unlocked = false
        _uiState.update { state ->
            unlocked = false
            if (zone in state.unlockedZones) return@update state
            if (state.money < zone.unlockCost) {
                return@update state.copy(statusBanner = "Need ${zone.unlockCost - state.money}g more to unlock ${zone.title}", statusBannerAge = 0f)
            }
            unlocked = true
            val msg = "Unlocked ${zone.title}! (+1 worker slot)"
            state.copy(
                money = state.money - zone.unlockCost,
                unlockedZones = state.unlockedZones + zone,
                camera = state.camera.copy(x = zone.centerX, y = zone.centerY, followPlayer = false),
                activePanel = ActivePanel.NONE,
                statusBanner = msg,
                statusBannerAge = 0f,
            )
        }
        if (unlocked) {
            sound.playUpgrade()
            saveNow(silent = true)
        }
    }

    // ---------- Settings & Save ----------

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        _uiState.update {
            val next = transform(it.settings)
            syncSoundSettings(next)
            it.copy(settings = next)
        }
        saveNow(silent = true)
    }

    fun saveNow(silent: Boolean = false) {
        val s = _uiState.value
        val now = System.currentTimeMillis()
        val dto = GameSaveDto(
            version = 6,
            money = s.money,
            totalEarned = s.totalEarned,
            totalHarvested = s.totalHarvested,
            playerX = s.player.x,
            playerY = s.player.y,
            playerXp = s.player.xp,
            playerLevel = s.player.level,
            selectedSeedId = s.player.selectedSeed.id,
            unlockedZoneIds = s.unlockedZones.map { it.id },
            plots = s.plots.filterNot { it.isCustom }.map { PlotSaveDto(it.id, it.cropType?.id, it.progress, it.watered, it.waterLevel) },
            customPlots = s.plots.filter { it.isCustom }.map { CustomPlotSaveDto(it.id, it.x, it.y, it.cropType?.id, it.progress, it.watered, it.waterLevel) },
            workers = s.workers.map { WorkerSaveDto(it.id, it.name, it.style.id, it.x, it.y, it.carriedCrop?.id, it.roleMode.name, it.assignedZone?.id) },
            seeds = s.seedInventory.mapKeys { it.key.id },
            storage = s.cropStorage.mapKeys { it.key.id },
            products = s.productStorage.mapKeys { it.key.id },
            feedInventory = s.feedInventory.mapKeys { it.key.id },
            livestock = s.livestock.map {
                LivestockSaveDto(it.id, it.kind.id, it.name, it.x, it.y, it.hunger, it.productProgress, it.spriteVariant)
            },
            cowTroughFood = s.cowTroughFood,
            chickenTroughFood = s.chickenTroughFood,
            cowFarmLevel = s.cowFarmLevel,
            chickenFarmLevel = s.chickenFarmLevel,
            orders = s.orders.map { FarmOrderSaveDto(it.id, it.cropType.id, it.requiredCount, it.rewardCoins, it.rewardXp, it.claimed) },
            placedDecor = s.placedDecor.map { PlacedDecorSaveDto(it.id, it.decorId, it.x, it.y) },
            ordersCompletedTotal = s.ordersCompletedTotal,
            day = s.time.day,
            minutesOfDay = s.time.minutesOfDay,
            weatherName = s.time.weather.name,
            autoSellEnabled = s.settings.autoSellEnabled,
            autoReplantEnabled = s.settings.autoReplantEnabled,
            autoBuySeedsEnabled = s.settings.autoBuySeedsEnabled,
            dayNightCycleEnabled = s.settings.dayNightCycleEnabled,
            showJoystick = s.settings.showJoystick,
            showPlotHints = s.settings.showPlotHints,
            showMinimap = s.settings.showMinimap,
            sfxEnabled = s.settings.sfxEnabled,
            hapticsEnabled = s.settings.hapticsEnabled,
            cameraZoom = s.camera.zoom,
            savedAtEpochMs = now,
            wateringCanLevel = s.upgrades.wateringCanLevel,
            harvestBasketLevel = s.upgrades.harvestBasketLevel,
            bootsLevel = s.upgrades.bootsLevel,
            workerTrainingLevel = s.upgrades.workerTrainingLevel,
            greenhouseLevel = s.upgrades.greenhouseLevel,
            windmillLevel = s.upgrades.windmillLevel,
            barnLevel = s.upgrades.barnLevel,
            sprinklerUnlocked = s.upgrades.sprinklerUnlocked,
            hotCropId = s.time.hotCrop.id,
        )
        val ok = saveManager.save(dto)
        if (ok) {
            val label = SimpleDateFormat("h:mm a", Locale.US).format(Date(now))
            _uiState.update {
                it.copy(
                    lastSavedLabel = "Saved $label",
                    statusBanner = if (silent) it.statusBanner else "Farm saved!",
                    statusBannerAge = if (silent) it.statusBannerAge else 0f,
                )
            }
        }
    }

    fun resetFarm() {
        saveManager.clear()
        val fresh = createFreshFarmState()
        syncSoundSettings(fresh.settings)
        _uiState.value = fresh.copy(statusBanner = "Started a fresh farm!", statusBannerAge = 0f)
        sound.playUpgrade()
        saveNow(silent = true)
    }

    private fun triggerSfx(ev: SfxEvent) {
        when (ev) {
            SfxEvent.PLANT -> sound.playPlant()
            SfxEvent.WATER -> sound.playWater()
            SfxEvent.HARVEST -> sound.playHarvest()
            SfxEvent.COIN -> sound.playCoin()
            SfxEvent.UPGRADE -> sound.playUpgrade()
        }
    }

    private enum class SfxEvent { PLANT, WATER, HARVEST, COIN, UPGRADE }

    override fun onCleared() {
        saveNow(silent = true)
        super.onCleared()
    }
}
