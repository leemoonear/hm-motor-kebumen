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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.rajawalimotor.app.designsystem.RajawaliMotionEnabled
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A service advertised on the home billboard. [serviceId] is the service page opened on tap. */
internal data class ProductAd(val title: String, val note: String, val serviceId: String)

private val Red = Pal.Red
private val RedLight = Pal.RedLight
private val RedDark = Pal.RedDark
private val Blue = Pal.Blue
private val BlueLight = Pal.BlueLight
private val Amber = Pal.Amber
private val AmberLight = Pal.AmberLight
private val Steel = Pal.Steel
private val SteelDark = Pal.SteelDark
private val Rubber = Pal.Rubber
private val White = Color(0xFFFFFFFF)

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
                "servis-mesin" -> drawPiston(time.value)
                "ac-service" -> drawCooler(time.value)
                "car-modification" -> drawWing(time.value)
                "body-repainting" -> drawSpray(time.value)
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

private fun Path.teardrop(cx: Float, cy: Float, s: Float) {
    moveTo(cx, cy - 1.2f * s)
    cubicTo(cx + 1.1f * s, cy - .1f * s, cx + .9f * s, cy + 1.1f * s, cx, cy + 1.1f * s)
    cubicTo(cx - .9f * s, cy + 1.1f * s, cx - 1.1f * s, cy - .1f * s, cx, cy - 1.2f * s)
    close()
}

private fun DrawScope.drawOil(t: Float) {
    val enter = easeOut(seg(t, 0f, .6f))
    val tilt = easeInOut(seg(t, .7f, .6f))
    val fill = easeInOut(seg(t, 1.3f, 1.8f))
    val level = 80f - 11f * fill
    contactShadow(114f, 85f, 38f, 4f, .55f)
    // Drip tray: dark cavity, oil with a reflective surface, bright front lip.
    shaded(88f, 62f, 52f, 22f, 5f, SteelDark)
    box(Color(0xFF15171B), 91f, 64f, 46f, 18f, 3f)
    if (fill > 0f) {
        drawRoundRect(
            Brush.verticalGradient(listOf(AmberLight, Amber, Pal.AmberDeep), startY = level, endY = 82f),
            Offset(91f, level),
            Size(46f, 82f - level),
            CornerRadius(2f)
        )
        drawOval(AmberLight.copy(alpha = .9f), Offset(91f, level - 1.5f), Size(46f, 3f))
    }
    line(White.copy(alpha = .4f), 92f, 62.8f, 136f, 62.8f, 1.2f)

    val x = -60f + 100f * enter
    rotate(52f * tilt, Offset(x + 22f, 45f)) {
        ring(RedDark, x + 1f, 40f, 9f, 4.5f)
        tube(x, 22f, 44f, 56f, 9f, Red)
        gloss(x + 4f, 24f, 9f, 50f, 4f, .45f)
        tube(x + 27f, 12f, 12f, 12f, 2f, RedDark.lighter(.15f))
        tube(x + 25f, 7f, 16f, 7f, 2f, Color(0xFFF2F4F7))
        // Label with a blue band and an oil drop.
        shaded(x + 7f, 38f, 30f, 26f, 3f, Color(0xFFF2F4F7))
        box(Blue, x + 7f, 38f, 30f, 7f, 3f)
        line(White.copy(alpha = .8f), x + 11f, 41.5f, x + 27f, 41.5f, 1.4f)
        val drop = Path().apply { teardrop(x + 22f, 54f, 5f) }
        drawPath(drop, Brush.verticalGradient(listOf(AmberLight, Pal.AmberDeep), startY = 48f, endY = 60f))
    }

    // Viscous stream leaving the spout.
    val a = Math.toRadians((52f * tilt).toDouble()).toFloat()
    val sx = x + 22f + 11f * cos(a) + 37f * sin(a)
    val sy = 45f + 11f * sin(a) - 37f * cos(a)
    if (t > 1.2f && t < 3.2f) {
        val flow = easeOut(seg(t, 1.2f, .35f))
        val endY = sy + (level - sy) * flow
        val ex = sx + 6f
        val stream = Path().apply {
            moveTo(sx, sy)
            cubicTo(sx + 7f, sy + (endY - sy) * .1f, ex + 1f, sy + (endY - sy) * .45f, ex, endY)
        }
        drawPath(stream, Amber, style = Stroke(3.6f, cap = StrokeCap.Round))
        drawPath(stream, AmberLight.copy(alpha = .85f), style = Stroke(1.1f, cap = StrokeCap.Round))
        if (flow > .95f) {
            for (i in 0 until 2) {
                val p = (t * 1.3f + i * .5f) % 1f
                drawOval(
                    AmberLight.copy(alpha = (1f - p) * .7f),
                    Offset(ex - p * 11f, level - 1.5f - p * 1.2f),
                    Size(p * 22f, p * 3.6f),
                    style = Stroke(.8f)
                )
            }
        }
    }
}

private fun DrawScope.drawBattery(t: Float) {
    val p = seg(t, 0f, .8f)
    val h = fallHeight(p)
    val y = 28f - 46f * h
    contactShadow(75f, 87f, 52f - 14f * h, 5f, .6f * (1f - h * .7f))
    val caseDark = Color(0xFF2A2F38)
    // Terminals sit on top of the case.
    tube(35f, y - 7f, 11f, 9f, 2f, Steel)
    box(Color(0xFF111317), 34f, y - 9f, 13f, 4f, 2f)
    tube(104f, y - 7f, 11f, 9f, 2f, Steel)
    box(Red, 103f, y - 9f, 13f, 4f, 2f)
    line(White, 106f, y - 7f, 113f, y - 7f, 1.2f)
    line(White, 109.5f, y - 10.5f, 109.5f, y - 3.5f, 1.2f)
    shaded(26f, y + 8f, 98f, 50f, 7f, caseDark)
    shaded(30f, y, 90f, 13f, 5f, caseDark.lighter(.18f))
    for (i in 0 until 6) {
        dot(Color(0xFF0E1013), 44f + i * 12.4f, y + 6.5f, 2.8f)
        dot(White.copy(alpha = .25f), 43.6f + i * 12.4f, y + 5.8f, 1f)
    }
    // Blue label with printed lines and a charge window.
    shaded(34f, y + 18f, 82f, 36f, 5f, Blue)
    gloss(34f, y + 18f, 82f, 14f, 5f, .22f)
    line(White.copy(alpha = .9f), 40f, y + 24f, 70f, y + 24f, 2f)
    line(White.copy(alpha = .55f), 40f, y + 28.5f, 58f, y + 28.5f, 1.4f)
    dot(Color(0xFF38D26B), 104f, y + 24f, 2.6f)
    glow(Color(0xFF38D26B), 104f, y + 24f, 8f, .5f)
    // Charge bars light up one after another.
    for (i in 0 until 4) {
        val on = t > 0.8f + i * 0.35f
        val bx = 40f + i * 18f
        box(if (on) Color(0xFF38D26B) else Color(0xFF0C1A33), bx, y + 36f, 14f, 13f, 2.5f)
        if (on) {
            gloss(bx, y + 36f, 14f, 6f, 2.5f, .45f)
            glow(Color(0xFF38D26B), bx + 7f, y + 42f, 14f, .35f)
        }
    }
    if (t > 2.2f && (t * 6f) % 1f < 0.6f) {
        val bolt = Path().apply {
            moveTo(134f, 8f); lineTo(124f, 27f); lineTo(131f, 27f)
            lineTo(126f, 44f); lineTo(141f, 21f); lineTo(133f, 21f); lineTo(139f, 8f); close()
        }
        glow(Amber, 132f, 26f, 22f, .6f)
        drawPath(bolt, Brush.verticalGradient(listOf(AmberLight, Amber), startY = 8f, endY = 44f))
    }
}

private fun DrawScope.drawTyre(t: Float) {
    val roll = min(t / 1.4f, 1f)
    val ease = 1f - (1f - roll) * (1f - roll)
    val x = -40f + 120f * ease
    val angle = 540f * ease + maxOf(t - 1.4f, 0f) * 40f
    // Floor with a faint reflection line.
    drawRect(Brush.verticalGradient(listOf(Steel.copy(alpha = .28f), Color(0x00B8BDC3)), startY = 83.5f, endY = 90f), Offset(0f, 83.5f), Size(150f, 6.5f))
    line(SteelDark, 4f, 83.5f, 146f, 83.5f, 1.2f)
    contactShadow(x, 84f, 32f, 4.5f, .7f)
    if (roll < 1f) {
        for (i in 0 until 3) {
            val len = 10f + i * 3f
            val yy = 40f + i * 14f
            drawLine(
                Brush.horizontalGradient(listOf(Color(0x00FFFFFF), Steel.copy(alpha = .75f)), startX = x - 40f - len, endX = x - 40f),
                Offset(x - 40f - len, yy),
                Offset(x - 40f, yy),
                1.6f,
                StrokeCap.Round
            )
        }
    }
    drawAlloyWheel(x, 48f, 35f, angle)
}

private fun DrawScope.drawBrakePad(t: Float) {
    // The disc spins fast, then slows once the pad clamps it.
    val clamp = easeInOut(seg(t, 1.1f, .4f))
    val angle = if (t < 1.5f) t * 420f else 630f + min(t - 1.5f, 1f) * 90f
    val c = Offset(60f, 45f)
    contactShadow(60f, 85f, 38f, 4f, .5f)
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFD8DCE1), Color(0xFF6B7078), Color(0xFFD8DCE1), Color(0xFF6B7078), Color(0xFFD8DCE1)), c), 36f, c)
    drawCircle(Color(0x33000000), 36f, c, style = Stroke(1.6f))
    // Machined brake track and drilled holes.
    drawCircle(Color(0x26FFFFFF), 29f, c, style = Stroke(13f))
    rotate(angle, c) {
        for (i in 0 until 10) {
            val a = i * 0.6283f
            val hx = 60f + cos(a) * 29f
            val hy = 45f + sin(a) * 29f
            dot(Color(0xFF14161A), hx, hy, 2.6f)
            dot(White.copy(alpha = .35f), hx - .6f, hy - .8f, .9f)
        }
    }
    // Hub hat with wheel studs.
    drawCircle(Brush.radialGradient(listOf(Color(0xFF7D838B), Color(0xFF3B4047)), c, 15f), 15f, c)
    rotate(angle, c) {
        for (i in 0 until 5) {
            val a = i * 1.2566f
            dot(Steel.lighter(.3f), 60f + cos(a) * 9f, 45f + sin(a) * 9f, 2.2f)
        }
    }
    dot(Rubber, 60f, 45f, 4.5f)
    val x = 108f - 12f * clamp
    // Caliper, backing plate and friction material.
    shaded(x + 14f, 15f, 28f, 60f, 8f, Red)
    gloss(x + 14f, 15f, 28f, 20f, 8f, .3f)
    dot(Steel, x + 28f, 22f, 2.6f)
    dot(Steel, x + 28f, 68f, 2.6f)
    shaded(x + 8f, 25f, 6f, 40f, 1.5f, Steel)
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF2B2824), Color(0xFF4A453F)), startX = x, endX = x + 9f),
        Offset(x, 25f),
        Size(9f, 40f),
        CornerRadius(2f)
    )
    line(Color(0xFF0E0D0B), x + 4.5f, 32f, x + 4.5f, 58f, 1.4f)
    if (clamp > .9f && t < 3.2f) {
        glow(Amber, 96f, 45f, 14f + 3f * sin(t * 14f), .5f)
        for (i in 0 until 4) {
            val s = (t * 3f + i * 0.25f) % 1f
            val sy = 52f + i * 4f
            line(AmberLight.copy(alpha = 1f - s), 96f + 8f * s, sy + 6f * s, 99f + 16f * s, sy + 10f * s, 1.6f)
        }
    }
}

private fun DrawScope.drawSparkPlug(t: Float) {
    val h = fallHeight(seg(t, 0f, .8f))
    val y = -78f * h
    contactShadow(76f, 86f, 22f - 8f * h, 3f, .5f * (1f - h * .8f))
    // Terminal, ribbed ceramic insulator, hex nut, threaded shell.
    tube(70f, y, 10f, 9f, 2f, Steel)
    tube(64f, y + 8f, 22f, 28f, 6f, Pal.Ceramic)
    for (i in 0 until 3) line(Color(0x33000000), 64.5f, y + 15f + i * 5.5f, 85.5f, y + 15f + i * 5.5f, 1.1f)
    shaded(56f, y + 34f, 38f, 13f, 3f, Steel)
    line(Color(0x40000000), 66.5f, y + 35f, 66.5f, y + 46f, 1f)
    line(Color(0x40000000), 83.5f, y + 35f, 83.5f, y + 46f, 1f)
    shaded(61f, y + 47f, 28f, 3f, 1.5f, SteelDark)
    tube(64f, y + 50f, 22f, 16f, 2f, Steel)
    for (i in 0 until 4) line(SteelDark, 64f, y + 54f + i * 3.4f, 86f, y + 52f + i * 3.4f, 1.1f)
    tube(70.5f, y + 64f, 9f, 6f, 2f, Pal.Ceramic)
    line(Steel.lighter(.4f), 75f, y + 66f, 75f, y + 75f, 2.4f)
    line(SteelDark, 86f, y + 64f, 86f, y + 80f, 4f)
    line(Steel, 85.4f, y + 64f, 85.4f, y + 80f, 1.6f)
    line(Steel, 86f, y + 80f, 76f, y + 80f, 4f)
    line(Steel.lighter(.5f), 86f, y + 78.9f, 76f, y + 78.9f, 1.2f)
    if (t > 1f && (t * 4f) % 1f < 0.55f) {
        val flame = 6f + 9f * seg((t * 4f) % 1f, 0f, .55f)
        glow(Amber, 76f, 77f, 12f + flame, .55f)
        glow(White, 76f, 77f, 5f, .9f)
        val bolt = listOf(75f to 75.4f, 77.6f to 76.4f, 74.6f to 77.4f, 77f to 78.4f)
        for (i in 0 until bolt.size - 1) {
            line(AmberLight.copy(alpha = .8f), bolt[i].first, bolt[i].second, bolt[i + 1].first, bolt[i + 1].second, 3f)
            line(White, bolt[i].first, bolt[i].second, bolt[i + 1].first, bolt[i + 1].second, 1.1f)
        }
        for (i in 0 until 6) {
            val a = i * 1.0472f + t
            line(AmberLight.copy(alpha = .8f), 76f + cos(a) * 6f, 77f + sin(a) * 6f, 76f + cos(a) * 12f, 77f + sin(a) * 12f, 1.3f)
        }
    }
}

private fun DrawScope.drawPiston(t: Float) {
    val enter = easeOut(seg(t, 0f, .5f))
    val angle = maxOf(t - 0.5f, 0f) * 7f
    val top = 20f - 8f * cos(angle) - 60f * (1f - enter)
    val pinX = 75f + 10f * sin(angle)
    val pinY = 70f - 10f * cos(angle)
    contactShadow(75f, 87f, 44f, 3.5f, .5f)
    // Cut-away of the cylinder: dark bore, honed walls, head.
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF0B0D10), Color(0xFF1C2027), Color(0xFF0B0D10)), startX = 52f, endX = 98f),
        Offset(52f, 4f), Size(46f, 56f), CornerRadius(2f)
    )
    tube(44f, 4f, 8f, 56f, 2f, SteelDark)
    tube(98f, 4f, 8f, 56f, 2f, SteelDark)
    shaded(42f, 0f, 66f, 6f, 2f, SteelDark.lighter(.15f))
    // Crank counterweight painted in the brand blue.
    rotate((angle + 1.5708f) * 57.3f, Offset(75f, 70f)) {
        drawArc(
            Brush.verticalGradient(listOf(BlueLight, Blue, Blue.darker(.5f)), startY = 53f, endY = 87f),
            -90f, 180f, true, Offset(58f, 53f), Size(34f, 34f)
        )
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFE6E9ED), SteelDark), Offset(75f, 70f), 8f), 8f, Offset(75f, 70f))
    // Connecting rod as an I-beam with a lit edge.
    line(SteelDark.darker(.3f), 75f, top + 18f, pinX, pinY, 8f)
    line(Steel, 75f, top + 18f, pinX, pinY, 5f)
    line(White.copy(alpha = .6f), 74f, top + 18f, pinX - 1f, pinY, 1.2f)
    dot(Steel, pinX, pinY, 7f)
    ring(SteelDark, pinX, pinY, 7f, 1.2f)
    dot(Red, pinX, pinY, 3f)
    // Piston with compression rings.
    tube(54f, top, 42f, 26f, 4f, Steel)
    for (i in 0 until 3) line(Color(0x8014161A), 55f, top + 4f + i * 3.6f, 95f, top + 4f + i * 3.6f, 1.5f)
    box(Color(0x22000000), 54f, top + 20f, 42f, 6f, 3f)
    dot(SteelDark, 75f, top + 18f, 4.6f)
    dot(Steel.lighter(.5f), 74f, top + 17f, 1.8f)
    // Ignition flash in the combustion chamber when the piston peaks.
    if (t > 0.8f && cos(angle) > 0.8f) {
        val k = (cos(angle) - .8f) / .2f
        glow(Amber, 75f, top - 3f, 20f, .8f * k)
        glow(White, 75f, top - 3f, 8f, .8f * k)
    }
}

private fun DrawScope.drawCooler(t: Float) {
    val enter = easeOut(seg(t, 0f, .6f))
    val y = 8f - 40f * (1f - enter)
    val open = easeInOut(seg(t, .7f, .5f))
    contactShadow(75f, y + 38f, 50f, 4f, .25f * enter)
    // Indoor unit: white body, soft sheen, louvre that opens.
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White, Color(0xFFE9EDF2), Color(0xFFC3CAD3)), startY = y, endY = y + 30f),
        Offset(28f, y), Size(94f, 30f), CornerRadius(9f)
    )
    gloss(28f, y, 94f, 12f, 9f, .6f)
    line(Color(0x22000000), 34f, y + 21f, 116f, y + 21f, 1f)
    box(Color(0xFF1B2A44), 94f, y + 7f, 20f, 8f, 2f)
    for (i in 0 until 3) box(BlueLight, 97f + i * 6f, y + 9f, 4f, 4f, 1f)
    dot(Color(0xFF38D26B), 36f, y + 8f, 1.8f)
    glow(Color(0xFF38D26B), 36f, y + 8f, 6f, .5f)
    shaded(34f, y + 27f, 82f, 3.5f + 7f * open, 2f, Color(0xFFE4E8ED))
    // Cold air waves and snow crystals falling from the louvre.
    if (t > 0.9f) {
        for (i in 0 until 3) {
            val flow = (t * 0.9f + i * 0.33f) % 1f
            val wave = y + 38f + 34f * flow
            for (j in 0 until 3) {
                val x = 42f + j * 26f
                val c = BlueLight.copy(alpha = (1f - flow) * .85f)
                val path = Path().apply {
                    moveTo(x, wave)
                    cubicTo(x + 3f, wave - 3f, x + 6f, wave + 3f, x + 9f, wave)
                    cubicTo(x + 12f, wave - 3f, x + 14f, wave + 2f, x + 16f, wave)
                }
                drawPath(path, c, style = Stroke(2f, cap = StrokeCap.Round))
            }
        }
        for (i in 0 until 4) {
            val fall = (t * .6f + i * .25f) % 1f
            val fx = 46f + i * 20f + 3f * sin(t * 3f + i)
            val fy = y + 40f + 40f * fall
            val c = White.copy(alpha = (1f - fall) * .9f)
            for (k in 0 until 3) {
                val a = k * 1.0472f
                line(c, fx - cos(a) * 2.5f, fy - sin(a) * 2.5f, fx + cos(a) * 2.5f, fy + sin(a) * 2.5f, .9f)
            }
        }
    }
    // Outdoor condenser fan with motion blur.
    val spin = t * 7f
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3A3F47), Color(0xFF0D0F12)), Offset(133f, 64f), 16f), 16f, Offset(133f, 64f))
    ring(Steel, 133f, 64f, 15f, 2f)
    dot(White.copy(alpha = .08f), 133f, 64f, 12f)
    for (i in 0 until 5) {
        val a = i * 1.2566f + spin
        line(Steel.copy(alpha = .9f), 133f + cos(a) * 3f, 64f + sin(a) * 3f, 133f + cos(a + .35f) * 11f, 64f + sin(a + .35f) * 11f, 4.2f)
    }
    dot(Red, 133f, 64f, 2.6f)
}

private fun DrawScope.drawWing(t: Float) {
    val enter = easeOut(seg(t, 0f, .6f))
    val x = 20f - 90f * (1f - enter) * (1f - enter)
    val wingDrop = -40f * fallHeight(seg(t, .6f, .7f))
    contactShadow(x + 56f, 85f, 62f, 4.5f, .6f)
    withTransform({ translate(x, 6f) }) {
        val body = Path().apply {
            moveTo(0f, 66f); lineTo(0f, 52f)
            cubicTo(0f, 46f, 4f, 44f, 10f, 43f); lineTo(34f, 41f)
            cubicTo(42f, 40f, 46f, 29f, 56f, 27f); lineTo(78f, 27f)
            cubicTo(88f, 28f, 92f, 38f, 98f, 43f); lineTo(106f, 47f)
            cubicTo(110f, 50f, 111f, 56f, 111f, 62f); lineTo(111f, 66f); close()
        }
        // Tail-light glow first, then the lacquered body.
        glow(Color(0xFFFF2233), 2f, 49f, 14f, .6f)
        drawPath(body, Brush.verticalGradient(0f to Color(0xFFFF5A68), .3f to Color(0xFFF2132A), .7f to Red, 1f to Color(0xFF7A000D), startY = 27f, endY = 66f))
        clipPath(body) {
            drawRect(Brush.verticalGradient(listOf(Color(0x00000000), Color(0x80000000)), startY = 58f, endY = 66f), Offset(0f, 58f), Size(111f, 8f))
            val sx = -30f + ((t * .5f) % 1f) * 170f
            val sweep = Path().apply { moveTo(sx, 20f); lineTo(sx + 14f, 20f); lineTo(sx - 6f, 70f); lineTo(sx - 20f, 70f); close() }
            drawPath(sweep, Brush.horizontalGradient(listOf(Color(0x00FFFFFF), Color(0x55FFFFFF), Color(0x00FFFFFF)), startX = sx - 20f, endX = sx + 14f))
        }
        line(Blue, 4f, 56f, 108f, 56f, 4f)
        line(BlueLight.copy(alpha = .6f), 4f, 54.4f, 108f, 54.4f, 1f)
        val window = Path().apply {
            moveTo(46f, 41f); lineTo(57f, 30f); lineTo(77f, 30f)
            cubicTo(85f, 31f, 89f, 38f, 92f, 41f); close()
        }
        drawPath(window, Brush.linearGradient(listOf(Color(0xFF557089), Color(0xFF1B2733), Color(0xFF0B1118)), Offset(46f, 30f), Offset(92f, 41f)))
        clipPath(window) {
            drawLine(Color(0x2AFFFFFF), Offset(62f, 42f), Offset(70f, 28f), 6f)
        }
        drawPath(window, Color(0xCCD4D8DE), style = Stroke(1f))
        line(Color(0x55000000), 60f, 43f, 60f, 62f, 1f)
        box(Color(0xFFE5E8EC), 64f, 48f, 9f, 2.2f, 1f)
        box(Color(0xFFFFF4CF), 104f, 49f, 6f, 4f, 2f)
        glow(Color(0xFFFFF1C4), 108f, 51f, 9f, .5f)
        listOf(24f, 86f).forEach { wx ->
            drawArc(Color(0xFF05060A), 180f, 180f, true, Offset(wx - 15f, 66f - 15f), Size(30f, 30f))
            drawAlloyWheel(wx, 66f, 12.5f, 0f)
        }
        // Spoiler dropping onto the boot lid, held by two struts.
        if (t > 0.6f) {
            val by = 33f + wingDrop
            line(SteelDark, 8f, by + 4f, 8f, 44f, 3.4f)
            line(SteelDark, 24f, by + 4f, 24f, 44f, 3.4f)
            line(Steel.lighter(.3f), 7.2f, by + 4f, 7.2f, 44f, 1f)
            drawRoundRect(
                Brush.verticalGradient(listOf(BlueLight, Blue, Blue.darker(.45f)), startY = by - 3f, endY = by + 4f),
                Offset(-4f, by - 3f), Size(34f, 7f), CornerRadius(3f)
            )
            gloss(-4f, by - 3f, 34f, 3.5f, 3f, .5f)
            box(Red, -4f, by - 3f, 2f, 7f, 1f)
            box(Red, 28f, by - 3f, 2f, 7f, 1f)
        }
    }
    if (t > 1.3f && (t * 2f) % 1f < 0.7f) {
        for ((sx, sy, s) in listOf(Triple(134f, 20f, 8f), Triple(16f, 8f, 5f))) {
            val c = White.copy(alpha = .95f)
            glow(AmberLight, sx, sy, s * 1.8f, .6f)
            line(c, sx, sy - s, sx, sy + s, 1.6f)
            line(c, sx - s, sy, sx + s, sy, 1.6f)
            line(c.copy(alpha = .6f), sx - s * .5f, sy - s * .5f, sx + s * .5f, sy + s * .5f, 1f)
            line(c.copy(alpha = .6f), sx - s * .5f, sy + s * .5f, sx + s * .5f, sy - s * .5f, 1f)
        }
    }
}

private fun DrawScope.drawSpray(t: Float) {
    val paint = seg(t, .6f, 2f)
    val enter = easeOut(seg(t, 0f, .5f))
    val exit = easeInOut(seg(t, 2.9f, .5f))
    contactShadow(48f, 82f, 48f, 3.5f, .45f)
    // Door panel in grey primer with masking tape on the edges.
    shaded(8f, 18f, 80f, 58f, 8f, Color(0xFF9097A0))
    // Glossy red coat applied right to left, following the gun.
    val front = 88f - 80f * paint
    clipRect(front, 0f, 88f, 90f) {
        drawRoundRect(
            Brush.verticalGradient(0f to RedLight, .3f to Red, 1f to RedDark, startY = 18f, endY = 76f),
            Offset(8f, 18f), Size(80f, 58f), CornerRadius(8f)
        )
        gloss(8f, 18f, 80f, 22f, 8f, .38f)
        val shine = Path().apply { moveTo(30f, 76f); lineTo(46f, 76f); lineTo(64f, 18f); lineTo(48f, 18f); close() }
        drawPath(shine, Color(0x24FFFFFF))
    }
    if (paint > .01f && paint < 1f) line(White.copy(alpha = .35f), front, 20f, front, 74f, 1.6f)
    box(Color(0xFFD9C36B), 8f, 16f, 80f, 3f, 1f)
    shaded(66f, 44f, 14f, 4f, 2f, Steel.lighter(.3f))
    // Gun sweeps right to left, nozzle at the wet edge.
    val gx = front + 60f * exit
    val gy = 46f + 14f * sin(maxOf(t - 0.6f, 0f) * 5f)
    if (t > 0.6f && t < 2.8f) {
        val cone = Path().apply { moveTo(gx, gy); lineTo(gx - 15f, gy - 13f); lineTo(gx - 15f, gy + 13f); close() }
        drawPath(cone, Brush.horizontalGradient(listOf(Red.copy(alpha = .08f), Red.copy(alpha = .45f)), startX = gx - 15f, endX = gx))
        for (i in 0 until 10) {
            val s = (t * 3f + i * 0.1f) % 1f
            dot(RedLight.copy(alpha = (1f - s) * .9f), gx - 16f * s, gy + (i - 4.5f) * 2.8f * s, 1.3f)
        }
    }
    run {
        val gunX = gx + (1f - enter) * 60f
        shaded(gunX, gy - 2f, 6f, 4f, 1f, Steel)
        shaded(gunX + 5f, gy - 6f, 14f, 12f, 3f, Blue)
        tube(gunX + 9f, gy - 19f, 11f, 13f, 3f, Color(0xFFE3E8EE))
        box(Red, gunX + 10f, gy - 12f, 9f, 6f, 2f)
        shaded(gunX + 18f, gy - 5f, 17f, 8f, 3f, Blue.lighter(.1f))
        line(Rubber, gunX + 31f, gy + 2f, gunX + 28f, gy + 19f, 7f)
        line(Steel, gunX + 24f, gy + 4f, gunX + 22f, gy + 11f, 2f)
        val hose = Path().apply {
            moveTo(gunX + 28f, gy + 19f)
            cubicTo(gunX + 30f, gy + 30f, gunX + 52f, gy + 22f, gunX + 62f, gy + 34f)
        }
        drawPath(hose, Rubber, style = Stroke(3f, cap = StrokeCap.Round))
    }
}
