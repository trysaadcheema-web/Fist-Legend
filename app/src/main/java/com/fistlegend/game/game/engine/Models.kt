package com.fistlegend.game.game.engine

import androidx.compose.ui.graphics.Color

enum class FightStyle(val title: String, val desc: String, val tagline: String) {
    KUNG_FU("Kung Fu", "Fluid combos, balanced reach", "Flow like water"),
    BOXING("Boxing", "Explosive hands, iron chin", "Hit and don't get hit"),
    MUAY_THAI("Muay Thai", "Devastating kicks and elbows", "Art of eight limbs"),
    KARATE("Karate", "Precision strikes, blinding speed", "One strike, one finish"),
    TAEKWONDO("Taekwondo", "Long-range kicks and aerial footwork", "Own the distance"),
    JUDO("Judo", "Throws, trips and patient counters", "Turn force aside"),
    CAPOEIRA("Capoeira", "Rhythm, feints and evasive kicks", "Move with the rhythm")
}

enum class BodyType { LEAN, BALANCED, HEAVY }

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
    val hairStyle: Int = 0,
    val bodyType: BodyType = BodyType.BALANCED,
    val equipmentId: String? = null,
    val weaponId: String? = null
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
    ),
    FighterDef("mira", "Mira Vale", FightStyle.TAEKWONDO, Color(0xFF17365C), Color(0xFF59C8FF), Color(0xFFCB946D), Color(0xFF251A16), Color(0xFF59C8FF), Color(0xFF59C8FF), 1.24f, 1.0f, 0.92f, 96, "Comet Heel", "A rooftop courier who learned to turn every landing into a launch.", hairStyle = 2),
    FighterDef("orin", "Orin Stone", FightStyle.JUDO, Color(0xFF374239), Color(0xFFB2C38A), Color(0xFF9D704F), Color(0xFF201914), Color(0xFFB2C38A), Color(0xFF8DBB7B), 0.88f, 1.14f, 1.25f, 120, "Turning Tide", "A patient harbor guard who never wastes a movement."),
    FighterDef("sana", "Sana Vey", FightStyle.CAPOEIRA, Color(0xFF54234D), Color(0xFFFF9A62), Color(0xFF9A6547), Color(0xFF17131A), Color(0xFFFF9A62), Color(0xFFFF72A5), 1.28f, 0.94f, 0.90f, 94, "Moonwheel", "A traveling performer whose rhythm hides sharp timing."),
    FighterDef("toma", "Toma Reed", FightStyle.KUNG_FU, Color(0xFF244B38), Color(0xFFB5DE85), Color(0xFFE1B389), Color(0xFF2D211A), Color(0xFFB5DE85), Color(0xFF8CDE9D), 1.08f, 1.03f, 1.02f, 103, "Bamboo Current", "A quiet forest guardian with a flowing counter style."),
    FighterDef("vesper", "Vesper Quill", FightStyle.BOXING, Color(0xFF333A50), Color(0xFFC4D2F5), Color(0xFFE0B99A), Color(0xFF7D3841), Color(0xFFC4D2F5), Color(0xFF91AFFF), 1.05f, 1.10f, 1.05f, 105, "Night Bell", "A sharp-minded ring tactician who studies every habit."),
    FighterDef("batu", "Batu Ember", FightStyle.MUAY_THAI, Color(0xFF68351F), Color(0xFFFFB24B), Color(0xFFB87D52), Color(0xFF1D1712), Color(0xFFFFB24B), Color(0xFFFF8745), 0.95f, 1.28f, 1.08f, 114, "Forge Knee", "A mountain smith with a calm guard and heavy strikes."),
    FighterDef("aiko", "Aiko Ren", FightStyle.KARATE, Color(0xFF343B55), Color(0xFFAAB8FF), Color(0xFFE7C49C), Color(0xFF241A1A), Color(0xFFAAB8FF), Color(0xFF9EAAFF), 1.16f, 1.02f, 1.08f, 101, "Dawn Line", "A dojo teacher who values clean technique over force."),
    FighterDef("rook", "Rook Calder", FightStyle.JUDO, Color(0xFF4A493E), Color(0xFFE5C56E), Color(0xFFC38F68), Color(0xFF30241B), Color(0xFFE5C56E), Color(0xFFFFD573), 0.90f, 1.34f, 1.26f, 126, "Anchor Drop", "A former dock champion and the first gatekeeper of the circuit.", equipmentId = "practice_staff", weaponId = "practice_staff"),
    FighterDef("nyx", "Nyx Sable", FightStyle.CAPOEIRA, Color(0xFF24253B), Color(0xFFD47AFF), Color(0xFFB27D60), Color(0xFF121219), Color(0xFFD47AFF), Color(0xFFB969FF), 1.30f, 1.12f, 0.92f, 108, "Eclipse Wheel", "The neon arena's elusive crowd favorite."),
    FighterDef("sol", "Sol Ardent", FightStyle.TAEKWONDO, Color(0xFF6B2531), Color(0xFFFFD15C), Color(0xFFE9BC93), Color(0xFF2C1E18), Color(0xFFFFD15C), Color(0xFFFFB64D), 1.18f, 1.22f, 1.15f, 122, "Sunfall", "The final tournament master, known for measured power.", equipmentId = "training_blade", weaponId = "training_blade")
)

enum class GameMode { STORY, VERSUS_CPU, TEAM_CPU, MULTIPLAYER_HOST, MULTIPLAYER_JOIN }

enum class Screen { SPLASH, CREATOR, HOME, MENU, MODE, STORY_MAP, STORY_DIALOGUE, GYM, TRAINING, SKILLS, STORE, INVENTORY, PROFILE, SETTINGS, TOURNAMENT, CHARACTER_SELECT, OPPONENT_SELECT, MULTIPLAYER_SETUP, FIGHT, RESULT }

enum class Action { IDLE, WALK, JUMP, PUNCH, KICK, BLOCK, SPECIAL, GRAB, WEAPON, HIT, KO, WIN }

data class InputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val punch: Boolean = false,
    val kick: Boolean = false,
    val block: Boolean = false,
    val special: Boolean = false,
    val grab: Boolean = false,
    val weapon: Boolean = false,
    val jump: Boolean = false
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
    var jumpWasDown = false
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
            action == Action.GRAB || action == Action.WEAPON || action == Action.JUMP || action == Action.KO || action == Action.WIN
}

data class FightResult(
    val playerWon: Boolean,
    val storyIndex: Int,
    val mode: GameMode,
    val matchId: String = java.util.UUID.randomUUID().toString(),
    val bestCombo: Int = 0,
    val perfect: Boolean = false
)

/** Visual event emitted by the simulation and consumed by the renderer. */
class HitEvent(
    var x: Float = 0f,
    var y: Float = 0f,
    var kind: Int = 0,   // 0 punch, 1 kick, 2 special, 3 block, 4 land, 5 ko
    var power: Float = 1f
)
