package com.fistlegend.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object Arena {
    const val WIDTH = 960f
    const val HEIGHT = 540f
    const val GROUND = 430f
    const val LEFT_BOUND = 60f
    const val RIGHT_BOUND = 900f
}

class GameEngine(
    val p1Def: FighterDef,
    val p2Def: FighterDef,
    val vsCpu: Boolean,
    val playerControlsP1: Boolean = true
) {
    var p1 = FighterState(p1Def, 260f, Arena.GROUND, 1, p1Def.maxHp, p1Def.maxHp)
    var p2 = FighterState(p2Def, 700f, Arena.GROUND, -1, p2Def.maxHp, p2Def.maxHp)
    var roundTime = 99f
    var over = false
    var winner: Int = 0 // 1 or 2
    var message = "FIGHT!"
    var messageTimer = 1.5f
    var shake = 0f

    private var cpuTimer = 0f
    private var cpuInput = InputState()

    fun update(dt: Float, inputP1: InputState, inputP2: InputState) {
        if (over) return
        val d = dt.coerceAtMost(0.032f)
        roundTime = max(0f, roundTime - d)
        if (messageTimer > 0f) messageTimer -= d
        if (shake > 0f) shake = max(0f, shake - d * 18f)

        val i1 = inputP1
        val i2 = if (vsCpu) cpuThink(d) else inputP2

        p1 = step(p1, i1, p2, d, true)
        p2 = step(p2, i2, p1, d, false)

        // re-face
        p1 = p1.copy(facing = if (p2.x >= p1.x) 1 else -1)
        p2 = p2.copy(facing = if (p1.x >= p2.x) 1 else -1)

        // resolve hits
        resolveHits()

        // clamp
        p1 = p1.copy(x = p1.x.coerceIn(Arena.LEFT_BOUND, Arena.RIGHT_BOUND))
        p2 = p2.copy(x = p2.x.coerceIn(Arena.LEFT_BOUND, Arena.RIGHT_BOUND))

        // ko / timeout
        if (p1.hp <= 0 || p2.hp <= 0 || roundTime <= 0f) {
            over = true
            winner = when {
                p1.hp == p2.hp -> if (p1.x < Arena.WIDTH / 2) 1 else 2
                p1.hp > p2.hp -> 1
                else -> 2
            }
            val wName = if (winner == 1) p1.def.name else p2.def.name
            message = "$wName WINS!"
            messageTimer = 99f
            p1 = p1.copy(action = if (winner == 1) Action.WIN else Action.KO, actionTime = 2f)
            p2 = p2.copy(action = if (winner == 2) Action.WIN else Action.KO, actionTime = 2f)
        }
    }

    private fun step(self: FighterState, input: InputState, other: FighterState, dt: Float, isP1: Boolean): FighterState {
        var s = self
        s = s.copy(
            actionTime = max(0f, s.actionTime - dt),
            cooldown = max(0f, s.cooldown - dt),
            hitCooldown = max(0f, s.hitCooldown - dt)
        )

        // gravity / jump not used much, keep grounded
        var vy = s.vy
        var y = s.y + vy * dt
        var onGround = s.onGround
        if (y >= Arena.GROUND) { y = Arena.GROUND; vy = 0f; onGround = true }

        // if in hitstun or attack animation, limit control
        val busy = s.action == Action.HIT || s.action == Action.KO || s.action == Action.WIN ||
                ((s.action == Action.PUNCH || s.action == Action.KICK || s.action == Action.SPECIAL) && s.actionTime > 0f)

        if (s.action == Action.HIT && s.actionTime <= 0f) s = s.copy(action = Action.IDLE)
        if (s.action == Action.BLOCK && !input.block) s = s.copy(action = Action.IDLE)

        var x = s.x
        var action = s.action
        var actionTime = s.actionTime
        var cooldown = s.cooldown
        var energy = min(100f, s.energy + dt * 8f)

        if (!busy) {
            var moving = false
            val speed = 220f * s.def.speed
            if (input.left && !input.right) {
                x -= speed * dt; moving = true; s = s.copy(facing = -1)
            } else if (input.right && !input.left) {
                x += speed * dt; moving = true; s = s.copy(facing = 1)
            }

            // prevent overlap too much
            val minDist = 58f
            val otherX = other.x
            if (abs(x - otherX) < minDist) {
                val dir = if (x < otherX) -1f else 1f
                x = otherX + dir * minDist
            }

            when {
                input.special && energy >= 60f && cooldown <= 0f -> {
                    action = Action.SPECIAL; actionTime = 0.55f; cooldown = 0.8f; energy -= 60f
                }
                input.kick && cooldown <= 0f -> {
                    action = Action.KICK; actionTime = 0.38f; cooldown = 0.35f
                }
                input.punch && cooldown <= 0f -> {
                    action = Action.PUNCH; actionTime = 0.28f; cooldown = 0.22f
                }
                input.block -> {
                    action = Action.BLOCK; actionTime = 0.1f
                }
                moving -> {
                    action = Action.WALK; actionTime = 0.1f
                }
                else -> {
                    action = Action.IDLE; actionTime = 0.1f
                }
            }
        } else {
            // small pushback during hit
            if (s.action == Action.HIT) {
                x += s.vx * dt
                // friction
                val nvx = s.vx * 0.85f
                s = s.copy(vx = if (abs(nvx) < 5f) 0f else nvx)
            }
        }

        return s.copy(x = x, y = y, vy = vy, onGround = onGround, action = action, actionTime = actionTime, cooldown = cooldown, energy = energy)
    }

    private fun resolveHits() {
        // P1 attacks P2
        if ((p1.action == Action.PUNCH || p1.action == Action.KICK || p1.action == Action.SPECIAL) && p1.actionTime > 0.05f && p1.actionTime < 0.25f || (p1.action == Action.SPECIAL && p1.actionTime > 0.05f && p1.actionTime < 0.45f)) {
            tryHit(attacker = 1)
        }
        if ((p2.action == Action.PUNCH || p2.action == Action.KICK || p2.action == Action.SPECIAL) && p2.actionTime > 0.05f && p2.actionTime < 0.25f || (p2.action == Action.SPECIAL && p2.actionTime > 0.05f && p2.actionTime < 0.45f)) {
            tryHit(attacker = 2)
        }
    }

    private fun tryHit(attacker: Int) {
        val a = if (attacker == 1) p1 else p2
        val b = if (attacker == 1) p2 else p1
        if (b.hitCooldown > 0f || b.action == Action.KO || b.action == Action.WIN) return
        val range = when (a.action) {
            Action.PUNCH -> 85f
            Action.KICK -> 105f
            Action.SPECIAL -> 120f
            else -> 0f
        }
        val dx = b.x - a.x
        val facingOk = (a.facing == 1 && dx > -10f) || (a.facing == -1 && dx < 10f)
        if (facingOk && abs(dx) < range && abs(b.y - a.y) < 80f) {
            val base = when (a.action) {
                Action.PUNCH -> 6f
                Action.KICK -> 9f
                Action.SPECIAL -> 16f
                else -> 0f
            }
            var dmg = base * a.def.power * (0.9f + Random.nextFloat() * 0.2f)
            val blocked = b.action == Action.BLOCK
            if (blocked) dmg *= 0.25f
            val kb = (if (a.action == Action.SPECIAL) 260f else 140f) * (if (blocked) 0.3f else 1f)
            val newHp = max(0, (b.hp - dmg.toInt().coerceAtLeast(1)).toInt())
            val hitAction = if (blocked) Action.BLOCK else Action.HIT
            val hitTime = if (blocked) 0.18f else 0.28f
            val nb = b.copy(
                hp = newHp,
                action = hitAction,
                actionTime = hitTime,
                hitCooldown = 0.25f,
                vx = if (a.x < b.x) kb else -kb,
                combo = 0,
                energy = min(100f, b.energy + if (blocked) 6f else 10f)
            )
            val na = a.copy(combo = a.combo + 1, energy = min(100f, a.energy + 6f))
            if (attacker == 1) { p1 = na; p2 = nb } else { p2 = na; p1 = nb }
            shake = if (a.action == Action.SPECIAL) 8f else 4f
            message = if (a.action == Action.SPECIAL) "${a.def.specialName}!" else ""
            if (message.isNotEmpty()) messageTimer = 0.6f
        }
    }

    private fun cpuThink(dt: Float): InputState {
        cpuTimer -= dt
        if (cpuTimer <= 0f) {
            cpuTimer = 0.12f + Random.nextFloat() * 0.12f
            val dist = p2.x - p1.x
            val ad = abs(dist)
            val retreat = p2.hp < 25 && p1.hp > 35
            cpuInput = when {
                retreat && ad < 140f -> InputState(left = dist > 0, right = dist < 0, block = Random.nextFloat() < 0.4f)
                ad > 120f -> InputState(left = dist > 0, right = dist < 0)
                ad > 90f -> {
                    val r = Random.nextFloat()
                    when {
                        r < 0.35f -> InputState(left = dist > 0, right = dist < 0)
                        r < 0.55f -> InputState(block = true)
                        else -> InputState()
                    }
                }
                else -> {
                    val r = Random.nextFloat()
                    when {
                        r < 0.25f -> InputState(punch = true)
                        r < 0.45f -> InputState(kick = true)
                        r < 0.55f && p2.energy >= 60f -> InputState(special = true)
                        r < 0.70f -> InputState(block = true)
                        r < 0.82f -> InputState(left = dist < 0, right = dist > 0) // back off
                        else -> InputState(punch = true)
                    }
                }
            }
        }
        return cpuInput
    }
}
