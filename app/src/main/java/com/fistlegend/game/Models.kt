package com.fistlegend.game

import androidx.compose.ui.graphics.Color

enum class FightStyle(val title: String, val desc: String) {
    KUNG_FU("Kung Fu", "Fast combos, balanced"),
    BOXING("Boxing", "Strong punches, tough"),
    MUAY_THAI("Muay Thai", "Power kicks, heavy hits"),
    KARATE("Karate", "Precise strikes, speedy")
}

data class FighterDef(
    val id: String,
    val name: String,
    val style: FightStyle,
    val color: Color,
    val accent: Color,
    val speed: Float,
    val power: Float,
    val defense: Float,
    val maxHp: Int,
    val specialName: String
)

val ROSTER = listOf(
    FighterDef("dragon", "Long Wei", FightStyle.KUNG_FU, Color(0xFF1A1A1A), Color(0xFFFFB300), 1.15f, 1.0f, 1.0f, 100, "Dragon Flurry"),
    FighterDef("tiger", "Jack Blaze", FightStyle.BOXING, Color(0xFF1A1A1A), Color(0xFFE53935), 0.95f, 1.25f, 1.1f, 110, "Iron Hook"),
    FighterDef("cobra", "Niran", FightStyle.MUAY_THAI, Color(0xFF1A1A1A), Color(0xFF43A047), 1.0f, 1.2f, 0.95f, 105, "Elbow Storm"),
    FighterDef("hawk", "Ryo Ken", FightStyle.KARATE, Color(0xFF1A1A1A), Color(0xFF1E88E5), 1.2f, 0.95f, 1.0f, 95, "Sky Strike")
)

enum class GameMode { STORY, VERSUS_CPU, MULTIPLAYER_HOST, MULTIPLAYER_JOIN }

enum class Screen { MENU, MODE, CHARACTER_SELECT, OPPONENT_SELECT, MULTIPLAYER_SETUP, FIGHT, RESULT }

enum class Action { IDLE, WALK, PUNCH, KICK, BLOCK, SPECIAL, HIT, KO, WIN }

data class InputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val punch: Boolean = false,
    val kick: Boolean = false,
    val block: Boolean = false,
    val special: Boolean = false
)

data class FighterState(
    val def: FighterDef,
    val x: Float,
    val y: Float,
    val facing: Int, // 1 right, -1 left
    val hp: Int,
    val maxHp: Int,
    val action: Action = Action.IDLE,
    val actionTime: Float = 0f,
    val cooldown: Float = 0f,
    val hitCooldown: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val onGround: Boolean = true,
    val combo: Int = 0,
    val energy: Float = 0f
)

data class FightResult(val playerWon: Boolean, val storyIndex: Int, val mode: GameMode)
