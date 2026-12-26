package com.example.game.logic

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes lightweight, cozy farm SFX (no external audio downloads or MP3 bloat)
 * and gentle haptic feedback on supported devices.
 */
class SoundManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val plantPcm by lazy { synthTone(listOf(240.0 to 0.055, 190.0 to 0.045), gain = 0.22) }
    private val waterPcm by lazy { synthTone(listOf(520.0 to 0.045, 760.0 to 0.065), gain = 0.16) }
    private val harvestPcm by lazy { synthTone(listOf(523.25 to 0.05, 659.25 to 0.05, 783.99 to 0.09), gain = 0.20) }
    private val coinPcm by lazy { synthTone(listOf(987.77 to 0.055, 1318.51 to 0.11), gain = 0.18) }
    private val upgradePcm by lazy { synthTone(listOf(523.25 to 0.06, 659.25 to 0.06, 783.99 to 0.06, 1046.5 to 0.14), gain = 0.22) }
    private val tapPcm by lazy { synthTone(listOf(420.0 to 0.025), gain = 0.12) }

    fun playPlant() {
        play(plantPcm)
        vibrate(14L)
    }

    fun playWater() {
        play(waterPcm)
        vibrate(12L)
    }

    fun playHarvest() {
        play(harvestPcm)
        vibrate(22L)
    }

    fun playCoin() {
        play(coinPcm)
        vibrate(18L)
    }

    fun playUpgrade() {
        play(upgradePcm)
        vibrate(32L)
    }

    fun playTap() {
        play(tapPcm)
    }

    private fun play(pcm: ShortArray) {
        if (!sfxEnabled) return
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun vibrate(ms: Long) {
        if (!hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(ms)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun synthTone(notes: List<Pair<Double, Double>>, gain: Double): ShortArray {
        val totalSamples = notes.sumOf { (it.second * sampleRate).toInt() }
        val out = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, durSec) in notes) {
            val n = (durSec * sampleRate).toInt()
            for (i in 0 until n) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-i / 60.0)) * exp(-t * 14.0)
                val wave = sin(2.0 * PI * freq * t) * 0.78 + sin(4.0 * PI * freq * t) * 0.22
                val sample = (wave * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                if (cursor < totalSamples) {
                    out[cursor++] = sample.toShort()
                }
            }
        }
        return out
    }
}
