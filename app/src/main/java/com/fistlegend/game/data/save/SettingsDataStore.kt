package com.fistlegend.game.data.save

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.gameSettings by preferencesDataStore(name = "fist_legend_settings")

data class GameSettings(val musicVolume: Int = 70, val sfxVolume: Int = 80, val haptics: Boolean = true)

object SettingsDataStore {
    private val music = intPreferencesKey("music_volume")
    private val sfx = intPreferencesKey("sfx_volume")
    private val haptics = booleanPreferencesKey("haptics")

    suspend fun read(context: Context): GameSettings {
        val prefs = context.gameSettings.data.first()
        return GameSettings(prefs[music] ?: 70, prefs[sfx] ?: 80, prefs[haptics] ?: true)
    }

    suspend fun write(context: Context, settings: GameSettings) {
        context.gameSettings.edit { prefs ->
            prefs[music] = settings.musicVolume.coerceIn(0, 100)
            prefs[sfx] = settings.sfxVolume.coerceIn(0, 100)
            prefs[haptics] = settings.haptics
        }
    }
}
