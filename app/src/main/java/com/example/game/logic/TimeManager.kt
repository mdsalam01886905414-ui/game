package com.example.game.logic

import com.example.game.model.CropType
import com.example.game.model.TimeState
import com.example.game.model.WeatherType
import kotlin.random.Random

/**
 * Advances the in-game clock, day transitions, daily hot crop bonus, and dynamic weather.
 */
object TimeManager {
    // 1 real second at 1x speed = 8 in-game minutes (~3 real minutes per full day)
    private const val MINUTES_PER_REAL_SEC = 8f

    data class TickResult(
        val time: TimeState,
        val newDayStarted: Boolean,
    )

    fun advance(time: TimeState, realDeltaSec: Float): TickResult {
        if (time.isPaused) return TickResult(time, false)
        var minutes = time.minutesOfDay + realDeltaSec * MINUTES_PER_REAL_SEC * time.speedMultiplier
        var day = time.day
        var weather = time.weather
        var hotCrop = time.hotCrop
        var newDay = false

        if (minutes >= 1440f) {
            minutes -= 1440f
            day += 1
            newDay = true
            weather = rollWeather()
            val others = CropType.entries.filter { it != hotCrop }
            hotCrop = others.random()
        }
        return TickResult(
            time = time.copy(day = day, minutesOfDay = minutes, weather = weather, hotCrop = hotCrop),
            newDayStarted = newDay,
        )
    }

    private fun rollWeather(): WeatherType {
        val r = Random.nextFloat()
        return when {
            r < 0.62f -> WeatherType.SUNNY
            r < 0.84f -> WeatherType.BREEZE
            else -> WeatherType.RAINY
        }
    }
}
