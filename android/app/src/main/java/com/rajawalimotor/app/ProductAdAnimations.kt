package com.rajawalimotor.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.rajawalimotor.app.designsystem.RajawaliMotionEnabled
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A product shown on the home billboard. [serviceId] is the service page opened on tap. */
internal data class ProductAd(val title: String, val note: String, val serviceId: String)

internal val productAds = listOf(
    ProductAd("Oli Mesin", "Pelumas untuk mesin", "ganti-oli"),
    ProductAd("Aki", "Daya untuk starter", "kelistrikan"),
    ProductAd("Ban", "Pijakan di jalan", "kaki-kaki"),
    ProductAd("Kampas Rem", "Untuk pengereman", "rem-transmisi"),
    ProductAd("Busi", "Pengapian mesin", "tune-up")
)

private val Red = Color(0xFFEE0015)
private val RedLight = Color(0xFFFF3355)
private val Amber = Color(0xFFF59E0B)
private val Steel = Color(0xFFB8BDC3)
private val SteelDark = Color(0xFF5B6068)
private val Rubber = Color(0xFF14161A)
private val White = Color(0xFFFFFFFF)
private val Blue = Color(0xFF0050A8)

private const val DESIGN_WIDTH = 150f
private const val DESIGN_HEIGHT = 90f

/** Plays once from the start each time its slide appears. */
@Composable
internal fun ProductAdAnimation(serviceId: String, modifier: Modifier = Modifier) {
    val motionEnabled = RajawaliMotionEnabled
    val time = remember(serviceId) { Animatable(if (motionEnabled) 0f else 2f) }
    LaunchedEffect(serviceId, motionEnabled) {
        if (motionEnabled) time.animateTo(3.5f, tween(3500, easing = LinearEasing))
    }
    Canvas(modifier) {
        val unit = min(size.width / DESIGN_WIDTH, size.height / DESIGN_HEIGHT)
        withTransform({
            translate((size.width - DESIGN_WIDTH * unit) / 2f, (size.height - DESIGN_HEIGHT * unit) / 2f)
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            when (serviceId) {
                "ganti-oli" -> drawOil(time.value)
                "kelistrikan" -> drawBattery(time.value)
                "kaki-kaki" -> drawTyre(time.value)
                "rem-transmisi" -> drawBrakePad(time.value)
                "tune-up" -> drawSparkPlug(time.value)
            }
        }
    }
}

private fun DrawScope.box(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))

private fun DrawScope.dot(color: Color, x: Float, y: Float, r: Float) =
    drawCircle(color, r, Offset(x, y))

private fun DrawScope.ring(color: Color, x: Float, y: Float, r: Float, w: Float) =
    drawCircle(color, r, Offset(x, y), style = Stroke(w))

private fun DrawScope.line(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float) =
    drawLine(color, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)

private fun DrawScope.drawOil(t: Float) {
    val enter = min(t / 0.6f, 1f)
    val tilt = min(maxOf(t - 0.7f, 0f) / 0.5f, 1f)
    val fill = min(maxOf(t - 1.2f, 0f) / 1.8f, 1f)
    // Drip tray that slowly fills.
    box(SteelDark, 88f, 66f, 52f, 18f, 4f)
    box(Amber, 91f, 81f - 12f * fill, 46f, 1f + 12f * fill, 2f)
    if (t > 1.2f && t < 3.1f) {
        line(Amber, 103f, 46f, 112f, 68f, 3f)
        for (i in 0 until 3) {
            val drop = (t * 1.8f + i * 0.33f) % 1f
            dot(Amber, 104f + 10f * drop, 46f + 24f * drop, 2.2f)
        }
    }
    val x = -60f + 100f * enter
    rotate(52f * tilt, Offset(x + 22f, 45f)) {
        box(Red, x, 22f, 44f, 56f, 8f)
        box(RedLight, x + 5f, 26f, 6f, 48f, 3f)
        box(Red, x + 26f, 12f, 14f, 14f, 2f)
        box(White, x + 25f, 8f, 16f, 6f, 2f)
        box(White, x + 8f, 40f, 28f, 22f, 3f)
        dot(Amber, x + 22f, 53f, 5f)
        line(Amber, x + 22f, 44f, x + 22f, 50f, 4f)
    }
}

private fun DrawScope.drawBattery(t: Float) {
    val enter = min(t / 0.6f, 1f)
    val y = 30f - 40f * (1f - enter) * (1f - enter)
    box(Steel, 39f, y - 9f, 14f, 10f, 2f)
    box(Steel, 97f, y - 9f, 14f, 10f, 2f)
    box(Blue, 28f, y, 94f, 56f, 8f)
    box(Red, 28f, y, 94f, 13f, 6f)
    line(White, 43f, y + 6.5f, 49f, y + 6.5f, 2f)
    line(White, 101f, y + 6.5f, 107f, y + 6.5f, 2f)
    line(White, 104f, y + 3.5f, 104f, y + 9.5f, 2f)
    // Four charge bars light up one after another.
    for (i in 0 until 4) {
        val on = t > 0.8f + i * 0.35f
        box(if (on) Amber else Rubber, 37f + i * 20f, y + 22f, 15f, 24f, 3f)
    }
    if (t > 2.2f && (t * 6f) % 1f < 0.6f) {
        line(Amber, 130f, 12f, 122f, 26f, 3f)
        line(Amber, 122f, 26f, 132f, 26f, 3f)
        line(Amber, 132f, 26f, 123f, 42f, 3f)
        line(Amber, 20f, 24f, 8f, 18f, 2.5f)
        line(Amber, 19f, 38f, 6f, 40f, 2.5f)
    }
}

private fun DrawScope.drawTyre(t: Float) {
    val roll = min(t / 1.4f, 1f)
    val ease = 1f - (1f - roll) * (1f - roll)
    val x = -40f + 120f * ease
    val angle = 540f * ease + maxOf(t - 1.4f, 0f) * 40f
    line(SteelDark, 8f, 84f, 142f, 84f, 2f)
    if (roll < 1f) {
        line(Steel, x - 52f, 40f, x - 40f, 40f, 2f)
        line(Steel, x - 58f, 54f, x - 42f, 54f, 2f)
        line(Steel, x - 50f, 68f, x - 40f, 68f, 2f)
    }
    dot(Rubber, x, 48f, 35f)
    ring(SteelDark, x, 48f, 35f, 2f)
    rotate(angle, Offset(x, 48f)) {
        // Tread blocks and rim spokes turn with the wheel.
        for (i in 0 until 16) {
            val a = i * 0.3927f
            line(SteelDark, x + cos(a) * 28f, 48f + sin(a) * 28f, x + cos(a) * 34f, 48f + sin(a) * 34f, 3f)
        }
        dot(Steel, x, 48f, 21f)
        ring(Blue, x, 48f, 22f, 3f)
        for (i in 0 until 5) {
            val a = i * 1.2566f
            line(SteelDark, x, 48f, x + cos(a) * 17f, 48f + sin(a) * 17f, 5f)
        }
        dot(Red, x, 48f, 6f)
    }
}

private fun DrawScope.drawBrakePad(t: Float) {
    // The disc spins fast, then slows once the pad clamps it.
    val clamp = min(maxOf(t - 1.1f, 0f) / 0.4f, 1f)
    val angle = if (t < 1.5f) t * 420f else 630f + min(t - 1.5f, 1f) * 90f
    dot(Steel, 60f, 45f, 36f)
    ring(SteelDark, 60f, 45f, 36f, 2f)
    rotate(angle, Offset(60f, 45f)) {
        for (i in 0 until 8) {
            val a = i * 0.7854f
            dot(SteelDark, 60f + cos(a) * 25f, 45f + sin(a) * 25f, 3.5f)
        }
    }
    dot(SteelDark, 60f, 45f, 12f)
    dot(Rubber, 60f, 45f, 5f)
    val x = 124f - 36f * clamp
    box(Blue, x + 9f, 22f, 10f, 46f, 4f)
    box(Red, x, 25f, 11f, 40f, 4f)
    if (t > 1.5f && t < 2.6f) {
        for (i in 0 until 3) {
            val s = (t * 3f + i * 0.33f) % 1f
            line(Amber, 92f + 14f * s, 68f + 8f * s + i * 3f, 97f + 18f * s, 70f + 10f * s + i * 4f, 2f)
        }
    }
}

private fun DrawScope.drawSparkPlug(t: Float) {
    val enter = min(t / 0.7f, 1f)
    val y = -70f * (1f - enter) * (1f - enter)
    box(Steel, 68f, y + 2f, 14f, 10f, 3f)
    box(White, 64f, y + 11f, 22f, 24f, 5f)
    line(Red, 64f, y + 18f, 86f, y + 18f, 3f)
    line(Red, 64f, y + 25f, 86f, y + 25f, 3f)
    box(Blue, 56f, y + 34f, 38f, 14f, 3f)
    box(Steel, 63f, y + 48f, 24f, 18f, 2f)
    for (i in 0 until 4) {
        line(SteelDark, 63f, y + 52f + i * 4f, 87f, y + 50f + i * 4f, 1.5f)
    }
    line(Steel, 75f, y + 66f, 75f, y + 72f, 4f)
    line(Steel, 86f, y + 65f, 86f, y + 80f, 4f)
    line(Steel, 86f, y + 80f, 76f, y + 80f, 4f)
    if (t > 1f && (t * 4f) % 1f < 0.55f) {
        dot(Amber.copy(alpha = 0.3f), 75f, 76f, 13f)
        dot(White, 75f, 76f, 3f)
        for (i in 0 until 8) {
            val a = i * 0.7854f + t
            line(Amber, 75f + cos(a) * 6f, 76f + sin(a) * 6f, 75f + cos(a) * 13f, 76f + sin(a) * 13f, 2f)
        }
    }
}
