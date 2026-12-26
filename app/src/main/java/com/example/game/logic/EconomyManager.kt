package com.example.game.logic

import com.example.game.model.CropType

/**
 * Handles seed purchasing, crop selling, pricing, and level progression helpers.
 */
object EconomyManager {
    fun seedBundleCost(crop: CropType, count: Int): Int = crop.seedPrice * count

    fun cropValue(crop: CropType, count: Int): Int = crop.sellPrice * count

    fun totalStorageValue(storage: Map<CropType, Int>): Int =
        storage.entries.sumOf { (crop, count) -> cropValue(crop, count) }

    fun xpForNextLevel(level: Int): Int = 40 + (level - 1) * 35

    fun addXp(currentXp: Int, currentLevel: Int, gain: Int): Pair<Int, Int> {
        var xp = currentXp + gain
        var level = currentLevel
        while (xp >= xpForNextLevel(level)) {
            xp -= xpForNextLevel(level)
            level += 1
        }
        return xp to level
    }
}
