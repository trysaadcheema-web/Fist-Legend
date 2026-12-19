package com.fistlegend.game.data.save

import android.content.Context
import com.fistlegend.game.domain.progression.ProgressionRules

data class PlayerSave(
    val name: String = "Kael",
    val styleId: String = "boxing",
    val bodyType: String = "BALANCED",
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 250,
    val storyChapter: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val bestCombo: Int = 0,
    val strength: Int = 1,
    val speed: Int = 1,
    val defense: Int = 1,
    val stamina: Int = 1,
    val technique: Int = 1,
    val focus: Int = 1,
    val trainingDay: Long = -1L,
    val trainingEnergy: Int = 3,
    val trainingCount: Int = 0,
    val moveLevels: String = "",
    val unlockedStyles: String = "boxing",
    val ownedItems: String = "starter_wraps,dojo_top",
    val equippedItem: String = "starter_wraps",
    val dailyStreak: Int = 0,
    val lastLoginDay: Long = -1L,
    val musicVolume: Int = 70,
    val sfxVolume: Int = 80,
    val haptics: Boolean = true,
    val leftHanded: Boolean = false,
    val controlScale: Int = 100,
    val controlsOpacity: Int = 75,
    val lowEffects: Boolean = false,
    val screenShake: Int = 65,
    val skinTone: Int = 1,
    val hairTone: Int = 0,
    val outfitTone: Int = 0,
    val claimedAchievements: String = "",
    val cupWins: Int = 0,
    val perfectWins: Int = 0,
    val weaponDurability: Int = 100,
    val loadouts: String = "starter_wraps|dojo_top|starter_wraps",
    val activeLoadout: Int = 0,
    val challengeDay: Long = -1L,
    val dailyWins: Int = 0,
    val dailyTraining: Int = 0,
    val dailyWinClaimed: Boolean = false,
    val dailyTrainingClaimed: Boolean = false,
    val challengeWeek: Long = -1L,
    val weeklyWins: Int = 0,
    val weeklyClaimed: Boolean = false,
    val created: Boolean = false
) {
    val xpToNext: Int get() = ProgressionRules.xpToNextLevel(level)
}

/** Local-only save repository. Preferences are committed synchronously after each reward/action. */
class PlayerSaveRepository(context: Context) {
    private val prefs = context.getSharedPreferences("fist_legend_player_v1", Context.MODE_PRIVATE)

    fun load(): PlayerSave {
        val today = currentDay()
        val loaded = PlayerSave(
        name = prefs.getString("name", "Kael") ?: "Kael",
        styleId = prefs.getString("styleId", "boxing") ?: "boxing",
        bodyType = prefs.getString("bodyType", "BALANCED") ?: "BALANCED",
        level = prefs.getInt("level", 1), xp = prefs.getInt("xp", 0), coins = prefs.getInt("coins", 250),
        storyChapter = prefs.getInt("storyChapter", 0), wins = prefs.getInt("wins", 0), losses = prefs.getInt("losses", 0),
        bestCombo = prefs.getInt("bestCombo", 0), strength = prefs.getInt("strength", 1), speed = prefs.getInt("speed", 1),
        defense = prefs.getInt("defense", 1), stamina = prefs.getInt("stamina", 1), technique = prefs.getInt("technique", 1),
        focus = prefs.getInt("focus", 1), trainingDay = prefs.getLong("trainingDay", -1L),
        trainingEnergy = prefs.getInt("trainingEnergy", 3), trainingCount = prefs.getInt("trainingCount", 0),
        moveLevels = prefs.getString("moveLevels", "") ?: "", unlockedStyles = prefs.getString("unlockedStyles", "boxing") ?: "boxing",
        ownedItems = prefs.getString("ownedItems", "starter_wraps,dojo_top") ?: "",
        equippedItem = prefs.getString("equippedItem", "starter_wraps") ?: "starter_wraps",
        dailyStreak = prefs.getInt("dailyStreak", 0), lastLoginDay = prefs.getLong("lastLoginDay", -1L),
        musicVolume = prefs.getInt("musicVolume", 70), sfxVolume = prefs.getInt("sfxVolume", 80),
        haptics = prefs.getBoolean("haptics", true), created = prefs.getBoolean("created", false),
        leftHanded = prefs.getBoolean("leftHanded", false), controlScale = prefs.getInt("controlScale", 100).coerceIn(80, 130),
        controlsOpacity = prefs.getInt("controlsOpacity", 75).coerceIn(25, 100), lowEffects = prefs.getBoolean("lowEffects", false), screenShake = prefs.getInt("screenShake", 65).coerceIn(0, 100),
        skinTone = prefs.getInt("skinTone", 1), hairTone = prefs.getInt("hairTone", 0), outfitTone = prefs.getInt("outfitTone", 0),
        claimedAchievements = prefs.getString("claimedAchievements", "") ?: "", cupWins = prefs.getInt("cupWins", 0), perfectWins = prefs.getInt("perfectWins", 0),
        weaponDurability = prefs.getInt("weaponDurability", 100),
        loadouts = prefs.getString("loadouts", "starter_wraps|dojo_top|starter_wraps") ?: "starter_wraps|dojo_top|starter_wraps",
        activeLoadout = prefs.getInt("activeLoadout", 0).coerceIn(0, 2),
        challengeDay = prefs.getLong("challengeDay", -1L), dailyWins = prefs.getInt("dailyWins", 0), dailyTraining = prefs.getInt("dailyTraining", 0),
        dailyWinClaimed = prefs.getBoolean("dailyWinClaimed", false), dailyTrainingClaimed = prefs.getBoolean("dailyTrainingClaimed", false),
        challengeWeek = prefs.getLong("challengeWeek", -1L), weeklyWins = prefs.getInt("weeklyWins", 0), weeklyClaimed = prefs.getBoolean("weeklyClaimed", false)
        )
        val dayChanged = loaded.challengeDay != today
        val week = today / 7L
        val weekChanged = loaded.challengeWeek != week
        return loaded.copy(
            trainingDay = if (loaded.trainingDay >= 0 && loaded.trainingDay < today) today else loaded.trainingDay,
            trainingEnergy = if (loaded.trainingDay >= 0 && loaded.trainingDay < today) 3 else loaded.trainingEnergy,
            challengeDay = today,
            dailyWins = if (dayChanged) 0 else loaded.dailyWins,
            dailyTraining = if (dayChanged) 0 else loaded.dailyTraining,
            dailyWinClaimed = if (dayChanged) false else loaded.dailyWinClaimed,
            dailyTrainingClaimed = if (dayChanged) false else loaded.dailyTrainingClaimed,
            challengeWeek = week,
            weeklyWins = if (weekChanged) 0 else loaded.weeklyWins,
            weeklyClaimed = if (weekChanged) false else loaded.weeklyClaimed
        )
    }

    fun save(s: PlayerSave) {
        prefs.edit()
            .putString("name", s.name.take(18).ifBlank { "Kael" }).putString("styleId", s.styleId).putString("bodyType", s.bodyType)
            .putInt("level", s.level).putInt("xp", s.xp).putInt("coins", s.coins)
            .putInt("storyChapter", s.storyChapter).putInt("wins", s.wins).putInt("losses", s.losses)
            .putInt("bestCombo", s.bestCombo).putInt("strength", s.strength).putInt("speed", s.speed)
            .putInt("defense", s.defense).putInt("stamina", s.stamina).putInt("technique", s.technique)
            .putInt("focus", s.focus).putLong("trainingDay", s.trainingDay)
            .putInt("trainingEnergy", s.trainingEnergy).putInt("trainingCount", s.trainingCount)
            .putString("moveLevels", s.moveLevels).putString("unlockedStyles", s.unlockedStyles).putString("ownedItems", s.ownedItems)
            .putString("equippedItem", s.equippedItem).putInt("dailyStreak", s.dailyStreak)
            .putLong("lastLoginDay", s.lastLoginDay).putInt("musicVolume", s.musicVolume)
            .putInt("sfxVolume", s.sfxVolume).putBoolean("haptics", s.haptics)
            .putBoolean("leftHanded", s.leftHanded).putInt("controlScale", s.controlScale.coerceIn(80, 130))
            .putInt("controlsOpacity", s.controlsOpacity.coerceIn(25, 100)).putBoolean("lowEffects", s.lowEffects)
            .putInt("screenShake", s.screenShake.coerceIn(0, 100))
            .putInt("skinTone", s.skinTone.coerceIn(0, 5)).putInt("hairTone", s.hairTone.coerceIn(0, 5)).putInt("outfitTone", s.outfitTone.coerceIn(0, 5))
            .putString("claimedAchievements", s.claimedAchievements).putInt("cupWins", s.cupWins).putInt("perfectWins", s.perfectWins)
            .putInt("weaponDurability", s.weaponDurability.coerceIn(0, 100))
            .putString("loadouts", s.loadouts).putInt("activeLoadout", s.activeLoadout.coerceIn(0, 2))
            .putLong("challengeDay", s.challengeDay).putInt("dailyWins", s.dailyWins).putInt("dailyTraining", s.dailyTraining)
            .putBoolean("dailyWinClaimed", s.dailyWinClaimed).putBoolean("dailyTrainingClaimed", s.dailyTrainingClaimed)
            .putLong("challengeWeek", s.challengeWeek).putInt("weeklyWins", s.weeklyWins).putBoolean("weeklyClaimed", s.weeklyClaimed)
            .putBoolean("created", s.created).commit()
    }

    companion object {
        fun currentDay(): Long = System.currentTimeMillis() / 86_400_000L
    }
}
