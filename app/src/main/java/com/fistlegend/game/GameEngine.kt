package com.fistlegend.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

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
    val playerControlsP1: Boolean = true
) {
    val p1 = FighterState(p1Def, 280f, Arena.GROUND, 1, p1Def.maxHp, p1Def.maxHp)
    val p2 = FighterState(p2Def, 680f, Arena.GROUND, -1, p2Def.maxHp, p2Def.maxHp)

    var roundTime = 99f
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

    /** Emitted per frame; the renderer drains this list. */
    val events = ArrayList<HitEvent>(24)

    private var cpuTimer = 0f
    private var cpuInput = InputState()
    private var cpuReaction = 0.16f

    init {
        p1.skel.update(p1, 0f, 0f)
        p2.skel.update(p2, 0f, 0f)
        p1.skel.update(p1, 0f, 0f)
        p2.skel.update(p2, 0f, 0f)
    }

    fun update(dtRaw: Float, inputP1: InputState, inputP2: InputState) {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        time += dt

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
        over = true
        winner = when {
            p1.hp == p2.hp -> if (p1.x < Arena.WIDTH / 2f) 1 else 2
            p1.hp > p2.hp -> 1
            else -> 2
        }
        val wName = if (winner == 1) p1.def.name else p2.def.name
        message = "$wName WINS"
        messageTimer = 99f
        shake = 16f
        val loser = if (winner == 1) p2 else p1
        loser.begin(Action.KO, 1.2f)
        loser.vx = if (winner == 1) 190f else -190f
        loser.vy = -260f
        loser.onGround = false
        (if (winner == 1) p1 else p2).begin(Action.WIN, 2f)
        events.add(HitEvent(loser.x, loser.y - 120f, 5, 1.6f))
    }

    private fun step(s: FighterState, input: InputState, other: FighterState, dt: Float) {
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
            s.action == Action.SPECIAL || s.action == Action.HIT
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
            else -> false
        }
        if (!active || a.hasHit) return
        if (b.hitCooldown > 0f || b.action == Action.KO || b.action == Action.WIN) return

        val range = when (a.action) {
            Action.PUNCH -> 96f
            Action.KICK -> 118f
            Action.SPECIAL -> 136f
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
            else -> 0f
        }
        val blocked = b.action == Action.BLOCK
        var dmg = base * a.def.power * (0.92f + Random.nextFloat() * 0.16f) /
                (0.55f + 0.45f * b.def.defense)
        if (blocked) dmg *= 0.22f

        val kb = when (a.action) {
            Action.PUNCH -> 175f
            Action.KICK -> 265f
            Action.SPECIAL -> 430f
            else -> 0f
        } * (if (blocked) 0.32f else 1f)

        val dir = if (b.x >= a.x) 1f else -1f
        b.hp = max(0, b.hp - max(1, dmg.toInt()))
        b.flash = 1f
        b.hitCooldown = 0.22f
        b.combo = 0
        b.energy = min(100f, b.energy + if (blocked) 5f else 9f)
        b.vx = dir * kb

        if (!blocked) {
            b.begin(Action.HIT, if (a.action == Action.SPECIAL) 0.5f else 0.3f)
            if (a.action != Action.PUNCH) {
                b.vy = if (a.action == Action.SPECIAL) -230f else -120f
                b.onGround = false
            }
            b.skel.impulse(if (a.action == Action.SPECIAL) 1.5f else 1f, true)
            hitStop = when (a.action) {
                Action.PUNCH -> 0.05f
                Action.KICK -> 0.08f
                Action.SPECIAL -> 0.13f
                else -> 0f
            }
            shake = when (a.action) {
                Action.PUNCH -> 5f
                Action.KICK -> 9f
                Action.SPECIAL -> 16f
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
        comboTime = 1.8f

        val kind = when (a.action) {
            Action.PUNCH -> if (blocked) 3 else 0
            Action.KICK -> if (blocked) 3 else 1
            Action.SPECIAL -> if (blocked) 3 else 2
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

    // ------------------------------------------------------------------ CPU

    private fun cpuThink(dt: Float): InputState {
        cpuTimer -= dt
        if (cpuTimer > 0f) return cpuInput

        cpuTimer = cpuReaction + Random.nextFloat() * 0.1f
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
                    r < 0.45f -> InputState(left = toward < 0, right = toward > 0)
                    r < 0.62f -> InputState(block = true)
                    r < 0.74f -> InputState(kick = true)
                    else -> InputState()
                }
            }
            else -> {
                val r = Random.nextFloat()
                when {
                    r < 0.26f -> InputState(punch = true)
                    r < 0.44f -> InputState(kick = true)
                    r < 0.54f && p2.energy >= 55f -> InputState(special = true)
                    r < 0.70f -> InputState(block = true)
                    r < 0.82f -> InputState(left = toward > 0, right = toward < 0)
                    else -> InputState(punch = true)
                }
            }
        }
        return cpuInput
    }
}
