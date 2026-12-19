package com.fistlegend.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Fixed capacity particle pool. Nothing is allocated while the fight runs,
 * so spark bursts never trigger a GC pause.
 */
class ParticleSystem(private val cap: Int = 180) {
    private val px = FloatArray(cap)
    private val py = FloatArray(cap)
    private val vx = FloatArray(cap)
    private val vy = FloatArray(cap)
    private val life = FloatArray(cap)
    private val maxLife = FloatArray(cap)
    private val size = FloatArray(cap)
    private val rot = FloatArray(cap)
    private val spin = FloatArray(cap)
    private val kind = IntArray(cap)
    private val col = IntArray(cap)
    private var cursor = 0

    fun clear() {
        for (i in 0 until cap) life[i] = 0f
    }

    fun spawn(
        x: Float, y: Float, vx0: Float, vy0: Float,
        lifeSec: Float, sz: Float, color: Int, k: Int
    ) {
        val i = cursor
        cursor = (cursor + 1) % cap
        px[i] = x; py[i] = y
        vx[i] = vx0; vy[i] = vy0
        life[i] = lifeSec; maxLife[i] = lifeSec
        size[i] = sz; col[i] = color; kind[i] = k
        rot[i] = Random.nextFloat() * 6.28f
        spin[i] = (Random.nextFloat() - 0.5f) * 14f
    }

    // ------------------------------------------------------------- emitters

    fun impact(x: Float, y: Float, power: Float, type: Int) {
        val p = power.coerceIn(0.5f, 2f)
        when (type) {
            3 -> { // block
                for (i in 0 until 6) {
                    val a = Random.nextFloat() * 6.28f
                    val sp = (60f + Random.nextFloat() * 90f)
                    spawn(x, y, sin(a) * sp, (Random.nextFloat() - 0.7f) * sp, 0.24f, 4f + Random.nextFloat() * 3f, 0xCCCFE8FF.toInt(), 0)
                }
                spawn(x, y, 0f, 0f, 0.22f, 16f, 0x88BBD6FF.toInt(), 2)
            }
            2 -> { // special
                for (i in 0 until 26) {
                    val a = Random.nextFloat() * 6.28f
                    val sp = 140f + Random.nextFloat() * 300f
                    spawn(x, y, sin(a) * sp, (Random.nextFloat() - 0.5f) * sp, 0.5f, 6f + Random.nextFloat() * 7f, 0xFFFFC24B.toInt(), 0)
                }
                for (i in 0 until 10) {
                    val a = Random.nextFloat() * 6.28f
                    spawn(x, y, sin(a) * 60f, (Random.nextFloat() - 0.5f) * 60f, 0.42f, 10f, 0xFFFFF1C0.toInt(), 1)
                }
                spawn(x, y, 0f, 0f, 0.45f, 26f, 0xAAFFD27A.toInt(), 2)
            }
            1 -> { // kick
                for (i in 0 until 14) {
                    val a = Random.nextFloat() * 6.28f
                    val sp = (90f + Random.nextFloat() * 170f) * p
                    spawn(x, y, sin(a) * sp, (Random.nextFloat() - 0.5f) * sp, 0.34f, 5f + Random.nextFloat() * 5f, 0xFFFFE0A8.toInt(), 0)
                }
                spawn(x, y, 0f, 0f, 0.3f, 20f, 0x99FFD27A.toInt(), 2)
            }
            else -> { // punch
                for (i in 0 until 10) {
                    val a = Random.nextFloat() * 6.28f
                    val sp = (80f + Random.nextFloat() * 140f) * p
                    spawn(x, y, sin(a) * sp, (Random.nextFloat() - 0.5f) * sp, 0.28f, 4f + Random.nextFloat() * 4f, 0xFFFFF0C8.toInt(), 0)
                }
                spawn(x, y, 0f, 0f, 0.26f, 15f, 0x99FFFFFF.toInt(), 2)
            }
        }
    }

    fun dust(x: Float, y: Float) {
        for (i in 0 until 7) {
            val dir = if (Random.nextBoolean()) 1f else -1f
            spawn(
                x + (Random.nextFloat() - 0.5f) * 30f, y,
                dir * (30f + Random.nextFloat() * 70f), -20f - Random.nextFloat() * 40f,
                0.5f, 8f + Random.nextFloat() * 8f, 0x55C9B79A.toInt(), 1
            )
        }
    }

    fun ember(w: Float, h: Float) {
        spawn(
            Random.nextFloat() * w, h * (0.55f + Random.nextFloat() * 0.45f),
            (Random.nextFloat() - 0.5f) * 20f, -18f - Random.nextFloat() * 30f,
            2.4f + Random.nextFloat() * 2.4f, 2f + Random.nextFloat() * 3f,
            if (Random.nextBoolean()) 0x88FF9A3C.toInt() else 0x66FFD27A.toInt(), 3
        )
    }

    fun ko(x: Float, y: Float) {
        for (i in 0 until 22) {
            val a = Random.nextFloat() * 6.28f
            val sp = 120f + Random.nextFloat() * 260f
            spawn(x, y, sin(a) * sp, (Random.nextFloat() - 0.7f) * sp, 0.8f, 6f + Random.nextFloat() * 8f, 0xFFFF5252.toInt(), 0)
        }
        spawn(x, y, 0f, 0f, 0.7f, 34f, 0xAAFF5252.toInt(), 2)
    }

    // ---------------------------------------------------------------- update

    fun update(dt: Float) {
        for (i in 0 until cap) {
            if (life[i] <= 0f) continue
            life[i] -= dt
            px[i] += vx[i] * dt
            py[i] += vy[i] * dt
            when (kind[i]) {
                1 -> { // dust: rises and slows
                    vy[i] += 30f * dt
                    vx[i] *= 0.96f
                }
                3 -> { // ember: floats up
                    vy[i] *= 0.995f
                    vx[i] += sin(py[i] * 0.02f) * 8f * dt
                }
                2 -> { // ring: expands
                    size[i] += 150f * dt
                }
                else -> { // spark
                    vy[i] += 900f * dt
                    vx[i] *= 0.97f
                }
            }
            rot[i] += spin[i] * dt
        }
    }

    fun drawBack(scope: DrawScope) = draw(scope, back = true)
    fun drawFront(scope: DrawScope) = draw(scope, back = false)

    private fun draw(scope: DrawScope, back: Boolean) {
        for (i in 0 until cap) {
            if (life[i] <= 0f) continue
            val k = kind[i]
            val isBack = k == 1 || k == 3
            if (isBack != back) continue
            val t = (life[i] / maxLife[i]).coerceIn(0f, 1f)
            val c = Color(col[i])
            when (k) {
                2 -> {
                    val a = t * 0.55f
                    scope.drawCircle(
                        color = c.copy(alpha = c.alpha * a),
                        radius = size[i],
                        center = Offset(px[i], py[i]),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f + (1f - t) * 4f)
                    )
                }
                1 -> {
                    scope.drawCircle(
                        color = c.copy(alpha = c.alpha * t * 0.7f),
                        radius = size[i] * (0.6f + (1f - t) * 0.8f),
                        center = Offset(px[i], py[i])
                    )
                }
                3 -> {
                    scope.drawCircle(
                        color = c.copy(alpha = c.alpha * t),
                        radius = size[i] * t,
                        center = Offset(px[i], py[i])
                    )
                }
                else -> {
                    val len = size[i] * (1.4f + (1f - t) * 2.2f)
                    val dx = sin(rot[i]) * len
                    val dy = cos(rot[i]) * len
                    scope.drawLine(
                        color = c.copy(alpha = c.alpha * t),
                        start = Offset(px[i] - dx, py[i] - dy),
                        end = Offset(px[i] + dx, py[i] + dy),
                        strokeWidth = size[i] * 0.45f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
