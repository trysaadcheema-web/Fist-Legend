package com.fistlegend.game

import androidx.compose.ui.graphics.Color

enum class FightStyle(val title: String, val desc: String, val tagline: String) {
    KUNG_FU("Kung Fu", "Fluid combos, balanced reach", "Flow like water"),
    BOXING("Boxing", "Explosive hands, iron chin", "Hit and don't get hit"),
    MUAY_THAI("Muay Thai", "Devastating kicks and elbows", "Art of eight limbs"),
    KARATE("Karate", "Precision strikes, blinding speed", "One strike, one finish")
}

data class FighterDef(
    val id: String,
    val name: String,
    val style: FightStyle,
    val outfit: Color,
    val trim: Color,
    val skin: Color,
    val hair: Color,
    val glove: Color,
    val aura: Color,
    val speed: Float,
    val power: Float,
    val defense: Float,
    val maxHp: Int,
    val specialName: String,
    val bio: String,
    val shirtless: Boolean = false,
    val hairStyle: Int = 0
) {
    /** Backwards compatible aliases used across the UI. */
    val accent: Color get() = trim
    val color: Color get() = outfit
}

val ROSTER = listOf(
    FighterDef(
        id = "dragon", name = "Long Wei", style = FightStyle.KUNG_FU,
        outfit = Color(0xFF14141E), trim = Color(0xFFFFC24B),
        skin = Color(0xFFD9A273), hair = Color(0xFF111118),
        glove = Color(0xFFFFC24B), aura = Color(0xFFFFC24B),
        speed = 1.15f, power = 1.0f, defense = 1.0f, maxHp = 100,
        specialName = "Dragon Flurry", bio = "Shaolin outcast. Strikes three times before you blink.",
        hairStyle = 1
    ),
    FighterDef(
        id = "tiger", name = "Jack Blaze", style = FightStyle.BOXING,
        outfit = Color(0xFFB3121C), trim = Color(0xFFF5F5F7),
        skin = Color(0xFFE8B98F), hair = Color(0xFF3B2418),
        glove = Color(0xFFD7263D), aura = Color(0xFFFF5252),
        speed = 0.95f, power = 1.25f, defense = 1.12f, maxHp = 112,
        specialName = "Iron Hook", bio = "Underground champion. One hook ends the night.",
        hairStyle = 2
    ),
    FighterDef(
        id = "cobra", name = "Niran", style = FightStyle.MUAY_THAI,
        outfit = Color(0xFF0E3B2A), trim = Color(0xFF2ED47A),
        skin = Color(0xFFB67B4E), hair = Color(0xFF0C0C10),
        glove = Color(0xFF1FBF6B), aura = Color(0xFF2ED47A),
        speed = 1.0f, power = 1.2f, defense = 0.96f, maxHp = 104,
        specialName = "Elbow Storm", bio = "Lumpinee veteran. Knees like a sledgehammer.",
        shirtless = true, hairStyle = 3
    ),
    FighterDef(
        id = "hawk", name = "Ryo Ken", style = FightStyle.KARATE,
        outfit = Color(0xFFEDEDF2), trim = Color(0xFF2D7BF0),
        skin = Color(0xFFE9C29C), hair = Color(0xFF14141C),
        glove = Color(0xFF2D7BF0), aura = Color(0xFF4FC3F7),
        speed = 1.2f, power = 0.95f, defense = 1.0f, maxHp = 96,
        specialName = "Sky Strike", bio = "Silent dojo heir. Speed is the only weapon he needs.",
        hairStyle = 4
    )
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

/**
 * Mutable fighter entity. Kept allocation free on purpose: the game loop runs
 * 60 times a second and copying immutable data classes was a real source of
 * GC churn (and therefore stutter) on low end phones.
 */
class FighterState(
    val def: FighterDef,
    var x: Float,
    var y: Float,
    var facing: Int,
    var hp: Int,
    var maxHp: Int
) {
    var action: Action = Action.IDLE
    var actionTime = 0f          // elapsed time in current action
    var actionDuration = 0.2f
    var cooldown = 0f
    var hitCooldown = 0f
    var vx = 0f
    var vy = 0f
    var onGround = true
    var combo = 0
    var energy = 0f
    var hasHit = false
    var flash = 0f
    var walkPhase = 0f
    val skel = FighterSkeleton()

    val phase: Float get() = if (actionDuration <= 0.0001f) 0f else (actionTime / actionDuration).coerceIn(0f, 1f)
    val alive: Boolean get() = hp > 0
    val energyReady: Boolean get() = energy >= 55f

    fun begin(a: Action, dur: Float) {
        action = a
        actionTime = 0f
        actionDuration = dur
        hasHit = false
    }

    fun busy(): Boolean = action == Action.PUNCH || action == Action.KICK ||
            action == Action.SPECIAL || action == Action.HIT ||
            action == Action.KO || action == Action.WIN
}

data class FightResult(val playerWon: Boolean, val storyIndex: Int, val mode: GameMode)

/** Visual event emitted by the simulation and consumed by the renderer. */
class HitEvent(
    var x: Float = 0f,
    var y: Float = 0f,
    var kind: Int = 0,   // 0 punch, 1 kick, 2 special, 3 block, 4 land, 5 ko
    var power: Float = 1f
)
