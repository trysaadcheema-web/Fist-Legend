package com.fistlegend.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.sin

fun DrawScope.drawArena(shake: Float, t: Float) {
    val sx = if (shake > 0f) sin(t * 60f) * shake else 0f
    val sy = if (shake > 0f) sin(t * 75f) * shake * 0.4f else 0f
    withTransform({ translate(sx, sy) }) {
        // sky
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0B1024), Color(0xFF1A2340), Color(0xFF3A1C2A))
            ),
            size = Size(size.width, size.height)
        )
        // moon/glow
        drawCircle(Color(0x33FFCC88), radius = 140f, center = Offset(size.width * 0.78f, size.height * 0.22f))
        drawCircle(Color(0x55FFE0A0), radius = 60f, center = Offset(size.width * 0.78f, size.height * 0.22f))

        // far buildings silhouette
        val bw = size.width
        val bh = size.height
        drawRect(Color(0xFF141828), topLeft = Offset(0f, bh * 0.35f), size = Size(bw, bh * 0.25f))
        for (i in 0..12) {
            val x = i * bw / 12f
            val h = 60f + (i % 4) * 35f
            drawRect(Color(0xFF0F1422), topLeft = Offset(x, bh * 0.6f - h), size = Size(bw / 14f, h))
            // windows
            for (wy in 0..3) {
                for (wx in 0..1) {
                    val lit = (i + wy + wx) % 3 != 0
                    drawRect(
                        if (lit) Color(0x33FFD36A) else Color(0x22111111),
                        topLeft = Offset(x + 8f + wx * 18f, bh * 0.6f - h + 10f + wy * 18f),
                        size = Size(8f, 10f)
                    )
                }
            }
        }

        // ground
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF2B2A30), Color(0xFF1A191D)),
                startY = bh * 0.62f,
                endY = bh
            ),
            topLeft = Offset(0f, bh * 0.62f),
            size = Size(bw, bh * 0.38f)
        )
        // floor line
        drawLine(Color(0xFF6D4C2F), Offset(0f, bh * 0.62f), Offset(bw, bh * 0.62f), strokeWidth = 4f)
        // perspective lines
        for (i in -2..14) {
            drawLine(Color(0x18FFFFFF), Offset(i * bw / 10f, bh * 0.62f), Offset(bw / 2f + (i - 5) * 30f, bh), strokeWidth = 1f)
        }

        // arena banner
        drawRect(Color(0xAA1A0E0A), topLeft = Offset(bw * 0.35f, bh * 0.08f), size = Size(bw * 0.3f, bh * 0.08f))
        drawRect(Color(0xFFFFB300), topLeft = Offset(bw * 0.35f, bh * 0.08f), size = Size(bw * 0.3f, bh * 0.08f), style = Stroke(2f))
    }
}

fun DrawScope.drawFighter(f: FighterState, t: Float, scaleX: Float, scaleY: Float, ox: Float, oy: Float) {
    val x = ox + f.x * scaleX
    val y = oy + f.y * scaleY
    val flip = f.facing
    val bob = if (f.action == Action.IDLE) sin(t * 6f) * 3f else if (f.action == Action.WALK) sin(t * 14f) * 4f else 0f
    val s = minOf(scaleX, scaleY)

    val bodyColor = f.def.color
    val accent = f.def.accent
    val skin = Color(0xFFEBC8A0)
    val pants = Color(0xFF2C2C34)

    val hitFlash = f.action == Action.HIT && (t * 30f).toInt() % 2 == 0
    val ko = f.action == Action.KO
    val win = f.action == Action.WIN

    withTransform({
        translate(x, y + bob)
        scale(flip.toFloat(), 1f, pivot = Offset.Zero)
        if (ko) rotate(-70f, pivot = Offset(0f, -10f * s))
    }) {
        val u = s
        // shadow
        drawOval(Color(0x66000000), topLeft = Offset(-35f * u, 18f * u), size = Size(70f * u, 14f * u))

        // legs
        val legSpread = when (f.action) {
            Action.WALK -> sin(t * 14f) * 14f
            Action.KICK -> 10f
            else -> 6f
        }
        // back leg
        drawRoundRect(pants, topLeft = Offset(-18f * u - legSpread * u * 0.2f, -10f * u), size = Size(14f * u, 48f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
        drawRoundRect(Color(0xFF1A1A1E), topLeft = Offset(-20f * u - legSpread * u * 0.2f, 32f * u), size = Size(18f * u, 10f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u))
        // front leg / kick
        if (f.action == Action.KICK && f.actionTime > 0.05f) {
            // extended kick leg
            drawRoundRect(pants, topLeft = Offset(0f * u, -18f * u), size = Size(58f * u, 14f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
            drawRoundRect(Color(0xFF1A1A1E), topLeft = Offset(52f * u, -20f * u), size = Size(16f * u, 18f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u))
        } else {
            drawRoundRect(pants, topLeft = Offset(4f * u + legSpread * u * 0.2f, -10f * u), size = Size(14f * u, 48f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
            drawRoundRect(Color(0xFF1A1A1E), topLeft = Offset(2f * u + legSpread * u * 0.2f, 32f * u), size = Size(18f * u, 10f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u))
        }

        // torso
        val torsoColor = if (hitFlash) Color.White else bodyColor
        drawRoundRect(torsoColor, topLeft = Offset(-22f * u, -78f * u), size = Size(44f * u, 54f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f * u))
        // belt / accent
        drawRect(accent, topLeft = Offset(-22f * u, -34f * u), size = Size(44f * u, 8f * u))
        // chest highlight
        drawRoundRect(accent.copy(alpha = 0.25f), topLeft = Offset(-14f * u, -72f * u), size = Size(28f * u, 20f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))

        // arms
        val punchExt = (f.action == Action.PUNCH && f.actionTime > 0.05f)
        val specialExt = (f.action == Action.SPECIAL && f.actionTime > 0.05f)
        val blockPose = f.action == Action.BLOCK
        val winPose = win

        // back arm
        if (blockPose) {
            drawRoundRect(skin, topLeft = Offset(-30f * u, -74f * u), size = Size(14f * u, 36f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
        } else {
            drawRoundRect(skin, topLeft = Offset(-34f * u, -62f * u), size = Size(14f * u, 36f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
        }

        // front arm
        when {
            punchExt -> {
                drawRoundRect(skin, topLeft = Offset(10f * u, -68f * u), size = Size(52f * u, 14f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
                // fist
                drawCircle(accent, radius = 8f * u, center = Offset(64f * u, -61f * u))
            }
            specialExt -> {
                // both arms forward energy
                drawRoundRect(skin, topLeft = Offset(10f * u, -72f * u), size = Size(56f * u, 14f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
                drawRoundRect(skin, topLeft = Offset(10f * u, -54f * u), size = Size(50f * u, 14f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
                drawCircle(accent.copy(alpha = 0.7f), radius = 16f * u, center = Offset(72f * u, -58f * u))
                drawCircle(Color.White.copy(alpha = 0.5f), radius = 8f * u, center = Offset(72f * u, -58f * u))
            }
            blockPose -> {
                drawRoundRect(skin, topLeft = Offset(8f * u, -78f * u), size = Size(14f * u, 34f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
                drawRoundRect(skin, topLeft = Offset(4f * u, -82f * u), size = Size(22f * u, 14f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
            }
            winPose -> {
                drawRoundRect(skin, topLeft = Offset(8f * u, -104f * u), size = Size(14f * u, 38f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
                drawCircle(accent, radius = 7f * u, center = Offset(15f * u, -108f * u))
            }
            else -> {
                drawRoundRect(skin, topLeft = Offset(18f * u, -62f * u), size = Size(14f * u, 36f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * u))
                drawCircle(skin, radius = 7f * u, center = Offset(25f * u, -24f * u))
            }
        }

        // head
        val headY = -98f * u
        drawCircle(skin, radius = 18f * u, center = Offset(0f, headY))
        // hair
        drawArc(accent, startAngle = 200f, sweepAngle = 140f, useCenter = true,
            topLeft = Offset(-20f * u, headY - 22f * u), size = Size(40f * u, 30f * u))
        // headband
        drawRect(accent, topLeft = Offset(-19f * u, headY - 6f * u), size = Size(38f * u, 5f * u))
        val tailWag = sin(t * 8f) * 4f
        drawRoundRect(accent, topLeft = Offset(-32f * u, headY - 4f * u + tailWag * u), size = Size(14f * u, 4f * u), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u))
        // eye
        drawCircle(Color(0xFF222222), radius = 2.5f * u, center = Offset(7f * u, headY - 2f * u))
        // brow
        drawLine(Color(0xFF333333), Offset(2f * u, headY - 9f * u), Offset(12f * u, headY - 10f * u), strokeWidth = 2f * u)

        // name tag small
    }
}

fun DrawScope.drawHud(p1: FighterState, p2: FighterState, roundTime: Float, msg: String, msgTimer: Float, scaleX: Float, scaleY: Float) {
    val w = size.width
    val pad = 18f * scaleX
    val barW = w * 0.36f
    val barH = 22f * scaleY
    val top = 18f * scaleY

    fun hpBar(x: Float, y: Float, width: Float, hp: Int, maxHp: Int, color: Color, rightToLeft: Boolean) {
        drawRoundRect(Color(0xAA000000), topLeft = Offset(x, y), size = Size(width, barH), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f))
        val frac = (hp.toFloat() / maxHp).coerceIn(0f, 1f)
        val fill = width * frac
        val fx = if (rightToLeft) x + width - fill else x
        val c = when {
            frac > 0.5f -> Color(0xFF43D17A)
            frac > 0.25f -> Color(0xFFFFC107)
            else -> Color(0xFFE53935)
        }
        drawRoundRect(c, topLeft = Offset(fx + 2f, y + 2f), size = Size((fill - 4f).coerceAtLeast(0f), barH - 4f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f))
        drawRoundRect(color, topLeft = Offset(x, y), size = Size(width, barH), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f), style = Stroke(2f))
    }

    fun energyBar(x: Float, y: Float, width: Float, energy: Float, rightToLeft: Boolean) {
        val h = 8f * scaleY
        drawRoundRect(Color(0xAA000000), topLeft = Offset(x, y), size = Size(width, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f))
        val frac = (energy / 100f).coerceIn(0f, 1f)
        val fill = width * frac
        val fx = if (rightToLeft) x + width - fill else x
        drawRoundRect(Color(0xFF42A5F5), topLeft = Offset(fx, y), size = Size(fill, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f))
    }

    // P1
    hpBar(pad, top, barW, p1.hp, p1.maxHp, p1.def.accent, false)
    energyBar(pad, top + barH + 6f, barW * 0.7f, p1.energy, false)
    // P2
    hpBar(w - pad - barW, top, barW, p2.hp, p2.maxHp, p2.def.accent, true)
    energyBar(w - pad - barW * 0.7f, top + barH + 6f, barW * 0.7f, p2.energy, true)

    // timer
    val t = roundTime.toInt().coerceAtLeast(0).toString()
    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 42f * scaleY
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            setShadowLayer(8f, 0f, 0f, android.graphics.Color.argb(180, 0, 0, 0))
        }
        drawText(t, w / 2f, top + 34f * scaleY, paint)

        val namePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 18f * scaleY
            isFakeBoldText = true
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
        }
        namePaint.textAlign = android.graphics.Paint.Align.LEFT
        drawText(p1.def.name, pad + 6f, top - 4f * scaleY + 2f, namePaint)
        namePaint.textAlign = android.graphics.Paint.Align.RIGHT
        drawText(p2.def.name, w - pad - 6f, top - 4f * scaleY + 2f, namePaint)
    }

    // message
    if (msgTimer > 0f && msg.isNotEmpty()) {
        drawContext.canvas.nativeCanvas.apply {
            val p = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#FFFFD54F")
                textSize = 54f * scaleY
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
                setShadowLayer(12f, 0f, 0f, android.graphics.Color.argb(220, 0, 0, 0))
            }
            drawText(msg, w / 2f, size.height * 0.28f, p)
        }
    }
}
