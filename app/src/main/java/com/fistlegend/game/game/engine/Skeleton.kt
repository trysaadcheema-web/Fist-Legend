package com.fistlegend.game.game.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Pose parameter indices (degrees). */
object Sk {
    const val LEAN = 0
    const val HEAD = 1
    const val B_SHOULDER = 2
    const val B_ELBOW = 3
    const val F_SHOULDER = 4
    const val F_ELBOW = 5
    const val B_HIP = 6
    const val B_KNEE = 7
    const val F_HIP = 8
    const val F_KNEE = 9
    const val COUNT = 10
}

/** Computed joint indices (local units, y down). */
object J {
    const val PELVIS = 0
    const val CHEST = 1
    const val NECK = 2
    const val HEAD = 3
    const val B_SHOULDER = 4
    const val B_ELBOW = 5
    const val B_HAND = 6
    const val F_SHOULDER = 7
    const val F_ELBOW = 8
    const val F_HAND = 9
    const val B_HIP = 10
    const val B_KNEE = 11
    const val B_FOOT = 12
    const val F_HIP = 13
    const val F_KNEE = 14
    const val F_FOOT = 15
    const val COUNT = 16
}

private const val DEG = 0.017453292f

/**
 * Rigid-body style procedural animation.
 *
 * Every joint of the fighter is driven by a damped spring (mass-spring model):
 * a target pose is computed from the current fighting action and the springs
 * chase it. The under-damped response gives weight, overshoot and follow
 * through (the "rigidbody" feel) instead of linear keyframe lerps.
 *
 * Legs are solved as a two-bone chain and the body is then grounded so the
 * lowest foot always touches the floor - bending the knees naturally lowers
 * the hips like a real crouch.
 */
class FighterSkeleton {

    val cur = FloatArray(Sk.COUNT)
    private val vel = FloatArray(Sk.COUNT)
    private val target = FloatArray(Sk.COUNT)
    private val tA = FloatArray(Sk.COUNT)
    private val tB = FloatArray(Sk.COUNT)

    // solved joints, local units
    val jx = FloatArray(J.COUNT)
    val jy = FloatArray(J.COUNT)

    private var ready = false

    // spring tuning: stiffness, damping (per second)
    private val stiffness = 1050f
    private val damping = 38f

    fun update(f: FighterState, dt: Float, time: Float) {
        buildTarget(f, time, target)
        if (!ready) {
            for (i in 0 until Sk.COUNT) cur[i] = target[i]
            ready = true
        }
        if (dt > 0f) {
            val h = dt * 0.5f
            repeat(2) {
                for (i in 0 until Sk.COUNT) {
                    val diff = target[i] - cur[i]
                    vel[i] += (diff * stiffness - vel[i] * damping) * h
                    cur[i] += vel[i] * h
                }
            }
        }
        layout(f)
    }

    /** Kick the springs when the fighter takes a hit. */
    fun impulse(power: Float, fromFront: Boolean) {
        val dir = if (fromFront) -1f else 1f
        vel[Sk.LEAN] += 520f * power * dir
        vel[Sk.HEAD] += 420f * power * dir
        vel[Sk.B_SHOULDER] += 700f * power * dir
        vel[Sk.F_SHOULDER] += 640f * power * dir
        vel[Sk.B_ELBOW] -= 500f * power
        vel[Sk.F_ELBOW] -= 460f * power
        vel[Sk.B_KNEE] += 380f * power
        vel[Sk.F_KNEE] += 340f * power
    }

    // ---------------------------------------------------------------- targets

    private fun buildTarget(f: FighterState, time: Float, out: FloatArray) {
        baseStance(f.def.style, out)
        val p = f.phase
        when (f.action) {
            Action.IDLE -> {
                val breathe = sin(time * 2.3f + f.x * 0.01f)
                out[Sk.LEAN] += breathe * 2.2f
                out[Sk.HEAD] += breathe * 1.4f
                out[Sk.B_SHOULDER] += breathe * 3f
                out[Sk.F_SHOULDER] -= breathe * 3f
                out[Sk.B_KNEE] += breathe * 2f
                out[Sk.F_KNEE] += breathe * 2f
                // style specific bounce
                if (f.def.style == FightStyle.BOXING) {
                    val b = sin(time * 6f)
                    out[Sk.B_KNEE] += b * 5f
                    out[Sk.F_KNEE] += b * 5f
                    out[Sk.F_SHOULDER] += b * 4f
                }
            }
            Action.WALK -> {
                val cyc = f.walkPhase
                val s = sin(cyc)
                val c = cos(cyc)
                out[Sk.F_HIP] += s * 26f
                out[Sk.B_HIP] -= s * 26f
                out[Sk.F_KNEE] += (0.5f - 0.5f * c) * 34f + 8f
                out[Sk.B_KNEE] += (0.5f + 0.5f * c) * 34f + 8f
                out[Sk.F_SHOULDER] -= s * 16f
                out[Sk.B_SHOULDER] += s * 16f
                out[Sk.LEAN] += 3f + abs(s) * 2f
                out[Sk.HEAD] -= 2f
            }
            Action.JUMP -> {
                val t = (1f - smooth(p, 0f, 1f)).coerceIn(0f, 1f)
                out[Sk.LEAN] = -4f - t * 6f
                out[Sk.F_HIP] = 34f + t * 8f
                out[Sk.B_HIP] = -24f - t * 8f
                out[Sk.F_KNEE] = 72f
                out[Sk.B_KNEE] = 66f
                out[Sk.F_SHOULDER] = 16f
                out[Sk.B_SHOULDER] = -4f
            }
            Action.PUNCH -> {
                // 0 .. 0.26 windup, 0.26 .. 0.46 strike, 0.54 .. 1 recover
                val t1 = smooth(p, 0f, 0.24f)
                val t2 = smooth(p, 0.24f, 0.44f)
                val t3 = smooth(p, 0.56f, 1f)

                baseStance(f.def.style, tA)
                tA[Sk.F_SHOULDER] = 6f
                tA[Sk.F_ELBOW] = 136f
                tA[Sk.B_SHOULDER] = 34f
                tA[Sk.B_ELBOW] = 118f
                tA[Sk.LEAN] = 0f
                tA[Sk.F_HIP] += 4f

                baseStance(f.def.style, tB)
                tB[Sk.F_SHOULDER] = 100f
                tB[Sk.F_ELBOW] = 2f
                tB[Sk.B_SHOULDER] = 2f
                tB[Sk.B_ELBOW] = 128f
                tB[Sk.LEAN] = 17f
                tB[Sk.HEAD] = -4f
                tB[Sk.F_HIP] -= 6f
                tB[Sk.B_HIP] -= 4f

                blend(out, tA, t1)
                blend(out, tB, t2 * (1f - t3))
            }
            Action.KICK -> {
                // chamber -> extend -> retract
                val t1 = smooth(p, 0f, 0.26f)
                val t2 = smooth(p, 0.26f, 0.46f)
                val t3 = smooth(p, 0.58f, 1f)

                baseStance(f.def.style, tA)
                tA[Sk.F_HIP] = 64f
                tA[Sk.F_KNEE] = 108f
                tA[Sk.LEAN] = -9f
                tA[Sk.B_HIP] = -8f
                tA[Sk.B_SHOULDER] = 46f
                tA[Sk.F_SHOULDER] = 24f
                tA[Sk.HEAD] = 6f

                baseStance(f.def.style, tB)
                tB[Sk.F_HIP] = 86f
                tB[Sk.F_KNEE] = 4f
                tB[Sk.LEAN] = -20f
                tB[Sk.B_HIP] = -4f
                tB[Sk.B_KNEE] = 12f
                tB[Sk.B_SHOULDER] = 66f
                tB[Sk.B_ELBOW] = 74f
                tB[Sk.F_SHOULDER] = 4f
                tB[Sk.F_ELBOW] = 70f
                tB[Sk.HEAD] = 10f

                blend(out, tA, t1)
                blend(out, tB, t2 * (1f - t3))
            }
            Action.SPECIAL -> {
                val t1 = smooth(p, 0f, 0.28f)
                val t2 = smooth(p, 0.28f, 0.48f)
                val t3 = smooth(p, 0.68f, 1f)

                baseStance(f.def.style, tA)
                tA[Sk.B_SHOULDER] = -22f
                tA[Sk.F_SHOULDER] = -14f
                tA[Sk.B_ELBOW] = 118f
                tA[Sk.F_ELBOW] = 126f
                tA[Sk.LEAN] = 12f
                tA[Sk.B_KNEE] = 44f
                tA[Sk.F_KNEE] = 44f

                baseStance(f.def.style, tB)
                tB[Sk.B_SHOULDER] = 94f
                tB[Sk.F_SHOULDER] = 88f
                tB[Sk.B_ELBOW] = 4f
                tB[Sk.F_ELBOW] = 8f
                tB[Sk.LEAN] = 22f
                tB[Sk.HEAD] = -8f
                tB[Sk.B_KNEE] = 26f
                tB[Sk.F_KNEE] = 30f
                tB[Sk.B_HIP] = -18f

                blend(out, tA, t1)
                blend(out, tB, t2 * (1f - t3))
            }
            Action.GRAB -> {
                val windup = smooth(p, 0f, .32f)
                val reach = smooth(p, .32f, .52f) * (1f - smooth(p, .66f, 1f))
                out[Sk.LEAN] = 4f + reach * 20f
                out[Sk.F_SHOULDER] = 25f + reach * 48f
                out[Sk.F_ELBOW] = 120f - reach * 90f
                out[Sk.B_SHOULDER] = 12f + reach * 38f
                out[Sk.B_ELBOW] = 132f - reach * 75f
                out[Sk.F_HIP] += windup * 5f
            }
            Action.WEAPON -> {
                val draw = smooth(p, 0f, .30f)
                val swing = smooth(p, .30f, .50f) * (1f - smooth(p, .62f, 1f))
                out[Sk.LEAN] = -8f + swing * 24f
                out[Sk.B_SHOULDER] = -12f + draw * 62f + swing * 58f
                out[Sk.B_ELBOW] = 92f - swing * 76f
                out[Sk.F_SHOULDER] = 28f + swing * 32f
                out[Sk.F_ELBOW] = 132f - swing * 54f
                out[Sk.F_HIP] -= swing * 16f
                out[Sk.B_HIP] -= swing * 10f
            }
            Action.BLOCK -> {
                out[Sk.F_SHOULDER] = 26f
                out[Sk.F_ELBOW] = 148f
                out[Sk.B_SHOULDER] = 20f
                out[Sk.B_ELBOW] = 154f
                out[Sk.LEAN] = -5f
                out[Sk.HEAD] = -4f
                out[Sk.B_KNEE] += 10f
                out[Sk.F_KNEE] += 10f
                out[Sk.F_HIP] = 8f
                out[Sk.B_HIP] = -12f
            }
            Action.HIT -> {
                out[Sk.LEAN] = -22f
                out[Sk.HEAD] = -18f
                out[Sk.F_SHOULDER] = -16f
                out[Sk.F_ELBOW] = 62f
                out[Sk.B_SHOULDER] = -28f
                out[Sk.B_ELBOW] = 54f
                out[Sk.B_KNEE] += 26f
                out[Sk.F_KNEE] += 30f
                out[Sk.F_HIP] = 14f
            }
            Action.WIN -> {
                val sway = sin(time * 3f)
                out[Sk.LEAN] = -7f + sway
                out[Sk.HEAD] = 6f
                out[Sk.B_SHOULDER] = 152f
                out[Sk.B_ELBOW] = 14f
                out[Sk.F_SHOULDER] = 160f
                out[Sk.F_ELBOW] = 10f
                out[Sk.B_HIP] = -8f
                out[Sk.F_HIP] = 10f
                out[Sk.B_KNEE] = 12f
                out[Sk.F_KNEE] = 12f
            }
            Action.KO -> {
                out[Sk.LEAN] = -26f
                out[Sk.HEAD] = -14f
                out[Sk.B_SHOULDER] = -34f
                out[Sk.F_SHOULDER] = -26f
                out[Sk.B_ELBOW] = 24f
                out[Sk.F_ELBOW] = 30f
                out[Sk.B_KNEE] = 46f
                out[Sk.F_KNEE] = 52f
                out[Sk.B_HIP] = -6f
                out[Sk.F_HIP] = 10f
            }
        }
    }

    private fun baseStance(style: FightStyle, o: FloatArray) {
        when (style) {
            FightStyle.KUNG_FU -> {
                o[Sk.LEAN] = 6f; o[Sk.HEAD] = 0f
                o[Sk.B_SHOULDER] = 22f; o[Sk.B_ELBOW] = 104f
                o[Sk.F_SHOULDER] = 40f; o[Sk.F_ELBOW] = 96f
                o[Sk.B_HIP] = -24f; o[Sk.B_KNEE] = 26f
                o[Sk.F_HIP] = 20f; o[Sk.F_KNEE] = 24f
            }
            FightStyle.BOXING -> {
                o[Sk.LEAN] = 8f; o[Sk.HEAD] = -2f
                o[Sk.B_SHOULDER] = 26f; o[Sk.B_ELBOW] = 112f
                o[Sk.F_SHOULDER] = 44f; o[Sk.F_ELBOW] = 104f
                o[Sk.B_HIP] = -14f; o[Sk.B_KNEE] = 18f
                o[Sk.F_HIP] = 12f; o[Sk.F_KNEE] = 16f
            }
            FightStyle.MUAY_THAI -> {
                o[Sk.LEAN] = 4f; o[Sk.HEAD] = 0f
                o[Sk.B_SHOULDER] = 30f; o[Sk.B_ELBOW] = 120f
                o[Sk.F_SHOULDER] = 50f; o[Sk.F_ELBOW] = 112f
                o[Sk.B_HIP] = -16f; o[Sk.B_KNEE] = 22f
                o[Sk.F_HIP] = 18f; o[Sk.F_KNEE] = 22f
            }
            FightStyle.KARATE -> {
                o[Sk.LEAN] = 2f; o[Sk.HEAD] = 0f
                o[Sk.B_SHOULDER] = 16f; o[Sk.B_ELBOW] = 92f
                o[Sk.F_SHOULDER] = 32f; o[Sk.F_ELBOW] = 86f
                o[Sk.B_HIP] = -26f; o[Sk.B_KNEE] = 20f
                o[Sk.F_HIP] = 22f; o[Sk.F_KNEE] = 18f
            }
            FightStyle.TAEKWONDO -> {
                o[Sk.LEAN] = -2f; o[Sk.HEAD] = -1f
                o[Sk.B_SHOULDER] = 18f; o[Sk.B_ELBOW] = 112f
                o[Sk.F_SHOULDER] = 42f; o[Sk.F_ELBOW] = 100f
                o[Sk.B_HIP] = -34f; o[Sk.B_KNEE] = 30f
                o[Sk.F_HIP] = 28f; o[Sk.F_KNEE] = 24f
            }
            FightStyle.JUDO -> {
                o[Sk.LEAN] = 10f; o[Sk.HEAD] = 2f
                o[Sk.B_SHOULDER] = 46f; o[Sk.B_ELBOW] = 92f
                o[Sk.F_SHOULDER] = 62f; o[Sk.F_ELBOW] = 86f
                o[Sk.B_HIP] = -18f; o[Sk.B_KNEE] = 29f
                o[Sk.F_HIP] = 17f; o[Sk.F_KNEE] = 28f
            }
            FightStyle.CAPOEIRA -> {
                o[Sk.LEAN] = 12f; o[Sk.HEAD] = 4f
                o[Sk.B_SHOULDER] = -8f; o[Sk.B_ELBOW] = 118f
                o[Sk.F_SHOULDER] = 52f; o[Sk.F_ELBOW] = 72f
                o[Sk.B_HIP] = -38f; o[Sk.B_KNEE] = 34f
                o[Sk.F_HIP] = 32f; o[Sk.F_KNEE] = 31f
            }
        }
    }

    private fun blend(dst: FloatArray, src: FloatArray, t: Float) {
        if (t <= 0f) return
        val k = t.coerceIn(0f, 1f)
        for (i in 0 until Sk.COUNT) dst[i] += (src[i] - dst[i]) * k
    }

    private fun smooth(x: Float, a: Float, b: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    // ------------------------------------------------------------- kinematics

    private fun layout(f: FighterState) {
        val lean = cur[Sk.LEAN] * DEG
        val sinL = sin(lean)
        val cosL = cos(lean)

        // spine from pelvis
        jx[J.PELVIS] = 0f
        jy[J.PELVIS] = 0f
        val spine = 38f
        jx[J.CHEST] = sinL * spine
        jy[J.CHEST] = -cosL * spine

        val nLean = lean * 0.72f
        val neckLen = 12f
        jx[J.NECK] = jx[J.CHEST] + sin(nLean) * neckLen
        jy[J.NECK] = jy[J.CHEST] - cos(nLean) * neckLen

        val headLean = nLean + cur[Sk.HEAD] * DEG
        jx[J.HEAD] = jx[J.NECK] + sin(headLean) * 11f
        jy[J.HEAD] = jy[J.NECK] - cos(headLean) * 11f

        // shoulders: perpendicular to spine
        val shW = 11f
        jx[J.B_SHOULDER] = jx[J.CHEST] - cosL * shW
        jy[J.B_SHOULDER] = jy[J.CHEST] - sinL * shW
        jx[J.F_SHOULDER] = jx[J.CHEST] + cosL * shW
        jy[J.F_SHOULDER] = jy[J.CHEST] + sinL * shW

        arm(J.B_SHOULDER, cur[Sk.B_SHOULDER], cur[Sk.B_ELBOW], J.B_ELBOW, J.B_HAND)
        arm(J.F_SHOULDER, cur[Sk.F_SHOULDER], cur[Sk.F_ELBOW], J.F_ELBOW, J.F_HAND)

        // hips
        jx[J.B_HIP] = -7f
        jy[J.B_HIP] = 1f
        jx[J.F_HIP] = 7f
        jy[J.F_HIP] = 1f

        leg(J.B_HIP, cur[Sk.B_HIP], cur[Sk.B_KNEE], J.B_KNEE, J.B_FOOT)
        leg(J.F_HIP, cur[Sk.F_HIP], cur[Sk.F_KNEE], J.F_KNEE, J.F_FOOT)

        // ground the lowest foot
        val ground = 64f
        val low = maxOf(jy[J.B_FOOT], jy[J.F_FOOT])
        val shift = ground - low
        for (i in 0 until J.COUNT) jy[i] += shift
    }

    private fun arm(joint: Int, shoulderDeg: Float, elbowDeg: Float, elbowIdx: Int, handIdx: Int) {
        val a1 = shoulderDeg * DEG
        val ex = jx[joint] + sin(a1) * 26f
        val ey = jy[joint] + cos(a1) * 26f
        jx[elbowIdx] = ex
        jy[elbowIdx] = ey
        val a2 = a1 + elbowDeg * DEG
        jx[handIdx] = ex + sin(a2) * 24f
        jy[handIdx] = ey + cos(a2) * 24f
    }

    private fun leg(joint: Int, hipDeg: Float, kneeDeg: Float, kneeIdx: Int, footIdx: Int) {
        val a1 = hipDeg * DEG
        val kx = jx[joint] + sin(a1) * 32f
        val ky = jy[joint] + cos(a1) * 32f
        jx[kneeIdx] = kx
        jy[kneeIdx] = ky
        val a2 = a1 - kneeDeg * DEG
        jx[footIdx] = kx + sin(a2) * 31f
        jy[footIdx] = ky + cos(a2) * 31f
    }
}
