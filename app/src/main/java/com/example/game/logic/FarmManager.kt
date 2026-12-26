package com.example.game.logic

import com.example.game.model.ActivePanel
import com.example.game.model.AmbientAnimal
import com.example.game.model.AnimalProduct
import com.example.game.model.FarmPlot
import com.example.game.model.LandZone
import com.example.game.model.LivestockEntity
import com.example.game.model.LivestockKind
import com.example.game.model.PropCategory
import com.example.game.model.Season
import com.example.game.model.WorldProp

/**
 * Clean 4-District Cozy Farm Masterplan (3840x2400) divided by Grand Crossroads:
 *  - Main Vertical Avenue: x = 2000 (1948..2052)
 *  - Grand Horizontal Boulevard: y = 1085 (1042..1128)
 *
 *  NW: Village & Homes District (Barn, Silo, Market, Well, Farmhouse, Shed, Greenhouse, Windmill)
 *  SW: Crop Fields District (ALL 8 crop zones / 108 plots in a neat symmetrical grid)
 *  NE: Livestock Farms District (Cow Farm & Chicken Farm side-by-side, cleanly fenced & separated)
 *  SE: Orchard, Flowers & Pond Park District (Symmetrical fruit tree rows, twin ponds & flower beds)
 */
object FarmManager {
    const val WORLD_WIDTH = 3840f
    const val WORLD_HEIGHT = 2400f
    const val TILE_SIZE = 88f
    const val PLOT_SIZE = 84f

    // Crossroads geometry (also used by FarmWorldCanvas)
    const val AVENUE_X = 2000f
    const val BOULEVARD_Y = 1085f

    // Village drop-off & well
    const val STORAGE_DROP_X = 1180f
    const val STORAGE_DROP_Y = 745f
    const val WELL_X = 1005f
    const val WELL_Y = 650f

    // NE Livestock District — Cow Farm (West half)
    const val COW_FARM_CENTER_X = 2495f
    const val COW_FARM_CENTER_Y = 760f
    const val COW_PASTURE_MIN_X = 2210f
    const val COW_PASTURE_MAX_X = 2780f
    const val COW_PASTURE_MIN_Y = 625f
    const val COW_PASTURE_MAX_Y = 895f
    const val COW_TROUGH_X = 2400f
    const val COW_TROUGH_Y = 740f

    // NE Livestock District — Chicken Farm (East half, separated by cobblestone lane at x=2890)
    const val CHICKEN_FARM_CENTER_X = 3270f
    const val CHICKEN_FARM_CENTER_Y = 760f
    const val CHICKEN_PASTURE_MIN_X = 3015f
    const val CHICKEN_PASTURE_MAX_X = 3530f
    const val CHICKEN_PASTURE_MIN_Y = 625f
    const val CHICKEN_PASTURE_MAX_Y = 895f
    const val CHICKEN_TROUGH_X = 3165f
    const val CHICKEN_TROUGH_Y = 745f

    fun createInitialPlots(): List<FarmPlot> {
        val plots = mutableListOf<FarmPlot>()
        var id = 1

        fun addField(zone: LandZone, originX: Float, originY: Float, cols: Int, rows: Int) {
            val step = 94f
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val px = originX + c * step
                    val py = originY + r * step
                    plots += FarmPlot(
                        id = id++,
                        gridCol = c,
                        gridRow = r,
                        x = px,
                        y = py,
                        zone = zone,
                        swayOffset = (id * 0.73f) % 6.28f,
                    )
                }
            }
        }

        // Preserve exact IDs 1..108 for 100% save compatibility — ALL grouped neatly in SW Crop District!
        // Row 1 (directly south of the Grand Boulevard, clean 94-99px walkways between blocks)
        addField(LandZone.STARTER, 1095f, 1270f, 4, 4)            // 1..16
        addField(LandZone.NORTH_ORCHARD, 630f, 1270f, 4, 3)       // 17..28
        addField(LandZone.EAST_VINEYARD, 1560f, 1270f, 4, 3)      // 29..40
        addField(LandZone.WEST_TERRACE, 260f, 1270f, 3, 4)        // 41..52

        // Row 2 (south of horizontal cobblestone service lane at y=1646)
        addField(LandZone.SOUTH_RIVER, 720f, 1740f, 8, 2)         // 53..68
        addField(LandZone.SOUTH_WEST_GARDEN, 260f, 1740f, 4, 3)   // 69..80

        // Row 3 & Row 2 East
        addField(LandZone.SOUTH_EAST_MEADOW, 720f, 2020f, 8, 2)   // 81..96
        addField(LandZone.FAR_EAST_FIELD, 1560f, 1740f, 4, 3)     // 97..108

        return plots
    }

    fun createStarterLivestock(): List<LivestockEntity> = listOf(
        LivestockEntity(
            id = 1,
            kind = LivestockKind.COW,
            name = "Daisy",
            x = 2340f, y = 805f,
            homeX = 2360f, homeY = 800f,
            targetX = 2410f, targetY = 815f,
            waitTimer = 1.6f, facingRight = true,
            hunger = 0.88f, productProgress = 0.72f, hopPhase = 0f,
            spriteVariant = "animals/cow_walk",
        ),
        LivestockEntity(
            id = 2,
            kind = LivestockKind.COW,
            name = "Buttercup",
            x = 2645f, y = 815f,
            homeX = 2630f, homeY = 805f,
            targetX = 2595f, targetY = 830f,
            waitTimer = 2.1f, facingRight = false,
            hunger = 0.82f, productProgress = 0.45f, hopPhase = 1.3f,
            spriteVariant = "animals/cow_calf",
        ),
        LivestockEntity(
            id = 3,
            kind = LivestockKind.CHICKEN,
            name = "Penny",
            x = 3115f, y = 805f,
            homeX = 3130f, homeY = 800f,
            targetX = 3180f, targetY = 815f,
            waitTimer = 1.0f, facingRight = true,
            hunger = 0.90f, productProgress = 0.92f, hopPhase = 0.4f,
            spriteVariant = "animals/hen",
        ),
        LivestockEntity(
            id = 4,
            kind = LivestockKind.CHICKEN,
            name = "Sunny",
            x = 3300f, y = 820f,
            homeX = 3310f, homeY = 810f,
            targetX = 3355f, targetY = 805f,
            waitTimer = 1.8f, facingRight = false,
            hunger = 0.85f, productProgress = 0.55f, hopPhase = 1.9f,
            spriteVariant = "animals/rooster",
        ),
        LivestockEntity(
            id = 5,
            kind = LivestockKind.CHICKEN,
            name = "Pip",
            x = 3435f, y = 795f,
            homeX = 3425f, homeY = 790f,
            targetX = 3395f, targetY = 835f,
            waitTimer = 1.3f, facingRight = true,
            hunger = 0.78f, productProgress = 0.30f, hopPhase = 2.8f,
            spriteVariant = "animals/chick_1",
        ),
    )

    fun createWorldProps(): List<WorldProp> {
        val props = mutableListOf<WorldProp>()

        // =========================================================================
        // 1. NW DISTRICT — VILLAGE & ALL HOUSES/BUILDINGS (Single Tidy Street!)
        // =========================================================================
        props += WorldProp(
            "barn", "buildings/barn", 470f, 610f, 224f, 192f,
            PropCategory.BUILDING, ActivePanel.INVENTORY, "Storage", isLightSource = true
        )
        props += WorldProp(
            "silo", "buildings/silo", 645f, 595f, 88f, 144f,
            PropCategory.BUILDING
        )
        props += WorldProp(
            "market_stall", "buildings/market_stall", 855f, 610f, 186f, 156f,
            PropCategory.BUILDING, ActivePanel.MARKET, "Market", isLightSource = true
        )
        props += WorldProp(
            "well", "buildings/well", WELL_X, WELL_Y, 102f, 140f,
            PropCategory.BUILDING, ActivePanel.NONE, null
        )
        props += WorldProp(
            "farmhouse", "buildings/farmhouse", 1180f, 610f, 256f, 206f,
            PropCategory.BUILDING, ActivePanel.INVENTORY, "Home", isLightSource = true
        )
        props += WorldProp(
            "shed", "buildings/shed_wood", 1410f, 610f, 142f, 122f,
            PropCategory.BUILDING, ActivePanel.WORKERS, "Workers"
        )
        props += WorldProp(
            "greenhouse", "buildings/greenhouse", 1635f, 610f, 206f, 166f,
            PropCategory.BUILDING, ActivePanel.SHOP, "Shop", isLightSource = true
        )
        props += WorldProp(
            "windmill", "buildings/windmill", 1840f, 625f, 140f, 204f,
            PropCategory.BUILDING, ActivePanel.UPGRADES, "Expand"
        )

        // Tidy village front-courtyard details (lined symmetrically along street & lawn)
        val villageDetails = listOf(
            Triple("decorations/haystack", 320f to 620f, 80f),
            Triple("decorations/wagon", 735f to 668f, 108f),
            Triple("decorations/barrel", 930f to 650f, 46f),
            Triple("decorations/mailbox", 1075f to 668f, 46f),
            Triple("decorations/planter_sun", 1095f to 628f, 86f),
            Triple("decorations/planter_flower", 1265f to 628f, 86f),
            Triple("decorations/crate", 1335f to 648f, 48f),
            Triple("decorations/harvest_basket", 1290f to 670f, 52f),
            Triple("decorations/flower_arch", 1180f to 730f, 112f),
            Triple("decorations/bench_wood", 965f to 845f, 78f),
            Triple("decorations/bench_wood", 1395f to 845f, 78f),
            Triple("decorations/pumpkins", 545f to 845f, 84f),
            Triple("decorations/pumpkin_big", 630f to 860f, 66f),
            Triple("decorations/veggie_trellis", 1745f to 840f, 94f),
            Triple("decorations/veggie_vine", 1665f to 855f, 68f),
            Triple("decorations/birdhouse", 1545f to 835f, 50f),
            Triple("decorations/signpost", 1295f to 960f, 62f),
        )
        villageDetails.forEachIndexed { i, (key, pos, w) ->
            props += WorldProp("village_prop_$i", key, pos.first, pos.second, w, w * 0.9f, PropCategory.PROP)
        }

        // Village southern courtyard neat fence line with 3 clean open gates (West Barn, Center Farmhouse, East Shed!)
        val villageFences = listOf(
            "fences/fence_wood" to (340f to 995f),
            "fences/fence_gate" to (539f to 995f),
            "fences/fence_cow_long" to (810f to 995f),
            "fences/fence_wood" to (1055f to 995f),
            "fences/fence_gate" to (1180f to 995f),
            "fences/fence_wood" to (1320f to 995f),
            "fences/fence_gate" to (1469f to 995f),
            "fences/fence_cow_long" to (1725f to 995f),
        )
        villageFences.forEachIndexed { i, (key, pos) ->
            val w = if (key == "fences/fence_cow_long") 350f else 118f
            props += WorldProp("village_fence_$i", key, pos.first, pos.second, w, 56f, PropCategory.FENCE)
        }

        // =========================================================================
        // 2. NE DISTRICT — LIVESTOCK FARMS (Cow Farm & Chicken Farm Side-by-Side!)
        // =========================================================================
        // ---- Cow Farm (West half: x = 2145..2840) ----
        props += WorldProp(
            "water_tower", "buildings/water_tower", 2215f, 580f, 114f, 180f,
            PropCategory.BUILDING, ActivePanel.NONE, null
        )
        props += WorldProp(
            "cow_barn", "buildings/cow_barn", 2490f, 565f, 286f, 218f,
            PropCategory.BUILDING, ActivePanel.LIVESTOCK, "Cow Farm", isLightSource = true
        )
        props += WorldProp(
            "hay_shed", "buildings/hay_shed", 2745f, 585f, 178f, 158f,
            PropCategory.BUILDING, ActivePanel.LIVESTOCK, null
        )
        props += WorldProp("cow_trough_hay", "decorations/trough_hay", COW_TROUGH_X, COW_TROUGH_Y, 134f, 64f, PropCategory.PROP)
        props += WorldProp("cow_trough_water", "decorations/trough_water", 2600f, 740f, 116f, 66f, PropCategory.PROP)
        props += WorldProp("cow_milk_can_1", "decorations/milk_can", 2295f, 610f, 44f, 64f, PropCategory.PROP)
        props += WorldProp("cow_milk_can_2", "decorations/milk_can", 2332f, 615f, 40f, 60f, PropCategory.PROP)
        props += WorldProp("cow_feed_sack", "decorations/feed_sack_cow", 2690f, 645f, 56f, 68f, PropCategory.PROP)
        props += WorldProp("cow_hay_double", "decorations/hay_bale_double", 2775f, 725f, 76f, 74f, PropCategory.PROP)
        props += WorldProp("cow_hay_round", "decorations/hay_bale_round", 2235f, 725f, 70f, 70f, PropCategory.PROP)
        props += WorldProp("cow_hay_roll", "decorations/hay_bale_roll", 2750f, 845f, 64f, 58f, PropCategory.PROP)
        props += WorldProp("cow_sign", "decorations/signpost", 2150f, 920f, 58f, 70f, PropCategory.PROP)

        val cowFences = listOf(
            "fences/fence_cow_long" to (2320f to 405f),
            "fences/fence_cow_long" to (2675f to 405f),
            "fences/fence_cow_long" to (2320f to 965f),
            "fences/fence_gate" to (2550f to 965f),
            "fences/fence_wood" to (2725f to 965f),
            "fences/fence_wood" to (2155f to 770f),
            "fences/fence_wood" to (2830f to 770f),
        )
        cowFences.forEachIndexed { i, (key, pos) ->
            val w = if (key == "fences/fence_cow_long") 350f else 118f
            props += WorldProp("cow_fence_$i", key, pos.first, pos.second, w, 58f, PropCategory.FENCE)
        }

        // ---- Chicken Farm (East half: x = 2955..3600) ----
        props += WorldProp(
            "chicken_coop", "buildings/chicken_coop", 3240f, 575f, 262f, 198f,
            PropCategory.BUILDING, ActivePanel.LIVESTOCK, "Chicken Farm", isLightSource = true
        )
        props += WorldProp("chick_well", "decorations/well_flowers", 3485f, 595f, 96f, 126f, PropCategory.PROP)
        props += WorldProp("chick_trough_feed", "decorations/trough_feed", CHICKEN_TROUGH_X, CHICKEN_TROUGH_Y, 118f, 74f, PropCategory.PROP)
        props += WorldProp("chick_bowls", "decorations/chicken_bowls", 3355f, 745f, 86f, 60f, PropCategory.PROP)
        props += WorldProp("chick_egg_full", "decorations/egg_basket_full", 3045f, 645f, 56f, 58f, PropCategory.PROP)
        props += WorldProp("chick_egg_bask", "decorations/egg_basket", 3095f, 655f, 56f, 52f, PropCategory.PROP)
        props += WorldProp("chick_bucket", "decorations/feed_bucket", 3440f, 650f, 54f, 56f, PropCategory.PROP)
        props += WorldProp("chick_hay_roll", "decorations/hay_bale_roll", 3490f, 740f, 62f, 58f, PropCategory.PROP)
        props += WorldProp("chick_sign", "decorations/signpost", 2960f, 920f, 58f, 70f, PropCategory.PROP)

        val chickenFences = listOf(
            "fences/fence_cow_long" to (3120f to 405f),
            "fences/fence_cow_long" to (3465f to 405f),
            "fences/fence_cow_long" to (3120f to 965f),
            "fences/fence_gate" to (3350f to 965f),
            "fences/fence_wood" to (3525f to 965f),
            "fences/fence_wood" to (2965f to 770f),
            "fences/fence_wood" to (3590f to 770f),
        )
        chickenFences.forEachIndexed { i, (key, pos) ->
            val w = if (key == "fences/fence_cow_long") 350f else 118f
            props += WorldProp("chick_fence_$i", key, pos.first, pos.second, w, 58f, PropCategory.FENCE)
        }

        // =========================================================================
        // 3. SW DISTRICT — CLEAN BORDER ACCENTS FOR CROP FIELDS (NO clutter!)
        // =========================================================================
        val fieldBorders = listOf(
            "fences/stone_wall" to (420f to 1180f),
            "fences/stone_wall" to (780f to 1180f),
            "fences/stone_wall" to (1560f to 1180f),
            "fences/stone_wall" to (1820f to 1180f),
        )
        fieldBorders.forEachIndexed { i, (key, pos) ->
            props += WorldProp("field_wall_$i", key, pos.first, pos.second, 124f, 48f, PropCategory.FENCE)
        }
        props += WorldProp("field_trellis_l", "decorations/veggie_trellis", 1018f, 1225f, 88f, 114f, PropCategory.PROP)
        props += WorldProp("field_trellis_r", "decorations/veggie_trellis", 1475f, 1225f, 88f, 114f, PropCategory.PROP)
        props += WorldProp("field_sign", "decorations/signpost", 990f, 1185f, 58f, 70f, PropCategory.PROP)

        // =========================================================================
        // 4. SE DISTRICT — FRUIT ORCHARD, TWIN PONDS & FLOWER GARDEN PARK
        // =========================================================================
        // Scenic twin ponds centered symmetrically in the park
        props += WorldProp("pond_main", "water/pond_large", 2600f, 1870f, 240f, 162f, PropCategory.WATER)
        props += WorldProp("pond_deck", "water/pond_deck", 3200f, 1870f, 215f, 146f, PropCategory.WATER)
        props += WorldProp("park_arch", "decorations/flower_arch", 2900f, 1745f, 118f, 130f, PropCategory.PROP)
        props += WorldProp("park_bench_1", "decorations/bench_wood", 2790f, 1895f, 78f, 56f, PropCategory.PROP)
        props += WorldProp("park_bench_2", "decorations/bench_wood", 3010f, 1895f, 78f, 56f, PropCategory.PROP)
        props += WorldProp("park_pig", "animals/pig", 2400f, 1855f, 66f, 50f, PropCategory.PROP)
        props += WorldProp("park_rock", "decorations/rock_big", 3405f, 1865f, 66f, 54f, PropCategory.PROP)
        props += WorldProp("park_mush", "decorations/mushrooms", 3470f, 1880f, 52f, 44f, PropCategory.PROP)

        // Two spotless symmetrical rows of fruit & shade trees (260px uniform spacing!)
        val orchardRow1 = listOf(
            "trees/tree_apple" to 2260f,
            "trees/tree_orange" to 2520f,
            "trees/tree_cherry" to 2780f,
            "trees/tree_apple" to 3040f,
            "trees/tree_orange" to 3300f,
            "trees/tree_cherry" to 3560f,
        )
        val orchardRow2 = listOf(
            "trees/tree_green" to 2260f,
            "trees/tree_cherry" to 2520f,
            "trees/tree_green" to 2780f,
            "trees/tree_autumn" to 3040f,
            "trees/tree_apple" to 3300f,
            "trees/tree_green" to 3560f,
        )
        (orchardRow1.map { Triple(it.first, it.second, 1380f) } + orchardRow2.map { Triple(it.first, it.second, 1605f) })
            .forEachIndexed { idx, (key, x, y) ->
                val w = if (key == "trees/tree_cherry") 162f else 150f
                props += WorldProp("orchard_tree_$idx", key, x, y, w, w * 1.18f, PropCategory.TREE)
            }

        // Symmetrical Flower Garden Beds along the southern park promenade (y = 2005 & y = 2115)
        val flowerBedTop = listOf(
            "decorations/planter_flower",
            "decorations/bush_flower",
            "decorations/planter_sun",
            "decorations/bush_berry",
            "decorations/flower_arch",
            "decorations/bush_berry",
            "decorations/planter_sun",
            "decorations/bush_flower",
            "decorations/planter_flower",
        )
        flowerBedTop.forEachIndexed { i, key ->
            val x = 2260f + i * 160f
            val w = if (key == "decorations/flower_arch") 108f else 78f
            props += WorldProp("garden_top_$i", key, x, 2005f, w, w * 0.85f, PropCategory.PROP)
        }
        val flowerBedBot = listOf(
            "decorations/sunflower",
            "decorations/flower_red",
            "decorations/flower_yellow",
            "decorations/flower_blue",
            "decorations/flower_purple",
            "decorations/flower_red",
            "decorations/flower_yellow",
            "decorations/flower_blue",
            "decorations/sunflower",
        )
        flowerBedBot.forEachIndexed { i, key ->
            val x = 2260f + i * 160f
            props += WorldProp("garden_bot_$i", key, x, 2110f, 48f, 52f, PropCategory.PROP)
        }

        // =========================================================================
        // 5. NEAT GRAND BOULEVARD LANTERNS (warm evening lighting along avenues!)
        // =========================================================================
        val lamps = listOf(
            // Village street & plaza
            785f to 735f,
            1095f to 735f,
            1265f to 735f,
            1545f to 735f,
            1910f to 1015f,
            2090f to 1015f,
            1910f to 1160f,
            2090f to 1160f,
            // Livestock district gates
            2480f to 1015f,
            3280f to 1015f,
            // Crop district crossroads
            1015f to 1650f,
            1490f to 1650f,
            // Park pond promenade
            2825f to 1765f,
            2975f to 1765f,
        )
        lamps.forEachIndexed { i, (x, y) ->
            props += WorldProp("lamp_$i", "decorations/lamp_post", x, y, 42f, 88f, PropCategory.PROP, isLightSource = true)
        }

        // =========================================================================
        // 6. CLEAN OUTER PERIMETER PINE FRAME (uniformly spaced on world edges!)
        // =========================================================================
        val borderTrees = mutableListOf<Pair<Float, Float>>()
        for (x in 140..3700 step 320) {
            if (x in 1900..2100) continue
            borderTrees += x.toFloat() to 255f
            borderTrees += x.toFloat() to 2295f
        }
        for (y in 520..2020 step 360) {
            if (y in 980..1180) continue
            borderTrees += 105f to y.toFloat()
            borderTrees += 3735f to y.toFloat()
        }
        borderTrees.forEachIndexed { i, (x, y) ->
            val key = if (i % 2 == 0) "trees/tree_pine" else "trees/tree_green"
            val w = if (key == "trees/tree_pine") 132f else 148f
            props += WorldProp("border_tree_$i", key, x, y, w, w * 1.18f, PropCategory.TREE)
        }

        return props
    }

    fun createAmbientAnimals(): List<AmbientAnimal> = listOf(
        // Sheep & Horse peacefully inside the Cow Farm Sanctuary corner
        AmbientAnimal(
            id = 2, spriteKey = "animals/sheep", homeX = 2285f, homeY = 850f,
            x = 2285f, y = 850f, targetX = 2320f, targetY = 860f,
            waitTimer = 2.2f, facingRight = false, width = 60f, wanderRadius = 55f, hopPhase = 1.2f,
            product = AnimalProduct.WOOL, productProgress = 0.55f,
        ),
        AmbientAnimal(
            id = 3, spriteKey = "animals/horse", homeX = 2715f, homeY = 835f,
            x = 2715f, y = 835f, targetX = 2690f, targetY = 855f,
            waitTimer = 2.8f, facingRight = false, width = 82f, wanderRadius = 55f, hopPhase = 2.1f,
            product = null, productProgress = 0f,
        ),
        // Duck & Bunny enjoying the scenic Orchard Pond Park!
        AmbientAnimal(
            id = 5, spriteKey = "animals/duck", homeX = 2725f, homeY = 1885f,
            x = 2725f, y = 1885f, targetX = 2750f, targetY = 1905f,
            waitTimer = 1.6f, facingRight = true, width = 42f, wanderRadius = 48f, hopPhase = 0.7f,
            product = AnimalProduct.EGG, productProgress = 0.65f,
        ),
        AmbientAnimal(
            id = 6, spriteKey = "animals/bunny", homeX = 3045f, homeY = 1795f,
            x = 3045f, y = 1795f, targetX = 3080f, targetY = 1810f,
            waitTimer = 1.1f, facingRight = true, width = 40f, wanderRadius = 58f, hopPhase = 2.4f,
            product = null, productProgress = 0f,
        ),
    )

    fun seasonTreeSprite(baseKey: String, season: Season): String {
        if (baseKey == "trees/tree_pine") return baseKey
        return when (season) {
            Season.SPRING -> if (baseKey == "trees/tree_autumn") "trees/tree_cherry" else baseKey
            Season.SUMMER -> if (baseKey == "trees/tree_autumn") "trees/tree_green" else baseKey
            Season.AUTUMN -> when (baseKey) {
                "trees/tree_cherry", "trees/tree_green" -> "trees/tree_autumn"
                else -> baseKey
            }
            Season.WINTER -> when (baseKey) {
                "trees/tree_cherry", "trees/tree_apple", "trees/tree_orange" -> "trees/tree_pine"
                else -> baseKey
            }
        }
    }

    fun isWalkable(x: Float, y: Float): Boolean {
        if (x < 130f || x > WORLD_WIDTH - 130f || y < 270f || y > WORLD_HEIGHT - 130f) return false
        // Scenic twin ponds in SE Orchard Park
        if (x in 2495f..2705f && y in 1745f..1870f) return false
        if (x in 3105f..3295f && y in 1755f..1870f) return false
        // Village buildings row (NW)
        if (x in 370f..570f && y in 445f..595f) return false    // Barn
        if (x in 1070f..1290f && y in 430f..590f) return false  // Farmhouse
        if (x in 1545f..1725f && y in 460f..590f) return false  // Greenhouse
        // Livestock buildings (NE)
        if (x in 2365f..2615f && y in 380f..550f) return false  // Cow Barn
        if (x in 3125f..3355f && y in 405f..560f) return false  // Chicken Coop
        return true
    }
}
