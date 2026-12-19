package com.fistlegend.game

import com.fistlegend.game.game.engine.Action
import com.fistlegend.game.game.engine.Arena
import com.fistlegend.game.game.engine.FighterDef
import com.fistlegend.game.game.engine.FighterState
import com.fistlegend.game.game.engine.GameEngine
import com.fistlegend.game.game.engine.J

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// =====================================================================
//  STATIC ARENA  (baked once into an ImageBitmap -> zero cost per frame)
// =====================================================================

private fun DrawScope.drawArenaStatic(w: Float, h: Float) {
    val horizon = h * 0.60f
    val floorTop = h * 0.655f

    // ---- sky
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF04050D),
            0.30f to Color(0xFF0B0E28),
            0.52f to Color(0xFF231033),
            0.64f to Color(0xFF5A2028),
            1f to Color(0xFF120A10),
            startY = 0f, endY = h
        ),
        size = Size(w, h)
    )

    // ---- stars
    val rnd = Random(1337)
    for (i in 0 until 90) {
        val x = rnd.nextFloat() * w
        val y = rnd.nextFloat() * horizon * 0.92f
        val a = 0.15f + rnd.nextFloat() * 0.55f
        val r = 0.6f + rnd.nextFloat() * 1.5f
        drawCircle(Color.White.copy(alpha = a), r, Offset(x, y))
    }

    // ---- moon
    val mx = w * 0.795f
    val my = h * 0.165f
    val mr = h * 0.052f
    drawCircle(Color(0x14FFD9A0), mr * 4.4f, Offset(mx, my))
    drawCircle(Color(0x1EFFD9A0), mr * 2.5f, Offset(mx, my))
    drawCircle(Color(0x33FFE7C4), mr * 1.35f, Offset(mx, my))
    drawCircle(Color(0xFFF7E2BE), mr, Offset(mx, my))
    drawCircle(Color(0xFFE6CDA4), mr * 0.22f, Offset(mx - mr * 0.32f, my - mr * 0.25f))
    drawCircle(Color(0xFFE6CDA4), mr * 0.14f, Offset(mx + mr * 0.30f, my + mr * 0.10f))
    drawCircle(Color(0xFFE6CDA4), mr * 0.10f, Offset(mx - mr * 0.05f, my + mr * 0.38f))

    // ---- clouds
    for (i in 0 until 6) {
        val cx = w * (0.06f + i * 0.17f) + rnd.nextFloat() * 40f
        val cy = horizon * (0.30f + rnd.nextFloat() * 0.42f)
        val cw = w * (0.10f + rnd.nextFloat() * 0.14f)
        val ch = h * (0.018f + rnd.nextFloat() * 0.022f)
        drawOval(Color(0x14B7A8E0), topLeft = Offset(cx, cy), size = Size(cw, ch))
        drawOval(Color(0x10FFB27A), topLeft = Offset(cx + cw * 0.2f, cy + ch * 0.4f), size = Size(cw * 0.7f, ch * 0.7f))
    }

    // ---- far mountains
    val mtn = Path().apply {
        moveTo(0f, horizon)
        var x = 0f
        var i = 0
        while (x < w) {
            val peakH = h * (0.055f + (i % 4) * 0.018f + rnd.nextFloat() * 0.02f)
            val seg = w * 0.11f
            lineTo(x + seg * 0.5f, horizon - peakH)
            lineTo(x + seg, horizon)
            x += seg
            i++
        }
        lineTo(w, horizon + h * 0.03f)
        lineTo(0f, horizon + h * 0.03f)
        close()
    }
    drawPath(mtn, Color(0xFF1A1430))
    drawPath(mtn, Color(0x22000000), style = Stroke(1.5f))

    // ---- distant city
    var bx = -20f
    while (bx < w + 20f) {
        val bw = w * (0.035f + rnd.nextFloat() * 0.045f)
        val bh = h * (0.045f + rnd.nextFloat() * 0.085f)
        val by = floorTop - bh
        drawRect(Color(0xFF120E22), topLeft = Offset(bx, by), size = Size(bw, bh + 2f))
        // windows
        var wy = by + h * 0.012f
        while (wy < floorTop - h * 0.008f) {
            var wx = bx + bw * 0.18f
            while (wx < bx + bw * 0.82f) {
                if (rnd.nextFloat() < 0.42f) {
                    drawRect(
                        Color(0x33FFC46A),
                        topLeft = Offset(wx, wy),
                        size = Size(bw * 0.13f, h * 0.007f)
                    )
                }
                wx += bw * 0.28f
            }
            wy += h * 0.016f
        }
        bx += bw + w * 0.008f
    }

    // ---- pagoda silhouette (left) and (right)
    fun pagoda(cx: Float, baseY: Float, sc: Float) {
        val body = Color(0xFF0E0A18)
        drawRect(body, topLeft = Offset(cx - 34f * sc, baseY - 120f * sc), size = Size(68f * sc, 120f * sc))
        for (level in 0..3) {
            val ly = baseY - 120f * sc + level * 26f * sc
            val half = (56f - level * 9f) * sc
            val roof = Path().apply {
                moveTo(cx - half, ly)
                quadraticBezierTo(cx, ly - 22f * sc, cx + half, ly)
                lineTo(cx + half * 0.72f, ly + 6f * sc)
                lineTo(cx - half * 0.72f, ly + 6f * sc)
                close()
            }
            drawPath(roof, body)
        }
        drawRect(body, topLeft = Offset(cx - 2f * sc, baseY - 150f * sc), size = Size(4f * sc, 30f * sc))
        drawCircle(Color(0x44FF9A3C), 12f * sc, Offset(cx, baseY - 148f * sc))
        drawCircle(Color(0xFFFFB35C), 3.2f * sc, Offset(cx, baseY - 148f * sc))
    }
    pagoda(w * 0.085f, floorTop + 2f, min(w / 960f, h / 540f) * 1.15f)
    pagoda(w * 0.93f, floorTop + 2f, min(w / 960f, h / 540f) * 0.95f)

    // ---- hanging lanterns
    fun lantern(x: Float, y: Float, r: Float) {
        drawLine(Color(0x66101018), Offset(x, 0f), Offset(x, y - r), strokeWidth = 1.6f)
        drawCircle(Color(0x33FF6A1A), r * 3.4f, Offset(x, y))
        drawCircle(Color(0x55FF8A3C), r * 1.9f, Offset(x, y))
        drawOval(Color(0xFFE04A22), topLeft = Offset(x - r, y - r * 1.25f), size = Size(r * 2f, r * 2.5f))
        drawOval(Color(0xFFFFC46A), topLeft = Offset(x - r * 0.55f, y - r * 0.9f), size = Size(r * 1.1f, r * 1.6f))
        drawRect(Color(0xFF2A1A12), topLeft = Offset(x - r * 0.4f, y - r * 1.4f), size = Size(r * 0.8f, r * 0.2f))
        drawRect(Color(0xFF2A1A12), topLeft = Offset(x - r * 0.4f, y + r * 1.15f), size = Size(r * 0.8f, r * 0.2f))
    }
    lantern(w * 0.20f, h * 0.30f, h * 0.014f)
    lantern(w * 0.80f, h * 0.26f, h * 0.012f)
    lantern(w * 0.31f, h * 0.19f, h * 0.009f)
    lantern(w * 0.69f, h * 0.18f, h * 0.009f)

    // ---- fog band
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0x00000000),
            0.45f to Color(0x22604A7A),
            1f to Color(0x00000000),
            startY = horizon - h * 0.05f, endY = floorTop + h * 0.03f
        ),
        topLeft = Offset(0f, horizon - h * 0.05f),
        size = Size(w, h * 0.13f)
    )

    // ---- floor
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF2A2030),
            0.25f to Color(0xFF1D1626),
            1f to Color(0xFF0C0810),
            startY = floorTop, endY = h
        ),
        topLeft = Offset(0f, floorTop),
        size = Size(w, h - floorTop)
    )

    // floor top edge highlight
    drawRect(Color(0xFFFF8A3C), topLeft = Offset(0f, floorTop - 1.5f), size = Size(w, 2.2f))
    drawRect(Color(0x33FFC46A), topLeft = Offset(0f, floorTop - 4f), size = Size(w, 2.5f))

    // perspective grid
    val vpx = w * 0.5f
    val vpy = horizon - h * 0.10f
    for (i in -14..14) {
        val bx2 = vpx + i * w * 0.085f
        drawLine(
            Color(0x14FFC46A),
            Offset(bx2, floorTop),
            Offset(vpx + (bx2 - vpx) * 2.4f, h),
            strokeWidth = 1.2f
        )
    }
    var ly = floorTop + h * 0.02f
    var step = h * 0.018f
    while (ly < h) {
        drawLine(Color(0x10FFC46A), Offset(0f, ly), Offset(w, ly), strokeWidth = 1.1f)
        ly += step
        step *= 1.34f
    }

    // arena emblem
    val ecx = w * 0.5f
    val ecy = h * 0.845f
    val erx = w * 0.20f
    val ery = h * 0.075f
    drawOval(Color(0x22FF8A3C), topLeft = Offset(ecx - erx, ecy - ery), size = Size(erx * 2, ery * 2))
    drawOval(
        Color(0x55FFC46A),
        topLeft = Offset(ecx - erx, ecy - ery),
        size = Size(erx * 2, ery * 2),
        style = Stroke(2f)
    )
    drawOval(
        Color(0x33FFC46A),
        topLeft = Offset(ecx - erx * 0.62f, ecy - ery * 0.62f),
        size = Size(erx * 1.24f, ery * 1.24f),
        style = Stroke(1.4f)
    )

    // ---- vignette
    drawRect(
        brush = Brush.radialGradient(
            0f to Color(0x00000000),
            0.55f to Color(0x22000000),
            1f to Color(0xE0000000),
            center = Offset(w * 0.5f, h * 0.52f),
            radius = w * 0.72f
        ),
        size = Size(w, h)
    )
}

// =====================================================================
//  FIGHTER ART
// =====================================================================

private fun DrawScope.capsule(a: Offset, b: Offset, w: Float, c: Color) {
    drawLine(Color(0x99040509), start = a, end = b, strokeWidth = w + 3.4f, cap = StrokeCap.Round)
    drawLine(c, start = a, end = b, strokeWidth = w, cap = StrokeCap.Round)
    drawLine(Color(0x1AFFFFFF), start = a, end = b, strokeWidth = w * 0.34f, cap = StrokeCap.Round)
}

private fun DrawScope.fist(center: Offset, r: Float, c: Color) {
    drawCircle(Color(0x99040509), r + 1.8f, center)
    drawCircle(c, r, center)
    drawCircle(Color(0x33FFFFFF), r * 0.55f, Offset(center.x - r * 0.22f, center.y - r * 0.26f))
}

private fun DrawScope.foot(ankle: Offset, s: Float, c: Color) {
    capsule(ankle, Offset(ankle.x + 10f * s, ankle.y + 1.5f * s), 9f * s, c)
}

class FighterPainter(private val def: FighterDef) {

    private val torso = Path()
    private var builtScale = -1f
    private var torsoBrush: Brush = Brush.verticalGradient(listOf(Color.White, Color.Black))
    private var headBrush: Brush = Brush.radialGradient(listOf(Color.White, Color.Black))
    private var auraBrush: Brush = Brush.radialGradient(listOf(Color.White, Color.Black))

    private fun ensureBrushes(s: Float) {
        if (abs(builtScale - s) < 0.01f) return
        builtScale = s
        val top = if (def.shirtless) def.skin else def.outfit
        torsoBrush = Brush.verticalGradient(
            listOf(
                lerp(top, Color.White, 0.22f),
                top,
                lerp(top, Color.Black, 0.42f)
            ),
            startY = -74f * s, endY = 8f * s
        )
        headBrush = Brush.radialGradient(
            listOf(
                lerp(def.skin, Color.White, 0.22f),
                def.skin,
                lerp(def.skin, Color(0xFF3A2418), 0.55f)
            ),
            center = Offset(-3f * s, -4f * s),
            radius = 17f * s
        )
        auraBrush = Brush.radialGradient(
            listOf(def.aura.copy(alpha = 0.30f), def.aura.copy(alpha = 0f)),
            center = Offset(0f, -70f * s),
            radius = 92f * s
        )
    }

    fun draw(scope: DrawScope, f: FighterState, time: Float, s: Float) {
        ensureBrushes(s)
        val sk = f.skel
        val flash = f.flash.coerceIn(0f, 1f)

        fun X(i: Int) = sk.jx[i] * s
        fun Y(i: Int) = sk.jy[i] * s
        fun P(i: Int) = Offset(X(i), Y(i))
        fun lit(c: Color) = if (flash > 0.01f) lerp(c, Color.White, flash * 0.82f) else c
        fun shade(c: Color) = lit(lerp(c, Color(0xFF05060C), 0.30f))

        val skin = lit(def.skin)
        val skinBack = shade(def.skin)
        val cloth = lit(def.outfit)
        val clothBack = shade(def.outfit)
        val trim = lit(def.trim)
        val glove = lit(def.glove)
        val hair = lit(def.hair)
        val boot = lit(if (def.equipmentId == "mountain_boots" || def.equipmentId?.startsWith("shoes_") == true) def.trim else Color(0xFF15151E))
        val bodyWidth = when (def.bodyType) {
            com.fistlegend.game.game.engine.BodyType.LEAN -> .86f
            com.fistlegend.game.game.engine.BodyType.HEAVY -> 1.18f
            com.fistlegend.game.game.engine.BodyType.BALANCED -> 1f
        }

        with (scope) {
            // ---- ground shadow
            val stanceW = abs(X(J.F_FOOT) - X(J.B_FOOT)).coerceAtLeast(30f * s)
            drawOval(
                Color(0x55000000),
                topLeft = Offset(-stanceW * 0.85f, -3f * s),
                size = Size(stanceW * 1.7f, 13f * s)
            )

            // ---- aura
            if (f.energy >= 55f) {
                val pulse = 0.55f + 0.45f * sin(time * 5.5f)
                drawCircle(auraBrush, radius = 96f * s, center = Offset(0f, -70f * s), alpha = 0.35f + 0.35f * pulse)
            }

            if (def.equipmentId == "dojo_banner" || def.equipmentId?.startsWith("back_accessory_") == true) {
                val cape = Path().apply {
                    moveTo(X(J.B_SHOULDER), Y(J.B_SHOULDER)); lineTo(X(J.B_SHOULDER) - 17f * s, Y(J.B_SHOULDER) + 42f * s)
                    lineTo(X(J.PELVIS) - 5f * s, Y(J.PELVIS)); lineTo(X(J.PELVIS) + 2f * s, Y(J.PELVIS) - 24f * s); close()
                }
                drawPath(cape, def.trim.copy(alpha = .76f))
            }

            // ---- back leg
            capsule(P(J.B_HIP), P(J.B_KNEE), 16f * s * bodyWidth, clothBack)
            capsule(P(J.B_KNEE), P(J.B_FOOT), 12.5f * s * bodyWidth, clothBack)
            foot(P(J.B_FOOT), s, shade(boot))

            // ---- back arm
            capsule(P(J.B_SHOULDER), P(J.B_ELBOW), 12f * s * bodyWidth, skinBack)
            capsule(P(J.B_ELBOW), P(J.B_HAND), 10f * s * bodyWidth, skinBack)
            fist(P(J.B_HAND), 7f * s * bodyWidth, shade(def.glove))

            // ---- torso
            val chest = P(J.CHEST)
            val pelvis = P(J.PELVIS)
            val shW = 14.5f * s * bodyWidth
            val hipW = 11f * s * bodyWidth
            val midY = (chest.y + pelvis.y) * 0.5f
            torso.reset()
            torso.moveTo(chest.x - shW, chest.y)
            torso.quadraticBezierTo(chest.x - shW * 1.18f, midY, pelvis.x - hipW, pelvis.y)
            torso.lineTo(pelvis.x + hipW, pelvis.y)
            torso.quadraticBezierTo(chest.x + shW * 1.18f, midY, chest.x + shW, chest.y)
            torso.close()

            drawPath(torso, Color(0xAA04050A), style = Stroke(width = 3.2f * s, join = StrokeJoin.Round))
            drawPath(torso, torsoBrush)

            // chest definition
            if (!def.shirtless) {
                drawPath(
                    torso,
                    lerp(trim, Color.White, 0.05f).copy(alpha = 0.30f),
                    style = Stroke(width = 1.6f * s)
                )
                // vest opening
                drawLine(
                    Color(0x33000000),
                    Offset(chest.x, chest.y + 3f * s),
                    Offset(pelvis.x, pelvis.y - 3f * s),
                    strokeWidth = 2f * s
                )
            } else {
                drawCircle(Color(0x22000000), 8f * s, Offset(chest.x - 5f * s, chest.y + 10f * s))
                drawCircle(Color(0x22000000), 8f * s, Offset(chest.x + 5f * s, chest.y + 10f * s))
                drawLine(
                    Color(0x22000000),
                    Offset(chest.x, chest.y + 6f * s),
                    Offset(chest.x, pelvis.y - 4f * s),
                    strokeWidth = 1.6f * s
                )
            }

            // belt / waist band
            drawLine(
                trim,
                Offset(pelvis.x - hipW, pelvis.y - 3f * s),
                Offset(pelvis.x + hipW, pelvis.y - 3f * s),
                strokeWidth = 5f * s,
                cap = StrokeCap.Round
            )
            drawCircle(trim, 2.6f * s, Offset(pelvis.x, pelvis.y - 3f * s))

            // ---- neck + head
            capsule(P(J.NECK), P(J.CHEST), 9.5f * s, skin)

            val head = P(J.HEAD)
            val hr = 13.5f * s * (if (def.bodyType == com.fistlegend.game.game.engine.BodyType.HEAVY) 1.05f else 1f)
            drawCircle(Color(0x99040509), hr + 1.6f * s, head)
            drawCircle(headBrush, hr, head)

            // jaw shadow
            drawArc(
                Color(0x22000000), startAngle = 20f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(head.x - hr, head.y - hr * 0.2f),
                size = Size(hr * 2f, hr * 1.6f),
                style = Stroke(width = 2f * s, cap = StrokeCap.Round)
            )

            // face
            val eyeY = head.y - 1.5f * s
            drawOval(
                Color(0xFF1A1A22),
                topLeft = Offset(head.x + 2.5f * s, eyeY - 2.2f * s),
                size = Size(4.4f * s, 4.4f * s)
            )
            drawCircle(Color(0xFFF5F5FA), 1.1f * s, Offset(head.x + 5.4f * s, eyeY - 0.6f * s))
            drawLine(
                Color(0xFF20202A),
                Offset(head.x + 1.5f * s, eyeY - 4.4f * s),
                Offset(head.x + 8f * s, eyeY - 3.4f * s),
                strokeWidth = 1.9f * s,
                cap = StrokeCap.Round
            )
            // nose + mouth
            drawLine(
                Color(0x331A120C),
                Offset(head.x + 9f * s, eyeY + 0.5f * s),
                Offset(head.x + 8f * s, eyeY + 4f * s),
                strokeWidth = 1.5f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                Color(0x552A1410),
                Offset(head.x + 4f * s, eyeY + 6.6f * s),
                Offset(head.x + 9.5f * s, eyeY + 6.2f * s),
                strokeWidth = 1.6f * s,
                cap = StrokeCap.Round
            )

            // ---- hair styles
            when (def.hairStyle) {
                1 -> { // topknot
                    drawArc(
                        hair, startAngle = 186f, sweepAngle = 168f, useCenter = true,
                        topLeft = Offset(head.x - hr * 1.06f, head.y - hr * 1.18f),
                        size = Size(hr * 2.12f, hr * 2.0f)
                    )
                    drawCircle(hair, 5.2f * s, Offset(head.x - 2f * s, head.y - hr * 1.12f))
                    drawLine(
                        trim,
                        Offset(head.x - 2f * s, head.y - hr * 0.55f),
                        Offset(head.x + hr * 0.95f, head.y - hr * 0.62f),
                        strokeWidth = 3.4f * s, cap = StrokeCap.Round
                    )
                    // ribbon
                    val wag = sin(time * 7f) * 4f * s
                    drawLine(
                        trim,
                        Offset(head.x - hr * 0.9f, head.y - hr * 0.6f),
                        Offset(head.x - hr * 1.9f, head.y - hr * 0.35f + wag),
                        strokeWidth = 3f * s, cap = StrokeCap.Round
                    )
                }
                2 -> { // short crop
                    drawArc(
                        hair, startAngle = 178f, sweepAngle = 184f, useCenter = true,
                        topLeft = Offset(head.x - hr * 1.02f, head.y - hr * 1.1f),
                        size = Size(hr * 2.04f, hr * 1.9f)
                    )
                }
                3 -> { // muay thai headband
                    drawArc(
                        hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(head.x - hr * 1.02f, head.y - hr * 1.12f),
                        size = Size(hr * 2.04f, hr * 1.86f)
                    )
                    drawLine(
                        trim,
                        Offset(head.x - hr * 0.98f, head.y - hr * 0.46f),
                        Offset(head.x + hr * 0.98f, head.y - hr * 0.54f),
                        strokeWidth = 3.6f * s, cap = StrokeCap.Round
                    )
                }
                else -> { // spiky
                    val spikes = Path()
                    spikes.moveTo(head.x - hr, head.y - hr * 0.35f)
                    var a = 200f
                    while (a < 345f) {
                        val rad = a * 0.017453292f
                        val rr = hr * (1.12f + 0.18f * sin(a * 0.35f))
                        spikes.lineTo(head.x + cos(rad) * rr, head.y + sin(rad) * rr)
                        a += 16f
                    }
                    spikes.lineTo(head.x + hr, head.y - hr * 0.3f)
                    spikes.close()
                    drawPath(spikes, hair)
                }
            }
            if (def.equipmentId?.startsWith("head_accessory_") == true) {
                drawLine(def.trim, Offset(head.x - hr * 0.86f, head.y - hr * 0.48f), Offset(head.x + hr * 0.86f, head.y - hr * 0.50f), strokeWidth = 4.2f * s, cap = StrokeCap.Round)
                drawCircle(def.trim, 2.2f * s, Offset(head.x + hr * 0.72f, head.y - hr * 0.52f))
            }

            // ---- front leg
            capsule(P(J.F_HIP), P(J.F_KNEE), 16f * s * bodyWidth, cloth)
            capsule(P(J.F_KNEE), P(J.F_FOOT), 12.5f * s * bodyWidth, cloth)
            foot(P(J.F_FOOT), s, boot)

            // ---- front arm
            capsule(P(J.F_SHOULDER), P(J.F_ELBOW), 12f * s * bodyWidth, skin)
            capsule(P(J.F_ELBOW), P(J.F_HAND), 10f * s * bodyWidth, skin)
            fist(P(J.F_HAND), 7.2f * s * bodyWidth, glove)

            // Equipped training props are stylized and use soft edges, without graphic impact detail.
            val weaponHand = P(J.F_HAND)
            when (def.weaponId ?: def.equipmentId) {
                "practice_staff", "short_staff" -> {
                    val length = if (def.equipmentId == "short_staff") 30f else 55f
                    drawLine(Color(0xFF25170F), Offset(weaponHand.x - 5f * s, weaponHand.y + 13f * s), Offset(weaponHand.x + length * s, weaponHand.y - 48f * s), strokeWidth = 9f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFFB97842), Offset(weaponHand.x - 5f * s, weaponHand.y + 13f * s), Offset(weaponHand.x + length * s, weaponHand.y - 48f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
                }
                "tonfa_pair" -> {
                    drawLine(Color(0xFFB97842), weaponHand, Offset(weaponHand.x + 32f * s, weaponHand.y - 7f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFFD8A064), Offset(weaponHand.x + 12f * s, weaponHand.y - 15f * s), Offset(weaponHand.x + 12f * s, weaponHand.y + 15f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
                }
                "nunchaku" -> {
                    val end = Offset(weaponHand.x + 19f * s, weaponHand.y + 24f * s + sin(time * 12f) * 5f * s)
                    drawLine(Color(0xFFB97842), weaponHand, end, strokeWidth = 3f * s)
                    drawLine(Color(0xFFD8A064), end, Offset(end.x + 24f * s, end.y - 16f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
                }
                "training_blade" -> {
                    drawLine(Color(0xFF65452C), weaponHand, Offset(weaponHand.x + 14f * s, weaponHand.y + 11f * s), strokeWidth = 8f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFFCCD7D8), Offset(weaponHand.x + 10f * s, weaponHand.y + 8f * s), Offset(weaponHand.x + 43f * s, weaponHand.y - 30f * s), strokeWidth = 8f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFF85969A), Offset(weaponHand.x + 10f * s, weaponHand.y + 8f * s), Offset(weaponHand.x + 43f * s, weaponHand.y - 30f * s), strokeWidth = 2f * s)
                }
            }

            if (def.equipmentId == "night_hood") {
                drawArc(Color(0xFF252538), startAngle = 178f, sweepAngle = 185f, useCenter = true, topLeft = Offset(head.x - hr * 1.3f, head.y - hr * 1.3f), size = Size(hr * 2.6f, hr * 2.3f))
            }

            // ---- special charge
            if (f.action == Action.SPECIAL) {
                val p = f.phase
                if (p in 0.25f..0.72f) {
                    val hand = P(J.F_HAND)
                    val r = (11f + 8f * sin(time * 34f)) * s
                    drawCircle(def.aura.copy(alpha = 0.42f), r * 1.5f, hand)
                    drawCircle(def.aura.copy(alpha = 0.72f), r, hand)
                    drawCircle(Color(0xCCFFFFFF), r * 0.42f, hand)
                }
            }
        }
    }
}

// =====================================================================
//  RENDERER (owns the baked background + particle pool + HUD state)
// =====================================================================

class ArenaRenderer(p1Def: FighterDef, p2Def: FighterDef, private val arenaId: String = "dojo") {

    private var bg: ImageBitmap? = null
    private var bgW = 0
    private var bgH = 0

    private val particles = ParticleSystem(190)
    private val painter1 = FighterPainter(p1Def)
    private val painter2 = FighterPainter(p2Def)

    private var ghost1 = -1f
    private var ghost2 = -1f
    private var emberTimer = 0f
    private var scrim: Brush? = null
    private var scrimH = -1f
    private var lastTime = -1f

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    private fun ensureBackground(scope: DrawScope, w: Int, h: Int): ImageBitmap {
        val cur = bg
        if (cur != null && bgW == w && bgH == h) return cur
        val bmp = ImageBitmap(w, h)
        val cds = CanvasDrawScope()
        cds.draw(scope, scope.layoutDirection, Canvas(bmp), Size(w.toFloat(), h.toFloat())) {
            drawArenaStatic(w.toFloat(), h.toFloat())
        }
        bg = bmp
        bgW = w
        bgH = h
        return bmp
    }

    fun draw(scope: DrawScope, engine: GameEngine, time: Float) {
        val w = scope.size.width
        val h = scope.size.height
        if (w < 2f || h < 2f) return
        val dt = if (lastTime < 0f) 0.016f else (time - lastTime).coerceIn(0f, 0.05f)
        lastTime = time
        val sx = w / Arena.WIDTH
        val sy = h / Arena.HEIGHT
        val bgImage = ensureBackground(scope, w.toInt(), h.toInt())

        // ---- particles
        particles.update(dt)
        emberTimer -= dt
        if (emberTimer <= 0f) {
            emberTimer = 0.14f
            particles.ember(w, h)
        }
        val ev = engine.events
        for (i in ev.indices) {
            val e = ev[i]
            val ex = e.x * sx
            val ey = e.y * sy
            when (e.kind) {
                4 -> particles.dust(ex, ey)
                5 -> particles.ko(ex, ey)
                else -> particles.impact(ex, ey, e.power, e.kind)
            }
        }
        ev.clear()

        // ---- ghost (damage trail) bars
        if (ghost1 < 0f) ghost1 = engine.p1.hp.toFloat()
        if (ghost2 < 0f) ghost2 = engine.p2.hp.toFloat()
        ghost1 = if (ghost1 > engine.p1.hp) (ghost1 - dt * 60f).coerceAtLeast(engine.p1.hp.toFloat()) else engine.p1.hp.toFloat()
        ghost2 = if (ghost2 > engine.p2.hp) (ghost2 - dt * 60f).coerceAtLeast(engine.p2.hp.toFloat()) else engine.p2.hp.toFloat()

        val shake = engine.shake * engine.shakeScale.coerceIn(0f, 1f)
        val shx = if (shake > 0.1f) sin(time * 68f) * shake else 0f
        val shy = if (shake > 0.1f) cos(time * 79f) * shake * 0.55f else 0f

        scope.withTransform({ translate(shx, shy) }) {
            drawImage(bgImage)
            drawArenaAmbience(arenaId, time, w, h)

            // pulsing lantern bloom
            val bloom = 0.5f + 0.5f * sin(time * 1.7f)
            drawCircle(Color(0x18FF7A2A), 90f * sx * (0.85f + bloom * 0.25f), Offset(w * 0.20f, h * 0.30f))
            drawCircle(Color(0x12FF7A2A), 70f * sx * (0.85f + (1f - bloom) * 0.25f), Offset(w * 0.80f, h * 0.26f))

            // drifting fog
            val fogX = ((time * 26f) % (w + 400f)) - 200f
            drawOval(
                Color(0x0E9A86C8),
                topLeft = Offset(fogX, h * 0.60f),
                size = Size(w * 0.55f, h * 0.10f)
            )
            drawOval(
                Color(0x0A9A86C8),
                topLeft = Offset(w - fogX * 0.7f - w * 0.3f, h * 0.63f),
                size = Size(w * 0.45f, h * 0.08f)
            )

            particles.drawBack(this)

            val p1 = engine.p1
            val p2 = engine.p2
            if (p1.y <= p2.y) {
                drawFighter(this, painter1, p1, time, sx, sy)
                drawFighter(this, painter2, p2, time, sx, sy)
            } else {
                drawFighter(this, painter2, p2, time, sx, sy)
                drawFighter(this, painter1, p1, time, sx, sy)
            }

            particles.drawFront(this)
        }

        scope.drawHud(engine, sx, sy)
    }

    private fun drawFighter(scope: DrawScope, painter: FighterPainter, f: FighterState, time: Float, sx: Float, sy: Float) {
        val s = min(sx, sy) * 1.55f
        val px = f.x * sx
        val py = f.y * sy
        val koT = if (f.action == Action.KO) (f.actionTime / 1.1f).coerceIn(0f, 1f) else 0f
        val ease = koT * koT * (3f - 2f * koT)

        scope.withTransform({
            translate(px, py)
            scale(f.facing.toFloat(), 1f, pivot = Offset.Zero)
            if (ease > 0f) rotate(-76f * ease, pivot = Offset.Zero)
        }) {
            painter.draw(this, f, time, s)
        }
    }

    // ---------------------------------------------------------------- HUD

    private fun DrawScope.text(
        str: String, x: Float, y: Float, sizePx: Float, color: Color,
        align: Int, bold: Boolean, shadow: Boolean = true
    ) {
        val c = drawContext.canvas.nativeCanvas
        paint.textSize = sizePx
        paint.color = color.toArgb()
        paint.textAlign = when (align) {
            1 -> android.graphics.Paint.Align.CENTER
            2 -> android.graphics.Paint.Align.RIGHT
            else -> android.graphics.Paint.Align.LEFT
        }
        paint.isFakeBoldText = bold
        paint.clearShadowLayer()
        if (shadow) paint.setShadowLayer(sizePx * 0.22f, 0f, 0f, android.graphics.Color.argb(210, 0, 0, 0))
        c.drawText(str, x, y, paint)
    }

    private fun DrawScope.hpBar(
        x: Float, y: Float, width: Float, height: Float,
        hp: Int, ghost: Float, maxHp: Int, accent: Color, mirror: Boolean
    ) {
        val r = CornerRadius(height * 0.42f)
        // plate
        drawRoundRect(Color(0xCC05060C), topLeft = Offset(x - 2f, y - 2f), size = Size(width + 4f, height + 4f), cornerRadius = r)
        drawRoundRect(Color(0xFF14141F), topLeft = Offset(x, y), size = Size(width, height), cornerRadius = r)

        val frac = (hp.toFloat() / maxHp).coerceIn(0f, 1f)
        val gfrac = (ghost / maxHp).coerceIn(0f, 1f)

        fun fillRect(f: Float, c: Color) {
            val fw = (width * f).coerceAtLeast(0f)
            if (fw <= 0.5f) return
            val fx = if (mirror) x + width - fw else x
            drawRoundRect(c, topLeft = Offset(fx, y), size = Size(fw, height), cornerRadius = r)
        }

        // ghost trail
        fillRect(gfrac, Color(0x88FF5252))

        // main gradient
        val c1 = when {
            frac > 0.5f -> Color(0xFF6BF0A6)
            frac > 0.25f -> Color(0xFFFFD24B)
            else -> Color(0xFFFF5A5A)
        }
        val c2 = when {
            frac > 0.5f -> Color(0xFF1FA35C)
            frac > 0.25f -> Color(0xFFE08A18)
            else -> Color(0xFFC0272D)
        }
        val fw = (width * frac).coerceAtLeast(0f)
        if (fw > 0.5f) {
            val fx = if (mirror) x + width - fw else x
            drawRoundRect(
                Brush.horizontalGradient(listOf(c1, c2), startX = fx, endX = fx + fw),
                topLeft = Offset(fx, y),
                size = Size(fw, height),
                cornerRadius = r
            )
            // gloss
            drawRoundRect(
                Color(0x33FFFFFF),
                topLeft = Offset(fx + 2f, y + 2f),
                size = Size((fw - 4f).coerceAtLeast(0f), height * 0.32f),
                cornerRadius = CornerRadius(height * 0.2f)
            )
        }

        // segment ticks
        for (i in 1 until 10) {
            val tx = x + width * i / 10f
            drawLine(Color(0x33000000), Offset(tx, y + 2f), Offset(tx, y + height - 2f), strokeWidth = 1.2f)
        }

        // frame
        drawRoundRect(
            accent.copy(alpha = 0.85f),
            topLeft = Offset(x, y), size = Size(width, height),
            cornerRadius = r, style = Stroke(width = 1.6f)
        )
    }

    private fun DrawScope.energyBar(x: Float, y: Float, width: Float, energy: Float, accent: Color, mirror: Boolean) {
        val h = 7f
        val r = CornerRadius(h * 0.5f)
        drawRoundRect(Color(0xBB05060C), topLeft = Offset(x, y), size = Size(width, h), cornerRadius = r)
        val frac = (energy / 100f).coerceIn(0f, 1f)
        val fw = width * frac
        if (fw > 0.5f) {
            val fx = if (mirror) x + width - fw else x
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF4FC3F7), accent), startX = fx, endX = fx + fw),
                topLeft = Offset(fx, y), size = Size(fw, h), cornerRadius = r
            )
        }
        if (energy >= 55f) {
            drawRoundRect(
                Color(0xAAFFFFFF),
                topLeft = Offset(x, y), size = Size(width, h),
                cornerRadius = r, style = Stroke(width = 1f)
            )
        }
    }

    private fun DrawScope.drawHud(engine: GameEngine, sx: Float, sy: Float) {
        val w = size.width
        val h = size.height
        val pad = 24f * sx
        val barW = w * 0.33f
        val barH = 15f * sy
        val top = 30f * sy

        // readability scrim
        if (scrimH != h || scrim == null) {
            scrim = Brush.verticalGradient(
                0f to Color(0xCC000000), 0.6f to Color(0x55000000), 1f to Color(0x00000000),
                startY = 0f, endY = h * 0.24f
            )
            scrimH = h
        }
        scrim?.let {
            drawRect(it, topLeft = Offset(0f, 0f), size = Size(w, h * 0.24f))
        }

        // names
        text(engine.p1.def.name.uppercase(), pad, top - 8f * sy, 13f * sy, Color(0xFFE8E8F2), align = 0, bold = true)
        text(engine.p2.def.name.uppercase(), w - pad, top - 8f * sy, 13f * sy, Color(0xFFE8E8F2), align = 2, bold = true)

        hpBar(pad, top, barW, barH, engine.p1.hp, ghost1, engine.p1.maxHp, engine.p1.def.trim, false)
        hpBar(w - pad - barW, top, barW, barH, engine.p2.hp, ghost2, engine.p2.maxHp, engine.p2.def.trim, true)

        for (pip in 0..1) {
            drawCircle(if (engine.p1RoundWins > pip) engine.p1.def.trim else Color(0x55444455), 4f * sy, Offset(pad + 8f * sx + pip * 12f * sx, top + barH + 24f * sy))
            drawCircle(if (engine.p2RoundWins > pip) engine.p2.def.trim else Color(0x55444455), 4f * sy, Offset(w - pad - 8f * sx - pip * 12f * sx, top + barH + 24f * sy))
        }

        energyBar(pad, top + barH + 6f * sy, barW * 0.62f, engine.p1.energy, engine.p1.def.aura, false)
        energyBar(w - pad - barW * 0.62f, top + barH + 6f * sy, barW * 0.62f, engine.p2.energy, engine.p2.def.aura, true)

        // timer
        val cx = w * 0.5f
        val cy = top + barH * 0.5f
        val rr = 25f * sy
        drawCircle(Color(0xE005060C), rr, Offset(cx, cy))
        drawCircle(Color(0x22FFFFFF), rr, Offset(cx, cy), style = Stroke(width = 1.4f))
        val tfrac = (engine.roundTime / 99f).coerceIn(0f, 1f)
        drawArc(
            if (engine.roundTime < 15f) Color(0xFFFF5A5A) else Color(0xFFFFC24B),
            startAngle = -90f, sweepAngle = 360f * tfrac, useCenter = false,
            topLeft = Offset(cx - rr + 2f, cy - rr + 2f),
            size = Size((rr - 2f) * 2f, (rr - 2f) * 2f),
            style = Stroke(width = 3f * sy, cap = StrokeCap.Round)
        )
        text(
            engine.roundTime.toInt().coerceAtLeast(0).toString(),
            cx, cy + 8f * sy, 22f * sy, Color.White, align = 1, bold = true
        )
        text("ROUND ${engine.roundNumber}", cx, cy + rr + 16f * sy, 8f * sy, Color(0xFFD5D5E2), align = 1, bold = true)

        // combo
        if (engine.comboCount >= 2 && engine.comboTime > 0f) {
            val left = engine.comboOwner == 1
            val bx = if (left) pad + barW * 0.5f else w - pad - barW * 0.5f
            val alpha = (engine.comboTime / 1.8f).coerceIn(0f, 1f)
            text(
                "${engine.comboCount} HIT COMBO",
                bx, top + barH + 46f * sy, 17f * sy,
                Color(0xFFFFC24B).copy(alpha = 0.35f + 0.65f * alpha),
                align = 1, bold = true
            )
        }

        // center message
        if (engine.messageTimer > 0f && engine.message.isNotEmpty()) {
            val a = (engine.messageTimer.coerceAtMost(1f)).coerceIn(0f, 1f)
            val size = if (engine.over) 46f * sy else 40f * sy
            text(
                engine.message, w * 0.5f, h * 0.30f, size,
                Color(0xFFFFD24B).copy(alpha = 0.25f + 0.75f * a),
                align = 1, bold = true
            )
        }

        // round tag (below the timer ring)
        text(
            "ROUND 1", w * 0.5f, h * 0.155f, 9f * sy,
            Color(0x77FFFFFF), align = 1, bold = false, shadow = false
        )
    }
}

/** Low-cost procedural foreground accents distinguish the six original arena scenes. */
private fun DrawScope.drawArenaAmbience(arenaId: String, time: Float, w: Float, h: Float) {
    val tint = when (arenaId) {
        "rooftop" -> Color(0x183AB6D9)
        "bamboo" -> Color(0x1831A65D)
        "harbor" -> Color(0x183B8EBA)
        "mountain" -> Color(0x188B9ECA)
        "neon" -> Color(0x183A13A8)
        else -> Color.Transparent
    }
    if (tint != Color.Transparent) drawRect(tint, size = Size(w, h))
    when (arenaId) {
        "rooftop" -> {
            val phase = (time * 87f) % h
            for (i in 0..36) {
                val x = (i * 73f + time * 25f) % w
                val y = (i * 41f + phase) % (h * .64f)
                drawLine(Color(0x6685CFE8), Offset(x, y), Offset(x - 6f, y + 19f), strokeWidth = 1.2f)
            }
            drawRect(Color(0x223B7D9B), topLeft = Offset(0f, h * .56f), size = Size(w, h * .04f))
        }
        "bamboo" -> {
            for (i in 0..15) {
                val x = i * w / 15f
                val sway = sin(time * .7f + i) * w * .008f
                drawLine(Color(0xAA173F2D), Offset(x, h * .17f), Offset(x + sway, h * .66f), strokeWidth = w * .009f)
                drawLine(Color(0xAA55A86B), Offset(x + 4f, h * .22f), Offset(x + sway + 4f, h * .64f), strokeWidth = 1.5f)
                drawOval(Color(0xAA73BC6F), topLeft = Offset(x + sway - 22f, h * (.30f + (i % 3) * .06f)), size = Size(29f, 8f))
            }
        }
        "harbor" -> {
            val horizon = h * .61f
            drawRect(Color(0x5533587C), topLeft = Offset(0f, horizon), size = Size(w, h * .06f))
            for (i in 0..5) {
                val x = i * w / 5f
                drawLine(Color(0xAA171B28), Offset(x, horizon - h * .09f), Offset(x, horizon + h * .04f), strokeWidth = 4f)
                drawCircle(Color(0x55FFC46A), 6f, Offset(x + 8f, horizon - h * .055f))
            }
            drawRect(Color(0x553B2830), topLeft = Offset(w * .15f, h * .57f), size = Size(w * .27f, h * .05f))
        }
        "mountain" -> {
            val drift = ((time * 12f) % (w * .5f)) - w * .25f
            drawOval(Color(0x306FA5BF), topLeft = Offset(drift, h * .50f), size = Size(w * .62f, h * .09f))
            drawOval(Color(0x286FA5BF), topLeft = Offset(w - drift - w * .42f, h * .55f), size = Size(w * .5f, h * .08f))
            for (i in 0..8) drawCircle(Color(0x66FFD8A0), 2f + i % 3, Offset((i * 131f + time * 18f) % w, (i * 73f + time * 24f) % (h * .57f)))
        }
        "neon" -> {
            for (i in 0..28) {
                val x = i * w / 28f
                val headY = h * (.46f + (i % 3) * .025f)
                val c = if (i % 2 == 0) Color(0xCC8E49D8) else Color(0xCC3E8BC6)
                drawCircle(c, w * .006f, Offset(x, headY))
                drawRect(c.copy(alpha = .56f), topLeft = Offset(x - w * .004f, headY + w * .006f), size = Size(w * .008f, h * .09f))
            }
            drawLine(Color(0xAA43D7F2), Offset(0f, h * .57f), Offset(w, h * .57f), strokeWidth = 3f)
            drawLine(Color(0xAAEF48BA), Offset(0f, h * .61f), Offset(w, h * .61f), strokeWidth = 2f)
        }
    }
}
