package com.example.game.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class CropType(
    val id: String,
    val displayName: String,
    val seedPrice: Int,
    val sellPrice: Int,
    val growthDurationSec: Float,
    val xpReward: Int,
    val preferredSeason: Season,
) {
    TOMATO("tomato", "Tomato", 12, 32, 22f, 6, Season.SUMMER),
    CARROT("carrot", "Carrot", 10, 26, 18f, 5, Season.SPRING),
    POTATO("potato", "Potato", 15, 38, 25f, 7, Season.AUTUMN),
    CORN("corn", "Corn", 20, 52, 30f, 9, Season.SUMMER),
    CABBAGE("cabbage", "Cabbage", 24, 62, 34f, 10, Season.AUTUMN),
    CHILI("chili", "Chili", 28, 74, 32f, 11, Season.SUMMER),
    EGGPLANT("eggplant", "Eggplant", 34, 88, 38f, 13, Season.AUTUMN),
    STRAWBERRY("strawberry", "Strawberry", 42, 112, 42f, 15, Season.SPRING),
    GRAPES("grapes", "Grapes", 55, 148, 48f, 18, Season.AUTUMN),
    WATERMELON("watermelon", "Watermelon", 75, 205, 56f, 22, Season.SUMMER),
    OKRA("okra", "Okra", 18, 46, 26f, 8, Season.SUMMER),
    BELL_RED("bell_red", "Red Pepper", 32, 84, 34f, 12, Season.SUMMER),
    BELL_YELLOW("bell_yellow", "Yellow Pepper", 30, 78, 32f, 11, Season.SUMMER),
    BROCCOLI("broccoli", "Broccoli", 38, 102, 40f, 14, Season.AUTUMN),
    CAULIFLOWER("cauliflower", "Cauliflower", 46, 122, 44f, 16, Season.SPRING),
    SPINACH("spinach", "Spinach", 14, 36, 20f, 7, Season.SPRING),
    LEEK("leek", "Leek", 22, 58, 28f, 9, Season.AUTUMN),
    RADISH("radish", "Radish", 16, 42, 22f, 7, Season.SPRING),
    ONION("onion", "Red Onion", 26, 68, 30f, 10, Season.AUTUMN),
    GARLIC("garlic", "Garlic", 40, 108, 42f, 15, Season.WINTER);

    companion object {
        fun fromId(id: String?): CropType? = entries.find { it.id == id }
    }
}

enum class AnimalProduct(
    val id: String,
    val displayName: String,
    val sellPrice: Int,
    val spriteKey: String,
    val produceIntervalSec: Float,
) {
    EGG("egg", "Fresh Egg", 38, "ui/egg", 24f),
    MILK("milk", "Farm Milk", 68, "ui/milk", 34f),
    WOOL("wool", "Soft Wool", 85, "ui/wool", 40f);

    companion object {
        fun fromId(id: String?): AnimalProduct? = entries.find { it.id == id }
    }
}

enum class AnimalFeed(
    val id: String,
    val displayName: String,
    val buyPrice: Int,
    val sellPrice: Int,
    val troughFill: Float,
    val nutrition: Float,
    val spriteKey: String,
    val isCowFeed: Boolean,
) {
    HAY("hay", "Hay", 18, 9, 34f, 0.72f, "ui/feed_hay", true),
    GRASS("grass", "Fresh Grass", 10, 5, 22f, 0.48f, "ui/feed_grass", true),
    WHEAT("wheat", "Wheat", 14, 7, 26f, 0.56f, "ui/feed_wheat", false),
    CHICKEN_FEED("chicken_feed", "Chicken Feed", 22, 11, 38f, 0.85f, "ui/feed_chicken", false);

    companion object {
        fun fromId(id: String?): AnimalFeed? = entries.find { it.id == id }
        val cowFeeds: List<AnimalFeed> get() = entries.filter { it.isCowFeed }
        val chickenFeeds: List<AnimalFeed> get() = entries.filter { !it.isCowFeed }
    }
}

enum class LivestockKind(
    val id: String,
    val displayName: String,
    val pluralLabel: String,
    val buyCost: Int,
    val product: AnimalProduct,
    val spriteKey: String,
    val restSpriteKey: String,
    val produceIntervalSec: Float,
    val hungerDrainPerSec: Float,
    val width: Float,
) {
    COW(
        id = "cow",
        displayName = "Dairy Cow",
        pluralLabel = "Cows",
        buyCost = 220,
        product = AnimalProduct.MILK,
        spriteKey = "animals/cow_walk",
        restSpriteKey = "animals/cow_rest",
        produceIntervalSec = 28f,
        hungerDrainPerSec = 0.0085f,
        width = 82f,
    ),
    CHICKEN(
        id = "chicken",
        displayName = "Laying Hen",
        pluralLabel = "Chickens",
        buyCost = 95,
        product = AnimalProduct.EGG,
        spriteKey = "animals/hen",
        restSpriteKey = "animals/rooster",
        produceIntervalSec = 18f,
        hungerDrainPerSec = 0.011f,
        width = 46f,
    );

    companion object {
        fun fromId(id: String?): LivestockKind? = entries.find { it.id == id }
    }
}

enum class Season(val label: String, val cropSpeedBonus: Float = 1.2f) {
    SPRING("Spring"),
    SUMMER("Summer"),
    AUTUMN("Autumn"),
    WINTER("Winter");

    companion object {
        fun forDay(day: Int): Season = entries[((day - 1) / 4) % entries.size]
    }
}

enum class GrowthStage {
    EMPTY,
    SEED,
    SMALL,
    GROWING,
    MATURE
}

enum class ToolType(val label: String) {
    SMART("Auto"),
    PLANT("Plant"),
    WATER("Water"),
    HARVEST("Harvest")
}

enum class WeatherType(val label: String) {
    SUNNY("Sunny"),
    BREEZE("Breezy"),
    RAINY("Rainy")
}

enum class LandZone(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val unlockCost: Int,
    val plotCountLabel: String,
    val centerX: Float,
    val centerY: Float,
) {
    STARTER("starter", "Home Meadow", "Home", "Starting farm plot field", 0, "16 plots", 1236f, 1411f),
    NORTH_ORCHARD("north_orchard", "North Field", "North", "Rich loam row one", 320, "+12 plots", 771f, 1364f),
    EAST_VINEYARD("east_vineyard", "East Field", "East", "Sun-warmed terrace by avenue", 650, "+12 plots", 1701f, 1364f),
    WEST_TERRACE("west_terrace", "West Terrace", "West", "Quiet west crop terrace", 980, "+12 plots", 354f, 1411f),
    SOUTH_RIVER("south_river", "South Field", "South", "Wide central fertile expanse", 1450, "+16 plots", 1049f, 1787f),
    SOUTH_WEST_GARDEN("south_west_garden", "Root Garden", "Roots", "Dedicated bed for carrots & potatoes", 1800, "+12 plots", 401f, 1834f),
    SOUTH_EAST_MEADOW("south_east_meadow", "Melon Meadow", "Melons", "Warm south expanse for melons & corn", 2200, "+16 plots", 1049f, 2067f),
    FAR_EAST_FIELD("far_east_field", "Berry Terrace", "Berries", "Sunny ridge by main avenue", 2600, "+12 plots", 1701f, 1834f);

    companion object {
        fun fromId(id: String?): LandZone? = if (id == null) null else entries.find { it.id == id }
    }
}

enum class WorkerRoleMode(val label: String, val shortLabel: String) {
    ALL("All Tasks", "All"),
    WATER("Water Only", "Water"),
    HARVEST("Harvest Only", "Pick"),
    PLANT("Plant Only", "Plant"),
    COW_CARE("Cow Farm", "Cows"),
    CHICKEN_CARE("Chicken Farm", "Chicks");

    val isLivestockRole: Boolean get() = this == COW_CARE || this == CHICKEN_CARE

    fun next(): WorkerRoleMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromName(name: String?): WorkerRoleMode = entries.find { it.name == name } ?: ALL
    }
}

enum class WorkerStyle(
    val id: String,
    val roleLabel: String,
    val basePrice: Int,
    val walkSpeed: Float,
    val idleSprite: String,
    val walkSprites: List<String>,
    val waterSprite: String,
    val harvestSprite: String,
    val carrySprite: String,
) {
    GIRL(
        id = "girl",
        roleLabel = "Harvester",
        basePrice = 120,
        walkSpeed = 148f,
        idleSprite = "workers/worker_girl_idle",
        walkSprites = listOf("workers/worker_girl_walk_1", "workers/worker_girl_walk_2"),
        waterSprite = "workers/worker_girl_water",
        harvestSprite = "workers/worker_girl_harvest",
        carrySprite = "workers/worker_girl_carry",
    ),
    GREEN(
        id = "green",
        roleLabel = "Planter",
        basePrice = 180,
        walkSpeed = 158f,
        idleSprite = "workers/worker_green_idle",
        walkSprites = listOf("workers/worker_green_idle"),
        waterSprite = "workers/worker_green_idle",
        harvestSprite = "workers/worker_green_idle",
        carrySprite = "workers/worker_green_idle",
    ),
    BLUE(
        id = "blue",
        roleLabel = "Caretaker",
        basePrice = 260,
        walkSpeed = 166f,
        idleSprite = "workers/worker_blue_idle",
        walkSprites = listOf("workers/worker_blue_idle"),
        waterSprite = "workers/worker_blue_idle",
        harvestSprite = "workers/worker_blue_carry",
        carrySprite = "workers/worker_blue_carry",
    ),
    STRAW(
        id = "straw",
        roleLabel = "Fieldhand",
        basePrice = 360,
        walkSpeed = 175f,
        idleSprite = "workers/worker_straw_walk_2",
        walkSprites = listOf("workers/worker_straw_walk_2"),
        waterSprite = "workers/worker_straw_walk_2",
        harvestSprite = "workers/worker_straw_walk_2",
        carrySprite = "workers/worker_straw_walk_2",
    ),
    WHEELBARROW(
        id = "wheelbarrow",
        roleLabel = "Hauler",
        basePrice = 500,
        walkSpeed = 186f,
        idleSprite = "workers/worker_wheelbarrow",
        walkSprites = listOf("workers/worker_wheelbarrow", "workers/worker_wheelbarrow"),
        waterSprite = "workers/worker_wheelbarrow",
        harvestSprite = "workers/worker_wheelbarrow",
        carrySprite = "workers/worker_wheelbarrow",
    );

    companion object {
        fun fromId(id: String): WorkerStyle = entries.find { it.id == id } ?: GIRL
    }
}

enum class WorkerTaskType {
    IDLE,
    WALK_TO_PLOT,
    WATER,
    HARVEST,
    PLANT,
    DEPOSIT_STORAGE,
    REFILL_COW_TROUGH,
    FEED_COW,
    COLLECT_MILK,
    REFILL_CHICKEN_TROUGH,
    FEED_CHICKEN,
    COLLECT_EGG,
}

enum class ActivePanel {
    NONE,
    SHOP,
    MARKET,
    WORKERS,
    LIVESTOCK,
    UPGRADES,
    ORDERS,
    DECOR,
    INVENTORY,
    SETTINGS
}

enum class BuildCategory(val label: String) {
    PLOT("Soil Plots"),
    BUILDING("Houses & Barns"),
    DECOR("Decor & Fences"),
}

enum class PlotBrush(
    val id: String,
    val title: String,
    val subtitle: String,
    val cols: Int,
    val rows: Int,
    val cost: Int,
) {
    SINGLE("plot_1x1", "1×1 Soil Plot", "Place one custom crop plot", 1, 1, 25),
    BED_2X2("plot_2x2", "2×2 Garden Bed", "Four connected plots at once", 2, 2, 90),
    FIELD_3X3("plot_3x3", "3×3 Field Block", "Nine plots — instant big farm!", 3, 3, 190);
}

enum class DecorCatalog(
    val id: String,
    val title: String,
    val spriteKey: String,
    val cost: Int,
    val width: Float,
    val isLightSource: Boolean = false,
    val category: BuildCategory = BuildCategory.DECOR,
    val heightRatio: Float = 1.05f,
    val interactivePanel: ActivePanel = ActivePanel.NONE,
) {
    // Buildings, Houses & Farm Structures
    FARMHOUSE_EXTRA("house_extra", "Farmhouse", "buildings/farmhouse", 650, 210f, isLightSource = true, category = BuildCategory.BUILDING, heightRatio = 0.85f, interactivePanel = ActivePanel.SETTINGS),
    BARN_EXTRA("barn_extra", "Red Barn", "buildings/barn", 520, 185f, category = BuildCategory.BUILDING, heightRatio = 0.90f, interactivePanel = ActivePanel.INVENTORY),
    COW_BARN_EXTRA("cow_barn_extra", "Cow Barn", "buildings/cow_barn", 680, 235f, isLightSource = true, category = BuildCategory.BUILDING, heightRatio = 0.78f, interactivePanel = ActivePanel.LIVESTOCK),
    COOP_EXTRA("coop_extra", "Chicken Coop", "buildings/chicken_coop", 480, 215f, isLightSource = true, category = BuildCategory.BUILDING, heightRatio = 0.78f, interactivePanel = ActivePanel.LIVESTOCK),
    GREENHOUSE_EXTRA("greenhouse_extra", "Greenhouse", "buildings/greenhouse", 590, 190f, category = BuildCategory.BUILDING, heightRatio = 0.88f, interactivePanel = ActivePanel.UPGRADES),
    WINDMILL_EXTRA("windmill_extra", "Windmill", "buildings/windmill", 460, 145f, category = BuildCategory.BUILDING, heightRatio = 1.45f, interactivePanel = ActivePanel.UPGRADES),
    HAY_SHED_EXTRA("hay_shed_extra", "Hay Shed", "buildings/hay_shed", 320, 160f, category = BuildCategory.BUILDING, heightRatio = 0.90f, interactivePanel = ActivePanel.LIVESTOCK),
    SILO_EXTRA("silo_extra", "Grain Silo", "buildings/silo", 280, 96f, category = BuildCategory.BUILDING, heightRatio = 1.65f),
    WATER_TOWER_EXTRA("water_tower_extra", "Water Tower", "buildings/water_tower", 300, 110f, category = BuildCategory.BUILDING, heightRatio = 1.55f),
    SHED_EXTRA("shed_extra", "Worker Shed", "buildings/shed_wood", 340, 140f, category = BuildCategory.BUILDING, heightRatio = 0.86f, interactivePanel = ActivePanel.WORKERS),
    STALL_EXTRA("stall_extra", "Market Stall", "buildings/market_stall", 420, 165f, isLightSource = true, category = BuildCategory.BUILDING, heightRatio = 0.92f, interactivePanel = ActivePanel.MARKET),
    WELL_EXTRA("well_extra", "Stone Well", "buildings/well", 180, 95f, category = BuildCategory.BUILDING, heightRatio = 1.25f),
    WELL_FLOWERS_EXTRA("well_flowers_extra", "Flower Well", "decorations/well_flowers", 210, 100f, category = BuildCategory.BUILDING, heightRatio = 1.28f),
    POND_EXTRA("pond_extra", "Mini Pond", "water/pond_small", 260, 185f, category = BuildCategory.BUILDING, heightRatio = 0.72f),

    // Decor, Fences, Troughs, Trees & Veggie Accents
    VEGGIE_TRELLIS("veggie_trellis", "Veggie Trellis", "decorations/veggie_trellis", 70, 96f, heightRatio = 1.32f),
    VEGGIE_VINE("veggie_vine", "Vine Bush", "decorations/veggie_vine", 45, 76f, heightRatio = 1.18f),
    PUMPKIN_BIG("pumpkin_big", "Giant Pumpkin", "decorations/pumpkin_big", 50, 74f, heightRatio = 0.94f),
    FENCE_WOOD("fence_wood", "Wood Fence", "fences/fence_wood", 30, 120f, heightRatio = 0.52f),
    FENCE_LONG("fence_long", "Long Fence", "fences/fence_cow_long", 55, 220f, heightRatio = 0.30f),
    STONE_WALL("stone_wall", "Stone Wall", "fences/stone_wall", 45, 118f, heightRatio = 0.58f),
    WOOD_GATE("wood_gate", "Farm Gate", "fences/fence_gate", 40, 112f, heightRatio = 0.56f),
    TROUGH_HAY("trough_hay", "Hay Trough", "decorations/trough_hay", 95, 126f, heightRatio = 0.50f),
    TROUGH_WATER("trough_water", "Water Trough", "decorations/trough_water", 90, 114f, heightRatio = 0.56f),
    TROUGH_FEED("trough_feed", "Feed Trough", "decorations/trough_feed", 85, 112f, heightRatio = 0.64f),
    HAY_ROUND("hay_round", "Round Hay", "decorations/hay_bale_round", 35, 68f, heightRatio = 1.0f),
    HAY_DOUBLE("hay_double", "Hay Stack", "decorations/hay_bale_double", 55, 78f, heightRatio = 0.98f),
    BENCH("bench", "Wood Bench", "decorations/bench_wood", 45, 78f, heightRatio = 0.72f),
    PLANTER_FLOWER("planter_flower", "Flower Box", "decorations/planter_flower", 55, 86f, heightRatio = 0.72f),
    PLANTER_SUN("planter_sun", "Sun Planter", "decorations/planter_sun", 65, 92f, heightRatio = 0.68f),
    SUNFLOWER("sunflower", "Sunflower", "decorations/sunflower", 25, 48f, heightRatio = 1.15f),
    LAMP("lamp", "Lantern Post", "decorations/lamp_post", 85, 44f, isLightSource = true, heightRatio = 2.0f),
    PUMPKINS("pumpkins", "Pumpkin Trio", "decorations/pumpkins", 60, 88f, heightRatio = 0.80f),
    HAYSTACK("haystack", "Haystack", "decorations/haystack", 40, 82f, heightRatio = 0.95f),
    BIRDHOUSE("birdhouse", "Birdhouse", "decorations/birdhouse", 50, 52f, heightRatio = 1.45f),
    BUSH_BERRY("bush_berry", "Berry Bush", "decorations/bush_berry", 45, 64f, heightRatio = 0.90f),
    FLOWER_ARCH("flower_arch", "Flower Arch", "decorations/flower_arch", 130, 112f, heightRatio = 1.15f),
    TREE_CHERRY("tree_cherry", "Cherry Tree", "trees/tree_cherry", 160, 155f, heightRatio = 1.20f),
    TREE_AUTUMN("tree_autumn", "Maple Tree", "trees/tree_autumn", 140, 148f, heightRatio = 1.20f),
    TREE_APPLE("tree_apple", "Apple Tree", "trees/tree_apple", 150, 150f, heightRatio = 1.20f),
    TREE_ORANGE("tree_orange", "Orange Tree", "trees/tree_orange", 150, 150f, heightRatio = 1.20f),
    TREE_PINE("tree_pine", "Pine Tree", "trees/tree_pine", 110, 125f, heightRatio = 1.38f);

    companion object {
        fun fromId(id: String): DecorCatalog? = entries.find { it.id == id }
    }
}

@Immutable
data class PlacedDecor(
    val id: String,
    val decorId: String,
    val x: Float,
    val y: Float,
)

@Immutable
data class FarmOrder(
    val id: Int,
    val cropType: CropType,
    val requiredCount: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean = false,
)

@Immutable
data class FarmPlot(
    val id: Int,
    val gridCol: Int,
    val gridRow: Int,
    val x: Float,
    val y: Float,
    val zone: LandZone,
    val cropType: CropType? = null,
    val progress: Float = 0f,
    val watered: Boolean = false,
    val waterLevel: Float = 0f,
    val stage: GrowthStage = GrowthStage.EMPTY,
    val swayOffset: Float = 0f,
    val bounceAnim: Float = 0f,
    val isCustom: Boolean = false,
)

@Immutable
data class WorkerState(
    val id: Int,
    val name: String,
    val style: WorkerStyle,
    val x: Float,
    val y: Float,
    val facingRight: Boolean = true,
    val isMoving: Boolean = false,
    val task: WorkerTaskType = WorkerTaskType.IDLE,
    val roleMode: WorkerRoleMode = WorkerRoleMode.ALL,
    val assignedZone: LandZone? = null, // null = auto-balance evenly across all unlocked zones
    val targetPlotId: Int? = null,
    val carriedCrop: CropType? = null,
    val statusText: String = "Ready",
    val actionTimer: Float = 0f,
    val animTimer: Float = 0f,
    val idleWanderX: Float = 1080f,
    val idleWanderY: Float = 660f,
    val idleWaitTimer: Float = 0f,
)

@Immutable
data class PlayerState(
    val x: Float = 1120f,
    val y: Float = 760f,
    val facingRight: Boolean = true,
    val facingBack: Boolean = false,
    val isMoving: Boolean = false,
    val actionAnim: ToolType? = null,
    val actionTimer: Float = 0f,
    val animTimer: Float = 0f,
    val selectedTool: ToolType = ToolType.SMART,
    val selectedSeed: CropType = CropType.TOMATO,
    val targetPlotId: Int? = null,
    val walkTargetX: Float? = null,
    val walkTargetY: Float? = null,
    val xp: Int = 0,
    val level: Int = 1,
)

@Immutable
data class LivestockEntity(
    val id: Int,
    val kind: LivestockKind,
    val name: String,
    val x: Float,
    val y: Float,
    val homeX: Float,
    val homeY: Float,
    val targetX: Float,
    val targetY: Float,
    val waitTimer: Float = 1.5f,
    val facingRight: Boolean = true,
    val hunger: Float = 0.85f,          // 0..1; when < 0.15 production pauses!
    val productProgress: Float = 0f,    // 0..1; when >= 1 milk/egg ready!
    val hopPhase: Float = 0f,
    val spriteVariant: String? = null,  // e.g. cow_calf or rooster or chick_1 for visual variety
) {
    val isHungry: Boolean get() = hunger < 0.38f
    val isStarving: Boolean get() = hunger <= 0.15f
    val productReady: Boolean get() = productProgress >= 1f
    val displaySprite: String get() = spriteVariant ?: if (!facingRight && waitTimer > 1.2f && kind == LivestockKind.COW) kind.restSpriteKey else kind.spriteKey
}

@Immutable
data class AmbientAnimal(
    val id: Int,
    val spriteKey: String,
    val homeX: Float,
    val homeY: Float,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val waitTimer: Float,
    val facingRight: Boolean,
    val width: Float,
    val wanderRadius: Float,
    val hopPhase: Float,
    val product: AnimalProduct? = null,
    val productProgress: Float = 0f, // 0..1; when >= 1f ready to collect!
) {
    val productReady: Boolean get() = product != null && productProgress >= 1f
}

@Immutable
data class WorldProp(
    val id: String,
    val spriteKey: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val category: PropCategory,
    val interactivePanel: ActivePanel = ActivePanel.NONE,
    val label: String? = null,
    val isLightSource: Boolean = false,
)

enum class PropCategory {
    GROUND_DECOR,
    WATER,
    BUILDING,
    TREE,
    FENCE,
    PROP
}

@Immutable
data class FloatingFeedback(
    val id: Int,
    val text: String,
    val x: Float,
    val y: Float,
    val age: Float = 0f,
    val duration: Float = 1.4f,
    val kind: FeedbackKind = FeedbackKind.GOLD,
)

enum class FeedbackKind {
    GOLD, HARVEST, WATER, PLANT, INFO, BONUS
}

@Immutable
data class WorldParticle(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val age: Float = 0f,
    val maxAge: Float = 0.65f,
    val kind: ParticleKind = ParticleKind.SPARKLE,
)

enum class ParticleKind {
    WATER_DROP, SPARKLE, DIRT_PUFF, LEAF, COIN_DOT
}

@Immutable
data class FarmUpgrades(
    val wateringCanLevel: Int = 1,
    val harvestBasketLevel: Int = 1,
    val bootsLevel: Int = 1,
    val workerTrainingLevel: Int = 1,
    val greenhouseLevel: Int = 1,     // +0%, +22%, +48% global crop growth speed
    val windmillLevel: Int = 1,       // +0%, +18%, +38% market sell multiplier
    val barnLevel: Int = 1,           // +0%, +35%, +75% animal product speed + double chance
    val sprinklerUnlocked: Boolean = false,
) {
    val playerWalkSpeed: Float get() = when (bootsLevel) {
        1 -> 260f
        2 -> 325f
        else -> 395f
    }
    val workerSpeedBonus: Float get() = when (workerTrainingLevel) {
        1 -> 1.0f
        2 -> 1.32f
        else -> 1.65f
    }
    val doubleHarvestChance: Float get() = when (harvestBasketLevel) {
        1 -> 0f
        2 -> 0.28f
        else -> 0.55f
    }
    val splashWaterRange: Float get() = when (wateringCanLevel) {
        1 -> 0f
        2 -> 115f
        else -> 175f
    }
    val splashWaterCount: Int get() = when (wateringCanLevel) {
        1 -> 0
        2 -> 2
        else -> 5
    }
    val growthSpeedMultiplier: Float get() = when (greenhouseLevel) {
        1 -> 1.0f
        2 -> 1.24f
        else -> 1.50f
    }
    val marketPriceMultiplier: Float get() = when (windmillLevel) {
        1 -> 1.0f
        2 -> 1.18f
        else -> 1.38f
    }
    val animalSpeedMultiplier: Float get() = when (barnLevel) {
        1 -> 1.0f
        2 -> 1.35f
        else -> 1.75f
    }
}

@Immutable
data class TimeState(
    val day: Int = 1,
    val minutesOfDay: Float = 480f,
    val weather: WeatherType = WeatherType.SUNNY,
    val speedMultiplier: Int = 1,
    val hotCrop: CropType = CropType.TOMATO,
) {
    val season: Season get() = Season.forDay(day)
    val isPaused: Boolean get() = speedMultiplier == 0
    val hour24: Int get() = ((minutesOfDay.toInt() / 60) % 24)
    val minute: Int get() = (minutesOfDay.toInt() % 60)
    val formattedClock: String
        get() {
            val h = hour24
            val suffix = if (h < 12) "AM" else "PM"
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val mm = ((minute / 10) * 10).toString().padStart(2, '0')
            return "$h12:$mm $suffix"
        }

    val nightStrength: Float
        get() = when {
            minutesOfDay < 330f -> 0.55f
            minutesOfDay < 420f -> 0.55f * (1f - (minutesOfDay - 330f) / 90f)
            minutesOfDay < 1050f -> 0f
            minutesOfDay < 1200f -> (minutesOfDay - 1050f) / 150f * 0.56f
            else -> 0.56f
        }

    val sunsetStrength: Float
        get() = when {
            minutesOfDay in 990f..1140f -> {
                val t = (minutesOfDay - 990f) / 150f
                kotlin.math.sin(t * kotlin.math.PI).toFloat() * 0.25f
            }
            minutesOfDay in 360f..450f -> {
                val t = (minutesOfDay - 360f) / 90f
                kotlin.math.sin(t * kotlin.math.PI).toFloat() * 0.18f
            }
            else -> 0f
        }
}

@Immutable
data class CameraState(
    val x: Float = 1120f,
    val y: Float = 760f,
    val zoom: Float = 1.0f,
    val followPlayer: Boolean = true,
)

@Immutable
data class GameSettings(
    val autoSellEnabled: Boolean = false,
    val autoReplantEnabled: Boolean = false,
    val autoBuySeedsEnabled: Boolean = false,
    val dayNightCycleEnabled: Boolean = true,
    val showJoystick: Boolean = true,
    val showPlotHints: Boolean = true,
    val showMinimap: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

@Immutable
data class GameUiState(
    val money: Int = 240,
    val totalEarned: Int = 0,
    val totalHarvested: Int = 0,
    val player: PlayerState = PlayerState(),
    val time: TimeState = TimeState(),
    val camera: CameraState = CameraState(),
    val plots: List<FarmPlot> = emptyList(),
    val unlockedZones: Set<LandZone> = setOf(LandZone.STARTER),
    val workers: List<WorkerState> = emptyList(),
    val seedInventory: Map<CropType, Int> = emptyMap(),
    val cropStorage: Map<CropType, Int> = emptyMap(),
    val productStorage: Map<AnimalProduct, Int> = emptyMap(),
    val feedInventory: Map<AnimalFeed, Int> = emptyMap(),
    val livestock: List<LivestockEntity> = emptyList(),
    val cowTroughFood: Float = 75f,       // 0..100
    val chickenTroughFood: Float = 75f,   // 0..100
    val cowFarmLevel: Int = 1,
    val chickenFarmLevel: Int = 1,
    val orders: List<FarmOrder> = emptyList(),
    val placedDecor: List<PlacedDecor> = emptyList(),
    val pendingDecor: DecorCatalog? = null,
    val pendingPlotBrush: PlotBrush? = null,
    val removeModeEnabled: Boolean = false,
    val props: List<WorldProp> = emptyList(),
    val animals: List<AmbientAnimal> = emptyList(),
    val feedback: List<FloatingFeedback> = emptyList(),
    val particles: List<WorldParticle> = emptyList(),
    val upgrades: FarmUpgrades = FarmUpgrades(),
    val harvestStreak: Int = 0,
    val harvestStreakTimer: Float = 0f,
    val activePanel: ActivePanel = ActivePanel.NONE,
    val settings: GameSettings = GameSettings(),
    val selectedPlotId: Int? = null,
    val lastSavedLabel: String = "Just now",
    val tickNonce: Long = 0L,
    val animTimeSec: Float = 0f,
    val statusBanner: String? = null,
    val statusBannerAge: Float = 0f,
    val ordersCompletedTotal: Int = 0,
) {
    val totalSeeds: Int get() = seedInventory.values.sum()
    val totalStoredCrops: Int get() = cropStorage.values.sum()
    val totalStoredProducts: Int get() = productStorage.values.sum()
    val totalStoredItems: Int get() = totalStoredCrops + totalStoredProducts
    val totalFeedCount: Int get() = feedInventory.values.sum()
    val cowCount: Int get() = livestock.count { it.kind == LivestockKind.COW }
    val chickenCount: Int get() = livestock.count { it.kind == LivestockKind.CHICKEN }
    val cowCapacity: Int get() = 4 + (cowFarmLevel - 1) * 2
    val chickenCapacity: Int get() = 6 + (chickenFarmLevel - 1) * 3
    val readyLivestockCount: Int get() = livestock.count { it.productReady }
    val hungryLivestockCount: Int get() = livestock.count { it.isHungry }
    val cowWorkerCount: Int get() = workers.count { it.roleMode == WorkerRoleMode.COW_CARE }
    val chickenWorkerCount: Int get() = workers.count { it.roleMode == WorkerRoleMode.CHICKEN_CARE }
    fun effectiveSellPrice(crop: CropType): Int {
        val hotMult = if (crop == time.hotCrop) 1.5f else 1.0f
        return (crop.sellPrice * hotMult * upgrades.marketPriceMultiplier).toInt()
    }
    fun effectiveProductPrice(product: AnimalProduct): Int =
        (product.sellPrice * upgrades.marketPriceMultiplier).toInt()
    val totalStorageValue: Int
        get() = cropStorage.entries.sumOf { (c, n) -> effectiveSellPrice(c) * n } +
            productStorage.entries.sumOf { (p, n) -> effectiveProductPrice(p) * n }
    val matureCount: Int
        get() = plots.count { it.zone in unlockedZones && it.stage == GrowthStage.MATURE }
    val dryCount: Int
        get() = plots.count { it.zone in unlockedZones && it.cropType != null && !it.watered && it.stage != GrowthStage.MATURE }
    val readyAnimalCount: Int
        get() = animals.count { it.productReady } + readyLivestockCount
    val readyOrderCount: Int
        get() = orders.count { !it.claimed && (cropStorage[it.cropType] ?: 0) >= it.requiredCount }
}

// ---------- Persistent JSON Save Models (v3, backward-compatible) ----------

@JsonClass(generateAdapter = true)
data class PlotSaveDto(
    val id: Int,
    val cropId: String?,
    val progress: Float,
    val watered: Boolean,
    val waterLevel: Float,
)

@JsonClass(generateAdapter = true)
data class WorkerSaveDto(
    val id: Int,
    val name: String,
    val styleId: String,
    val x: Float,
    val y: Float,
    val carriedCropId: String?,
    val roleModeName: String = "ALL",
    val assignedZoneId: String? = null,
)

@JsonClass(generateAdapter = true)
data class PlacedDecorSaveDto(
    val id: String,
    val decorId: String,
    val x: Float,
    val y: Float,
)

@JsonClass(generateAdapter = true)
data class FarmOrderSaveDto(
    val id: Int,
    val cropId: String,
    val requiredCount: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
)

@JsonClass(generateAdapter = true)
data class LivestockSaveDto(
    val id: Int,
    val kindId: String,
    val name: String,
    val x: Float,
    val y: Float,
    val hunger: Float,
    val productProgress: Float,
    val spriteVariant: String? = null,
)

@JsonClass(generateAdapter = true)
data class CustomPlotSaveDto(
    val id: Int,
    val x: Float,
    val y: Float,
    val cropId: String?,
    val progress: Float,
    val watered: Boolean,
    val waterLevel: Float,
)

@JsonClass(generateAdapter = true)
data class GameSaveDto(
    val version: Int = 6,
    val money: Int,
    val totalEarned: Int,
    val totalHarvested: Int,
    val playerX: Float,
    val playerY: Float,
    val playerXp: Int,
    val playerLevel: Int,
    val selectedSeedId: String,
    val unlockedZoneIds: List<String>,
    val plots: List<PlotSaveDto>,
    val customPlots: List<CustomPlotSaveDto> = emptyList(),
    val workers: List<WorkerSaveDto>,
    val seeds: Map<String, Int>,
    val storage: Map<String, Int>,
    val products: Map<String, Int> = emptyMap(),
    val feedInventory: Map<String, Int> = emptyMap(),
    val livestock: List<LivestockSaveDto> = emptyList(),
    val cowTroughFood: Float = 75f,
    val chickenTroughFood: Float = 75f,
    val cowFarmLevel: Int = 1,
    val chickenFarmLevel: Int = 1,
    val orders: List<FarmOrderSaveDto> = emptyList(),
    val placedDecor: List<PlacedDecorSaveDto> = emptyList(),
    val ordersCompletedTotal: Int = 0,
    val day: Int,
    val minutesOfDay: Float,
    val weatherName: String,
    val autoSellEnabled: Boolean,
    val autoReplantEnabled: Boolean = false,
    val autoBuySeedsEnabled: Boolean = false,
    val dayNightCycleEnabled: Boolean,
    val showJoystick: Boolean,
    val showPlotHints: Boolean,
    val showMinimap: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val cameraZoom: Float,
    val savedAtEpochMs: Long,
    val wateringCanLevel: Int = 1,
    val harvestBasketLevel: Int = 1,
    val bootsLevel: Int = 1,
    val workerTrainingLevel: Int = 1,
    val greenhouseLevel: Int = 1,
    val windmillLevel: Int = 1,
    val barnLevel: Int = 1,
    val sprinklerUnlocked: Boolean = false,
    val hotCropId: String = "tomato",
)
