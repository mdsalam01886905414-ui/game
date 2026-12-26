package com.example.game.logic

import com.example.game.model.CropType
import com.example.game.model.FarmPlot
import com.example.game.model.GrowthStage
import com.example.game.model.Season
import com.example.game.model.WeatherType
import kotlin.math.max
import kotlin.math.min

/**
 * Handles independent crop growth, watering drain, rain hydration, seasons, and stage transitions.
 */
object CropManager {
    fun stageForProgress(crop: CropType?, progress: Float): GrowthStage {
        if (crop == null) return GrowthStage.EMPTY
        return when {
            progress < 0.25f -> GrowthStage.SEED
            progress < 0.58f -> GrowthStage.SMALL
            progress < 1.0f -> GrowthStage.GROWING
            else -> GrowthStage.MATURE
        }
    }

    fun advancePlot(
        plot: FarmPlot,
        gameDeltaSec: Float,
        weather: WeatherType,
        season: Season = Season.SPRING,
        sprinklerActive: Boolean = false,
        growthMultiplier: Float = 1f,
    ): FarmPlot {
        var nextBounce = max(0f, plot.bounceAnim - gameDeltaSec * 3.5f)
        val crop = plot.cropType ?: return plot.copy(bounceAnim = nextBounce)

        if (plot.stage == GrowthStage.MATURE) {
            return plot.copy(
                bounceAnim = nextBounce,
                watered = true,
                waterLevel = 1f,
            )
        }

        var water = plot.waterLevel
        var watered = plot.watered

        // Rain or unlocked Auto-Sprinkler keeps planted plots continuously hydrated!
        if (weather == WeatherType.RAINY || sprinklerActive) {
            water = min(1f, water + gameDeltaSec * (if (sprinklerActive) 0.40f else 0.22f))
            watered = water > 0.1f
        } else if (watered) {
            // Water slowly evaporates; winter preserves soil moisture longer.
            val baseDrain = if (weather == WeatherType.BREEZE) 0.020f else 0.015f
            val drainRate = if (season == Season.WINTER) baseDrain * 0.65f else baseDrain
            water = max(0f, water - gameDeltaSec * drainRate)
            if (water <= 0.02f) {
                watered = false
                water = 0f
            }
        }

        if (!watered) {
            // Dry crops pause growth until watered!
            return plot.copy(watered = false, waterLevel = 0f, bounceAnim = nextBounce)
        }

        val rainBoost = if (weather == WeatherType.RAINY) 1.15f else 1.0f
        val seasonBoost = if (crop.preferredSeason == season) season.cropSpeedBonus else 1.0f
        val totalBoost = rainBoost * seasonBoost * growthMultiplier
        val newProgress = min(1f, plot.progress + (gameDeltaSec * totalBoost) / crop.growthDurationSec)
        val newStage = stageForProgress(crop, newProgress)
        if (newStage != plot.stage) {
            nextBounce = 1f
        }
        return plot.copy(
            progress = newProgress,
            stage = newStage,
            watered = watered,
            waterLevel = water,
            bounceAnim = nextBounce,
        )
    }

    fun plantSeed(plot: FarmPlot, crop: CropType): FarmPlot = plot.copy(
        cropType = crop,
        progress = 0.01f,
        stage = GrowthStage.SEED,
        watered = false,
        waterLevel = 0f,
        bounceAnim = 1f,
    )

    fun waterPlot(plot: FarmPlot): FarmPlot = plot.copy(
        watered = true,
        waterLevel = 1f,
        bounceAnim = max(plot.bounceAnim, 0.55f),
    )

    fun harvestPlot(plot: FarmPlot): FarmPlot = plot.copy(
        cropType = null,
        progress = 0f,
        stage = GrowthStage.EMPTY,
        watered = false,
        waterLevel = 0f,
        bounceAnim = 0.85f,
    )
}
