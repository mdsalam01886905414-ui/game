package com.example.game.logic

import android.content.Context
import com.example.game.model.GameSaveDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

/**
 * Atomic local JSON persistence manager for saving and restoring the entire farm state.
 */
class SaveManager(private val context: Context) {
    private val fileName = "hd_pixel_farm_save.json"
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(GameSaveDto::class.java)

    private fun saveFile(): File = File(context.filesDir, fileName)

    fun save(dto: GameSaveDto): Boolean = try {
        val json = adapter.toJson(dto)
        val target = saveFile()
        val tmp = File(context.filesDir, "$fileName.tmp")
        tmp.writeText(json, Charsets.UTF_8)
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    } catch (_: Exception) {
        false
    }

    fun load(): GameSaveDto? = try {
        val f = saveFile()
        if (!f.exists()) null
        else adapter.fromJson(f.readText(Charsets.UTF_8))
    } catch (_: Exception) {
        null
    }

    fun clear() {
        try {
            saveFile().delete()
        } catch (_: Exception) {
        }
    }
}
