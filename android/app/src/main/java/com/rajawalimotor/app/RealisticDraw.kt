package com.rajawalimotor.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/** Shared palette, shading and easing helpers that give the billboard art a more physical look. */
internal object Pal {
    val Red = Color(0xFFEE0015)
    val RedLight = Color(0xFFFF4A5C)
    val RedDark = Color(0xFF8A000F)
    val Blue = Color(0xFF0050A8)
    val BlueLight = Color(0xFF3C8DEB)
    val Amber = Color(0xFFF59E0B)
    val AmberLight = Color(0xFFFFD36B)
    val AmberDeep = Color(0xFF9A5B00)
    val Steel = Color(0xFFB8BDC3)
    val SteelDark = Color(0xFF5B6068)
    val Rubber = Color(0xFF14161A)
    val Ceramic = Color(0xFFF4F0E6)
}

internal fun Color.lighter(f: Float) = lerp(this, Color.White, f)
internal fun Color.darker(f: Float) = lerp(this, Color.Black, f)

internal fun clamp01(v: Float) = v.coerceIn(0f, 1f)

/** Progress 0..1 of a time window that starts at [start] and lasts [length] seconds. */
internal fun seg(t: Float, start: Float, length: Float) = clamp01((t - start) / length)

internal fun easeOut(p: Float) = 1f - (1f - p) * (1f - p) * (1f - p)

internal fun easeInOut(p: Float) = p * p * (3f - 2f * p)

/** Remaining drop height (1 to 0) of an object that falls with gravity and rebounds once. */
internal fun fallHeight(p: Float): Float = when {
    p >= 1f -> 0f
    p < .65f -> 1f - (p / .65f) * (p / .65f)
    else -> .1f * sin(((p - .65f) / .35f) * 3.1416f)
}

/** Flat-lit surface with a bright top edge and darker underside. */
internal fun DrawScope.shaded(x: Float, y: Float, w: Float, h: Float, r: Float, base: Color) {
    val brush = Brush.verticalGradient(
        listOf(base.lighter(.45f), base.lighter(.1f), base, base.darker(.4f)),
        startY = y,
        endY = y + h
    )
    drawRoundRect(brush, Offset(x, y), Size(w, h), CornerRadius(r))
    drawRoundRect(Color(0x2EFFFFFF), Offset(x + .5f, y + .5f), Size(w - 1f, h - 1f), CornerRadius(r), style = Stroke(.8f))
}

/** Cylinder-like surface: dark edges, a specular band left of centre. */
internal fun DrawScope.tube(x: Float, y: Float, w: Float, h: Float, r: Float, base: Color) {
    val brush = Brush.horizontalGradient(
        0f to base.darker(.5f),
        .28f to base.lighter(.55f),
        .55f to base,
        1f to base.darker(.55f),
        startX = x,
        endX = x + w
    )
    drawRoundRect(brush, Offset(x, y), Size(w, h), CornerRadius(r))
}

/** Soft white sheen across the upper part of a surface. */
internal fun DrawScope.gloss(x: Float, y: Float, w: Float, h: Float, r: Float, alpha: Float = .35f) {
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = alpha), Color(0x00FFFFFF)), startY = y, endY = y + h),
        Offset(x, y),
        Size(w, h),
        CornerRadius(r)
    )
}

internal fun DrawScope.glow(color: Color, x: Float, y: Float, r: Float, alpha: Float = 1f) {
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = color.alpha * alpha), color.copy(alpha = 0f)), Offset(x, y), r),
        r,
        Offset(x, y)
    )
}

/** Blurred elliptical shadow (or coloured light bounce) that sits on the floor. */
internal fun DrawScope.contactShadow(cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = .5f, color: Color = Color.Black) {
    withTransform({ scale(1f, ry / rx, pivot = Offset(cx, cy)) }) {
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), Offset(cx, cy), rx),
            rx,
            Offset(cx, cy)
        )
    }
}

/** Alloy wheel with sidewall, tread, brake disc, caliper and rotating spokes. */
internal fun DrawScope.drawAlloyWheel(cx: Float, cy: Float, r: Float, angle: Float) {
    val c = Offset(cx, cy)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF2E3138), Color(0xFF0A0B0D)), c, r), r, c)
    rotate(angle, c) {
        for (i in 0 until 28) {
            val a = i * 0.2244f
            drawLine(
                Color(0xB3000000),
                Offset(cx + cos(a) * r * .9f, cy + sin(a) * r * .9f),
                Offset(cx + cos(a) * r, cy + sin(a) * r),
                r * .09f
            )
        }
    }
    drawArc(Color(0x1AFFFFFF), 200f, 70f, false, Offset(cx - r * .8f, cy - r * .8f), Size(r * 1.6f, r * 1.6f), style = Stroke(r * .1f, cap = StrokeCap.Round))
    drawCircle(Color(0xFF3A3E46), r * .78f, c, style = Stroke(r * .025f))
    drawCircle(
        Brush.sweepGradient(listOf(Color(0xFFE6E9ED), Color(0xFF7D838B), Color(0xFFE6E9ED), Color(0xFF7D838B), Color(0xFFE6E9ED)), c),
        r * .7f,
        c
    )
    drawCircle(Color(0xFF14161A), r * .62f, c)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF8A9098), Color(0xFF4C5158)), c, r * .5f), r * .5f, c)
    drawCircle(Color(0xFF2A2D33), r * .36f, c, style = Stroke(r * .03f))
    drawArc(Pal.Red, -70f, 52f, false, Offset(cx - r * .44f, cy - r * .44f), Size(r * .88f, r * .88f), style = Stroke(r * .17f))
    rotate(angle, c) {
        for (i in 0 until 5) {
            val a = i * 1.2566f
            for (side in -1..1 step 2) {
                val s = side.toFloat()
                val from = Offset(cx + cos(a + s * .13f) * r * .16f, cy + sin(a + s * .13f) * r * .16f)
                val to = Offset(cx + cos(a + s * .07f) * r * .66f, cy + sin(a + s * .07f) * r * .66f)
                drawLine(Color(0xFF3B4047), from, to, r * .13f, StrokeCap.Round)
                drawLine(Color(0xFFD9DDE2), from, to, r * .06f, StrokeCap.Round)
            }
        }
    }
    drawCircle(Color(0xCCFFFFFF), r * .7f, c, style = Stroke(r * .03f))
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFF8E949C)), c, r * .17f), r * .17f, c)
    rotate(angle, c) {
        for (i in 0 until 5) {
            val a = i * 1.2566f
            drawCircle(Color(0xFF4A4F57), r * .028f, Offset(cx + cos(a) * r * .11f, cy + sin(a) * r * .11f))
        }
    }
    drawCircle(Pal.Red, r * .055f, c)
}
