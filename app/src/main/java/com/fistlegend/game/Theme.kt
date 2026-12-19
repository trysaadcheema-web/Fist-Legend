package com.fistlegend.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens for the whole app. */
object FL {
    val Ink = Color(0xFF06060B)
    val Ink2 = Color(0xFF0B0B14)
    val Panel = Color(0xFF101018)
    val Panel2 = Color(0xFF17171F)
    val Line = Color(0xFF262636)
    val LineSoft = Color(0xFF1B1B28)

    val Ember = Color(0xFFFF6A1A)
    val Gold = Color(0xFFFFC24B)
    val Blood = Color(0xFFE23A3A)
    val Jade = Color(0xFF2ED47A)
    val Ice = Color(0xFF4FC3F7)

    val Text = Color(0xFFF3F3FA)
    val Dim = Color(0xFF9A9AB0)
    val Dim2 = Color(0xFF6C6C84)
}

@Composable
fun FlBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val inf = rememberInfiniteTransition(label = "backdrop")
    val pulse by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(modifier.fillMaxSize().background(FL.Ink)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF06060B), Color(0xFF120A18), Color(0xFF06060B)),
                    startY = 0f, endY = h
                )
            )
            // ember bloom
            val cy = h * (0.28f + 0.12f * pulse)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x33FF6A1A), Color(0x00FF6A1A)),
                    center = Offset(w * 0.80f, cy),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.80f, cy)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x1A4FC3F7), Color(0x004FC3F7)),
                    center = Offset(w * 0.12f, h * 0.75f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(w * 0.12f, h * 0.75f)
            )
            // faint grid
            val step = w / 22f
            var x = 0f
            while (x < w) {
                drawLine(Color(0x08FFFFFF), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(Color(0x06FFFFFF), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }
            // vignette
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0x00000000), Color(0xB0000000)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.78f
                )
            )
        }
        content()
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = FL.Gold,
    enabled: Boolean = true,
    subtitle: String? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.10f))
                ) else Brush.horizontalGradient(listOf(FL.Panel, FL.Panel))
            )
            .border(1.5.dp, if (enabled) accent.copy(alpha = 0.85f) else FL.Line, shape)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(
                    text,
                    color = if (enabled) FL.Text else FL.Dim2,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                if (subtitle != null) {
                    Text(subtitle, color = FL.Dim, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(
                "›",
                color = if (enabled) accent else FL.Dim2,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(Color(0x22FFFFFF))
            .border(1.dp, Color(0x33FFFFFF), shape)
            .clickable { onClick() }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = FL.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
    }
}

@Composable
fun CardSurface(
    modifier: Modifier = Modifier,
    accent: Color = FL.Line,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val base = modifier
        .clip(shape)
        .background(
            Brush.verticalGradient(listOf(Color(0xFF15151F), Color(0xFF0D0D14)))
        )
        .border(1.dp, accent.copy(alpha = 0.45f), shape)
    val handler = onClick
    val finalModifier = if (handler != null) base.clickable { handler() } else base
    Column(modifier = finalModifier.padding(16.dp), content = content)
}

@Composable
fun ScreenTitle(title: String, kicker: String? = null) {
    Column {
        if (kicker != null) {
            Text(
                kicker.uppercase(),
                color = FL.Ember,
                fontSize = 10.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            title,
            style = TextStyle(
                color = FL.Text,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                shadow = Shadow(FL.Ember.copy(alpha = 0.55f), blurRadius = 22f)
            )
        )
    }
}

@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(text.uppercase(), color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
fun StatLine(label: String, frac: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = FL.Dim, fontSize = 11.sp)
            Text("${(frac.coerceIn(0f, 1f) * 100).toInt()}", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(FL.LineSoft)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(frac.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color)))
            )
        }
    }
}

@Composable
fun CenteredText(text: String, color: Color = FL.Dim, size: Int = 12) {
    Text(text, color = color, fontSize = size.sp, textAlign = TextAlign.Center)
}
