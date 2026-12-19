package com.fistlegend.game.game.engine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random
import com.fistlegend.game.domain.combat.CombatRules
import com.fistlegend.game.game.ai.AiProfile

object Arena {
    const val WIDTH = 960f
    const val HEIGHT = 540f
    const val GROUND = 430f
    const val LEFT_BOUND = 78f
    const val RIGHT_BOUND = 882f
}

class GameEngine(
    val p1Def: FighterDef,
    val p2Def: FighterDef,
    val vsCpu: Boolean,
    val playerControlsP1: Boolean = true,
    aiDifficulty: Int = 1
) {
    val p1 = FighterState(p1Def, 280f, Arena.GROUND, 1, p1Def.maxHp, p1Def.maxHp)
    val p2 = FighterState(p2Def, 680f, Arena.GROUND, -1, p2Def.maxHp, p2Def.maxHp)

    var roundTime = 99f
    var roundNumber = 1
        private set
    var p1RoundWins = 0
        private set
    var p2RoundWins = 0
        private set
    var betweenRounds = false
        private set
    private var roundBreakTimer = 0f
    var over = false
    var winner = 0
    var message = "ROUND 1"
    var messageTimer = 1.4f
    var shake = 0f
    var hitStop = 0f
    var time = 0f
    var comboOwner = 0
    var comboCount = 0
    var comboTime = 0f
    var bestCombo = 0
    var shakeScale = 1f

    /** Emitted per frame; the renderer drains this list. */
    val events = ArrayList<HitEvent>(24)

    private var cpuTimer = 0f
    private var cpuInput = InputState()
    private val ai = AiProfile(aiDifficulty)
    private var stepAccumulator = 0f

    companion object {
        const val FIXED_STEP_SECONDS = 1f / 60f
        private const val MAX_FRAME_SECONDS = 0.20f
        private const val MAX_STEPS_PER_FRAME = 8
    }

    init {
        p1.skel.update(p1, 0f, 0f)
        p2.skel.update(p2, 0f, 0f)
        p1.skel.update(p1, 0f, 0f)
        p2.skel.update(p2, 0f, 0f)
    }

    /** Accumulates render-frame time and advances deterministic 60 Hz simulation steps. */
    fun update(dtRaw: Float, inputP1: InputState, inputP2: InputState) {
        stepAccumulator += dtRaw.coerceIn(0f, MAX_FRAME_SECONDS)
        var steps = 0
        while (stepAccumulator >= FIXED_STEP_SECONDS && steps < MAX_STEPS_PER_FRAME) {
            updateStep(FIXED_STEP_SECONDS, inputP1, inputP2)
            stepAccumulator -= FIXED_STEP_SECONDS
            steps++
        }
        if (steps == MAX_STEPS_PER_FRAME) stepAccumulator = 0f
    }

    private fun updateStep(dt: Float, inputP1: InputState, inputP2: InputState) {
        time += dt

        if (betweenRounds) {
            roundBreakTimer -= dt
            p1.skel.update(p1, dt, time)
            p2.skel.update(p2, dt, time)
            if (roundBreakTimer <= 0f) startNextRound()
            return
        }

        if (messageTimer > 0f) messageTimer -= dt
        if (shake > 0f) shake = max(0f, shake - dt * 34f)
        if (comboTime > 0f) {
            comboTime -= dt
            if (comboTime <= 0f) { comboCount = 0; comboOwner = 0 }
        }

        // hit stop: freeze the simulation for a few frames on impact
        if (hitStop > 0f) {
            hitStop -= dt
            p1.skel.update(p1, dt * 0.18f, time)
            p2.skel.update(p2, dt * 0.18f, time)
            return
        }

        if (over) {
            p1.skel.update(p1, dt, time)
            p2.skel.update(p2, dt, time)
            return
        }

        roundTime = max(0f, roundTime - dt)

        val i1 = inputP1
        val i2 = if (vsCpu) cpuThink(dt) else inputP2

        step(p1, i1, p2, dt)
        step(p2, i2, p1, dt)

        // auto facing
        p1.facing = if (p2.x >= p1.x) 1 else -1
        p2.facing = if (p1.x >= p2.x) 1 else -1

        resolveAttacks()

        p1.x = p1.x.coerceIn(Arena.LEFT_BOUND, Arena.RIGHT_BOUND)
        p2.x = p2.x.coerceIn(Arena.LEFT_BOUND, Arena.RIGHT_BOUND)

        p1.skel.update(p1, dt, time)
        p2.skel.update(p2, dt, time)

        if (p1.hp <= 0 || p2.hp <= 0 || roundTime <= 0f) endRound()
    }

    private fun endRound() {
        if (over) return
        winner = when {
            p1.hp == p2.hp -> if (p1.x < Arena.WIDTH / 2f) 1 else 2
            p1.hp > p2.hp -> 1
            else -> 2
        }
        if (winner == 1) p1RoundWins++ else p2RoundWins++
        val roundWinnerName = if (winner == 1) p1.def.name else p2.def.name
        message = "ROUND $roundNumber  •  $roundWinnerName"
        messageTimer = 2.2f
        shake = 16f
        val loser = if (winner == 1) p2 else p1
        loser.begin(Action.KO, 1.2f)
        loser.vx = if (winner == 1) 190f else -190f
        loser.vy = -260f
        loser.onGround = false
        (if (winner == 1) p1 else p2).begin(Action.WIN, 2f)
        events.add(HitEvent(loser.x, loser.y - 120f, 5, 1.6f))
        if (p1RoundWins >= 2 || p2RoundWins >= 2 || roundNumber >= 3) {
            winner = if (p1RoundWins == p2RoundWins) winner else if (p1RoundWins > p2RoundWins) 1 else 2
            val matchWinnerName = if (winner == 1) p1.def.name else p2.def.name
            message = "$matchWinnerName WINS"
            messageTimer = 99f
            over = true
        } else {
            betweenRounds = true
            roundBreakTimer = 2.25f
        }
    }

    private fun startNextRound() {
        betweenRounds = false
        roundNumber++
        roundTime = 99f
        comboOwner = 0
        comboCount = 0
        comboTime = 0f
        hitStop = 0f
        cpuTimer = 0f
        cpuInput = InputState()
        listOf(p1, p2).forEach { fighter ->
            fighter.x = if (fighter === p1) 280f else 680f
            fighter.y = Arena.GROUND
            fighter.vx = 0f
            fighter.vy = 0f
            fighter.hp = fighter.maxHp
            fighter.energy = 0f
            fighter.combo = 0
            fighter.jumpWasDown = false
            fighter.hitCooldown = 0f
            fighter.cooldown = .25f
            fighter.onGround = true
            fighter.facing = if (fighter === p1) 1 else -1
            fighter.begin(Action.IDLE, .2f)
        }
        p1.skel.update(p1, 0f, time)
        p2.skel.update(p2, 0f, time)
        message = "ROUND $roundNumber"
        messageTimer = 1.5f
    }

    /** Applies the LAN host's final outcome so all peers settle on one winner. */
    fun applyAuthoritativeWinner(authoritativeWinner: Int) {
        if (authoritativeWinner !in 1..2) return
        winner = authoritativeWinner
        betweenRounds = false
        over = true
        val loser = if (winner == 1) p2 else p1
        message = "${if (winner == 1) p1.def.name else p2.def.name} WINS"
        messageTimer = 99f
        loser.begin(Action.KO, 1.2f)
        loser.vx = if (winner == 1) 190f else -190f
        loser.vy = -260f
        loser.onGround = false
    }

    private fun step(s: FighterState, input: InputState, other: FighterState, dt: Float) {
        val jumpPressed = input.jump && !s.jumpWasDown
        s.jumpWasDown = input.jump
        s.cooldown = max(0f, s.cooldown - dt)
        s.hitCooldown = max(0f, s.hitCooldown - dt)
        s.flash = max(0f, s.flash - dt * 4.5f)
        if (s.energy < 100f) s.energy = min(100f, s.energy + dt * 8f)

        // ---- vertical physics
        if (!s.onGround || s.y < Arena.GROUND - 0.01f) {
            s.vy += 1500f * dt
            s.y += s.vy * dt
            if (s.y >= Arena.GROUND) {
                s.y = Arena.GROUND
                if (!s.onGround && s.vy > 120f) {
                    events.add(HitEvent(s.x, Arena.GROUND, 4, 1f))
                }
                s.vy = 0f
                s.onGround = true
            }
        }

        // ---- horizontal knockback / friction
        if (abs(s.vx) > 1f) {
            s.x += s.vx * dt
            s.vx *= 0.012f.pow(dt)
            if (abs(s.vx) < 5f) s.vx = 0f
        }

        // ---- action timeline
        if (s.action == Action.PUNCH || s.action == Action.KICK ||
            s.action == Action.SPECIAL || s.action == Action.GRAB || s.action == Action.WEAPON || s.action == Action.JUMP || s.action == Action.HIT
        ) {
            s.actionTime += dt
            if (s.actionTime >= s.actionDuration) {
                s.action = Action.IDLE
                s.actionTime = 0f
                s.actionDuration = 0.2f
            }
        }

        if (s.action == Action.KO || s.action == Action.WIN) return

        val busy = s.busy()
        if (!busy) {
            var moving = false
            val speed = 245f * s.def.speed
            if (input.left && !input.right) {
                s.x -= speed * dt; moving = true
            } else if (input.right && !input.left) {
                s.x += speed * dt; moving = true
            }
            if (moving) {
                s.walkPhase += dt * 11f
                if (s.action != Action.BLOCK) {
                    s.action = Action.WALK
                    s.actionTime = 0f
                    s.actionDuration = 0.2f
                }
            }

            // keep the fighters from standing inside each other
            val minDist = 62f
            val dx = other.x - s.x
            if (abs(dx) < minDist) {
                val dir = if (dx >= 0f) 1f else -1f
                s.x = other.x - dir * minDist
            }

            when {
                input.special && s.energy >= 55f && s.cooldown <= 0f -> {
                    s.energy -= 55f
                    s.cooldown = 0.55f
                    s.begin(Action.SPECIAL, 0.72f)
                }
                input.weapon && s.def.weaponId != null && s.cooldown <= 0f -> {
                    val recovery = if (s.def.weaponId == "nunchaku") .31f else .38f
                    s.cooldown = recovery
                    s.begin(Action.WEAPON, recovery + .24f)
                }
                input.grab && s.cooldown <= 0f -> {
                    s.cooldown = 0.42f
                    s.begin(Action.GRAB, 0.62f)
                }
                input.kick && s.cooldown <= 0f -> {
                    s.cooldown = 0.30f
                    s.begin(Action.KICK, 0.46f)
                }
                input.punch && s.cooldown <= 0f -> {
                    s.cooldown = 0.17f
                    s.begin(Action.PUNCH, 0.34f)
                }
                input.block -> {
                    s.action = Action.BLOCK
                    s.actionTime = 0f
                    s.actionDuration = 0.2f
                }
                jumpPressed && s.onGround -> {
                    s.vy = -560f
                    s.onGround = false
                    s.begin(Action.JUMP, .42f)
                }
                !moving -> {
                    s.action = Action.IDLE
                    s.actionTime = 0f
                    s.actionDuration = 0.2f
                }
            }
        }
    }

    private fun resolveAttacks() {
        tryHit(p1, p2, 1)
        tryHit(p2, p1, 2)
    }

    private fun tryHit(a: FighterState, b: FighterState, attacker: Int) {
        val active = when (a.action) {
            Action.PUNCH -> a.phase in 0.30f..0.52f
            Action.KICK -> a.phase in 0.32f..0.58f
            Action.SPECIAL -> a.phase in 0.30f..0.64f
            Action.GRAB -> a.phase in 0.42f..0.62f
            Action.WEAPON -> a.phase in 0.28f..0.58f
            else -> false
        }
        if (!active || a.hasHit) return
        if (b.hitCooldown > 0f || b.action == Action.KO || b.action == Action.WIN) return

        val range = when (a.action) {
            Action.PUNCH -> 96f
            Action.KICK -> 118f
            Action.SPECIAL -> 136f
            Action.GRAB -> 76f
            Action.WEAPON -> when (a.def.weaponId) { "practice_staff", "short_staff" -> 174f; "training_blade" -> 154f; "padded_knuckles" -> 92f; "tonfa_pair" -> 130f; else -> 145f }
            else -> 0f
        }
        val dx = b.x - a.x
        val facingOk = (a.facing == 1 && dx > -14f) || (a.facing == -1 && dx < 14f)
        if (!facingOk || abs(dx) > range) return

        a.hasHit = true

        val base = when (a.action) {
            Action.PUNCH -> 6f
            Action.KICK -> 9.5f
            Action.SPECIAL -> 16f
            Action.GRAB -> 11f
            Action.WEAPON -> when (a.def.weaponId) { "training_blade" -> 15f; "practice_staff", "short_staff" -> 14f; "padded_knuckles" -> 9f; else -> 12f }
            else -> 0f
        }
        val blocked = b.action == Action.BLOCK && a.action != Action.GRAB
        val dmg = CombatRules.damage(
            baseDamage = base,
            attackPower = a.def.power,
            defense = b.def.defense,
            comboCount = a.combo + 1,
            blocked = blocked,
            variance = deterministicVariance(a.x, b.x, a.combo)
        )

        val kb = when (a.action) {
            Action.PUNCH -> 175f
            Action.KICK -> 265f
            Action.SPECIAL -> 430f
            Action.GRAB -> 300f
            Action.WEAPON -> 350f
            else -> 0f
        } * (if (blocked) 0.32f else 1f)

        val dir = if (b.x >= a.x) 1f else -1f
        b.hp = max(0, b.hp - dmg)
        b.flash = 1f
        b.hitCooldown = 0.22f
        b.combo = 0
        b.energy = min(100f, b.energy + if (blocked) 5f else 9f)
        b.vx = dir * kb

        if (!blocked) {
            b.begin(Action.HIT, if (a.action == Action.SPECIAL) 0.5f else 0.3f)
            if (a.action == Action.KICK || a.action == Action.SPECIAL || a.action == Action.WEAPON) {
                b.vy = if (a.action == Action.SPECIAL) -230f else -120f
                b.onGround = false
            }
            b.skel.impulse(if (a.action == Action.SPECIAL) 1.5f else 1f, true)
            hitStop = when (a.action) {
                Action.PUNCH -> 0.05f
                Action.KICK -> 0.08f
                Action.SPECIAL -> 0.13f
                Action.GRAB -> 0.10f
                Action.WEAPON -> 0.10f
                else -> 0f
            }
            shake = when (a.action) {
                Action.PUNCH -> 5f
                Action.KICK -> 9f
                Action.SPECIAL -> 16f
                Action.GRAB -> 8f
                Action.WEAPON -> 11f
                else -> 0f
            }
        } else {
            b.energy = min(100f, b.energy + 3f)
            hitStop = 0.035f
            shake = 3f
        }

        a.energy = min(100f, a.energy + 6f)
        a.combo += 1
        comboOwner = attacker
        comboCount = a.combo
        bestCombo = max(bestCombo, a.combo)
        comboTime = 1.8f

        val kind = when (a.action) {
            Action.PUNCH -> if (blocked) 3 else 0
            Action.KICK -> if (blocked) 3 else 1
            Action.SPECIAL -> if (blocked) 3 else 2
            Action.GRAB -> 1
            Action.WEAPON -> if (blocked) 3 else 2
            else -> 0
        }
        val hx = (a.x + b.x) * 0.5f
        val hy = Arena.GROUND - 118f
        events.add(HitEvent(hx, hy, kind, if (blocked) 0.7f else 1.2f))

        if (!blocked && a.action == Action.SPECIAL) {
            message = a.def.specialName.uppercase()
            messageTimer = 0.85f
        }
    }

    private fun deterministicVariance(attackerX: Float, defenderX: Float, combo: Int): Float {
        val sample = kotlin.math.abs((attackerX * 17f + defenderX * 29f + combo * 113f).toInt()) % 1000
        return 0.92f + sample / 1000f * 0.16f
    }

    // ------------------------------------------------------------------ CPU

    private fun cpuThink(dt: Float): InputState {
        cpuTimer -= dt
        if (cpuTimer > 0f) return cpuInput

        cpuTimer = ai.reactionSeconds + Random.nextFloat() * 0.1f
        val dist = p2.x - p1.x
        val ad = abs(dist)
        val toward = if (dist > 0) 1 else -1
        val retreat = p2.hp < 28 && p1.hp > 40

        cpuInput = when {
            retreat && ad < 170f -> InputState(
                left = toward < 0, right = toward > 0,
                block = Random.nextFloat() < 0.45f
            )
            ad > 190f -> InputState(left = toward < 0, right = toward > 0)
            ad > 118f -> {
                val r = Random.nextFloat()
                when {
                    r < ai.aggression -> InputState(left = toward < 0, right = toward > 0)
                    r < ai.aggression + ai.blockChance -> InputState(block = true)
                    r < ai.aggression + ai.blockChance + 0.13f -> InputState(kick = true)
                    else -> InputState()
                }
            }
            else -> {
                val r = Random.nextFloat()
                when {
                    p2.def.weaponId != null && r < 0.12f -> InputState(weapon = true)
                    ad < 80f && r < 0.24f -> InputState(grab = true)
                    r < ai.aggression -> InputState(punch = true)
                    r < ai.aggression + 0.18f -> InputState(kick = true)
                    r < ai.aggression + 0.18f + ai.specialChance && p2.energy >= 55f -> InputState(special = true)
                    r < ai.aggression + 0.18f + ai.specialChance + ai.blockChance -> InputState(block = true)
                    r < 0.90f -> InputState(left = toward > 0, right = toward < 0)
                    else -> InputState(punch = true)
                }
            }
        }
        return cpuInput
    }
}
