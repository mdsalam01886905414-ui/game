package com.example.game.assets

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.game.model.CropType
import com.example.game.model.GrowthStage
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads and caches all extracted transparent PNG sprites from app/src/main/assets/sprites/.
 */
class SpriteBank(private val context: Context) {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()
    private val failed = ConcurrentHashMap<String, Boolean>()

    fun preloadAll() {
        val keys = listOf(
            // Terrain & Soil
            "terrain/grass_clean", "terrain/grass_flower_1", "terrain/grass_flower_2",
            "terrain/grass_flower_3", "terrain/grass_bush", "terrain/dirt_patch",
            "terrain/path_cobble", "terrain/path_sandstone", "terrain/path_wood", "terrain/plaza_circle",
            "soil/soil_dry", "soil/soil_wet", "soil/soil_empty",
            // Buildings & Water
            "buildings/farmhouse", "buildings/market_stall", "buildings/barn",
            "buildings/well", "buildings/greenhouse", "buildings/windmill",
            "buildings/shed_wood", "buildings/silo",
            "buildings/cow_barn", "buildings/chicken_coop", "buildings/hay_shed", "buildings/water_tower",
            "water/pond_large", "water/pond_small", "water/pond_deck",
            // Trees
            "trees/tree_green", "trees/tree_cherry", "trees/tree_pine",
            "trees/tree_apple", "trees/tree_orange", "trees/tree_autumn",
            // Fences
            "fences/fence_wood", "fences/fence_gate", "fences/stone_wall",
            "fences/fence_short", "fences/fence_gate_wood", "fences/fence_cow_long",
            // Decorations & Livestock Props
            "decorations/bush_green", "decorations/bush_berry", "decorations/bush_flower",
            "decorations/flower_red", "decorations/flower_purple", "decorations/flower_yellow",
            "decorations/flower_blue", "decorations/sunflower", "decorations/planter_flower",
            "decorations/planter_sun", "decorations/rock_big", "decorations/rock_small",
            "decorations/log", "decorations/stump", "decorations/haystack",
            "decorations/barrel", "decorations/crate", "decorations/wagon",
            "decorations/lamp_post", "decorations/signpost", "decorations/birdhouse",
            "decorations/bench_wood", "decorations/mailbox", "decorations/pumpkins",
            "decorations/mushrooms", "decorations/flower_arch", "decorations/harvest_basket",
            "decorations/milk_can", "decorations/feed_sack_cow", "decorations/egg_basket_full",
            "decorations/well_flowers", "decorations/hay_bale_round", "decorations/hay_bale_roll",
            "decorations/hay_bale_double", "decorations/trough_water", "decorations/trough_hay",
            "decorations/trough_feed", "decorations/feed_bucket", "decorations/chicken_bowls",
            "decorations/egg_basket", "decorations/pumpkin_big", "decorations/veggie_vine",
            "decorations/veggie_trellis",
            // Animals
            "animals/cow", "animals/sheep", "animals/hen", "animals/duck",
            "animals/horse", "animals/bunny",
            "animals/cow_walk", "animals/cow_calf", "animals/cow_rest",
            "animals/rooster", "animals/chick_1", "animals/chick_2", "animals/pig",
            // Player
            "characters/player_idle_front", "characters/player_walk_front_1", "characters/player_walk_front_2",
            "characters/player_walk_right_1", "characters/player_walk_right_2", "characters/player_walk_right_3",
            "characters/player_hoe_1", "characters/player_hoe_2",
            "characters/player_water_1", "characters/player_water_2",
            "characters/player_harvest", "characters/player_back",
            // Workers
            "workers/worker_girl_idle", "workers/worker_girl_walk_1", "workers/worker_girl_walk_2",
            "workers/worker_girl_water", "workers/worker_girl_harvest", "workers/worker_girl_carry",
            "workers/worker_green_idle", "workers/worker_green_walk", "workers/worker_green_front",
            "workers/worker_blue_idle", "workers/worker_blue_carry", "workers/worker_blue_walk",
            "workers/worker_straw_walk_1", "workers/worker_straw_walk_2", "workers/worker_wheelbarrow",
            // Crop stages common
            "crop_stages/stage1_sprout", "crop_stages/stage2_small",
            // Tools & UI
            "tools/hoe", "tools/watering_can", "tools/seed_icon",
            "tools/hand_icon", "tools/water_icon", "tools/hoe_icon",
            "ui/avatar_farmer", "ui/coin", "ui/gem", "ui/money_bag", "ui/chest",
            "ui/btn_play", "ui/btn_pause", "ui/btn_ff", "ui/icon_shop",
            "ui/icon_backpack", "ui/icon_settings", "ui/icon_market",
            "ui/icon_star", "ui/icon_map",
            "ui/egg", "ui/milk", "ui/wool", "ui/order_board",
            "ui/jar_honey", "ui/jar_berry", "ui/icon_trophy", "ui/icon_gift",
            "ui/icon_chest", "ui/icon_exclamation",
            "ui/feed_wheat", "ui/feed_cow", "ui/feed_chicken", "ui/feed_hay", "ui/feed_grass",
        )
        keys.forEach { get(it) }
        CropType.entries.forEach { crop ->
            cropIcon(crop)
            seedBag(crop)
            cropStage(crop, GrowthStage.GROWING)
            cropStage(crop, GrowthStage.MATURE)
        }
    }

    fun get(key: String): ImageBitmap? {
        cache[key]?.let { return it }
        if (failed[key] == true) return null
        return try {
            val path = "sprites/$key.png"
            context.assets.open(path).use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    val img = bmp.asImageBitmap()
                    cache[key] = img
                    img
                } else {
                    failed[key] = true
                    null
                }
            }
        } catch (_: Exception) {
            failed[key] = true
            null
        }
    }

    fun cropIcon(crop: CropType): ImageBitmap? = get("crops/${crop.id}")
    fun seedBag(crop: CropType): ImageBitmap? = get("crops/seed_${crop.id}")

    fun cropStage(crop: CropType, stage: GrowthStage): ImageBitmap? = when (stage) {
        GrowthStage.EMPTY -> null
        GrowthStage.SEED -> get("crop_stages/stage1_sprout")
        GrowthStage.SMALL -> get("crop_stages/stage2_small")
        GrowthStage.GROWING -> get("crop_stages/${crop.id}_growing")
        GrowthStage.MATURE -> get("crop_stages/${crop.id}_mature")
    }
}
