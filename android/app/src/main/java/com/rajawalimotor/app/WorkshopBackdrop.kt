package com.rajawalimotor.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Night-time workshop scene behind the home billboard, drawn in dp units. */
internal fun DrawScope.drawWorkshopBackdrop(phase: Float) {
    val width = size.width / density
    val height = size.height / density
    val d = density
    withTransform({ scale(d, d, pivot = Offset.Zero) }) {
        drawScene(width, height, phase)
    }
}

private fun DrawScope.wFade(top: Color, bottom: Color, x: Float, y: Float, w: Float, h: Float) =
    drawRect(Brush.verticalGradient(listOf(top, bottom), startY = y, endY = y + h), Offset(x, y), Size(w, h))

private fun DrawScope.wRect(color: Color, x: Float, y: Float, w: Float, h: Float) =
    drawRect(color, Offset(x, y), Size(w, h))

private fun DrawScope.wLine(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float) =
    drawLine(color, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)

private fun DrawScope.wRing(color: Color, x: Float, y: Float, r: Float, w: Float) =
    drawCircle(color, r, Offset(x, y), style = Stroke(w))

private fun DrawScope.wGlow(color: Color, x: Float, y: Float, r: Float) =
    drawCircle(Brush.radialGradient(listOf(color, Color(0x00000000)), Offset(x, y), r), r, Offset(x, y))

/** Stable pseudo-random value in 0..1 for particle [i] and channel [k]. */
private fun hash(i: Int, k: Float): Float {
    val v = sin(i * 12.9898f + k * 78.233f) * 43758.547f
    return v - floor(v)
}

private fun DrawScope.wBeam(x: Float, y: Float, floor: Float, color: Color) {
    val beam = Path().apply {
        moveTo(x - 9f, y)
        lineTo(x + 9f, y)
        lineTo(x + 62f, floor)
        lineTo(x - 62f, floor)
        close()
    }
    drawPath(beam, Brush.verticalGradient(listOf(color.copy(alpha = .30f), color.copy(alpha = 0f)), startY = y, endY = floor))
    // Brighter, narrower core so the cone falls off softly.
    val core = Path().apply {
        moveTo(x - 4f, y)
        lineTo(x + 4f, y)
        lineTo(x + 26f, floor)
        lineTo(x - 26f, floor)
        close()
    }
    drawPath(core, Brush.verticalGradient(listOf(color.copy(alpha = .22f), color.copy(alpha = 0f)), startY = y, endY = floor))
}

private fun DrawScope.drawScene(width: Float, height: Float, phase: Float) {
    val floor = 96f
    val pulse = 0.5f + 0.5f * sin(phase * 6.2832f)
    // Corrugated metal wall.
    wFade(Color(0xFF0C1424), Color(0xFF1E2538), 0f, 0f, width, floor)
    for (i in 0 until 40) {
        val x = i * 14f
        wRect(Color(0x26000000), x, 0f, 5f, floor)
        wRect(Color(0x12FFFFFF), x + 5f, 0f, 1.5f, floor)
    }
    // Blue light on the left wall, red light on the right.
    wGlow(Color(0xB00050A8), 0f, 34f, 190f)
    wGlow(Color(0x99EE0015), width, 34f, 180f)
    // Roller door in the middle of the bay.
    val doorLeft = width * 0.27f
    val doorWidth = width * 0.46f
    wFade(Color(0xFF3A414A), Color(0xFF242930), doorLeft, 22f, doorWidth, floor - 22f)
    for (i in 0 until 10) {
        val y = 27f + i * 7f
        wLine(Color(0x66000000), doorLeft, y, doorLeft + doorWidth, y, 1.6f)
        wLine(Color(0x1FFFFFFF), doorLeft, y + 1.6f, doorLeft + doorWidth, y + 1.6f, 0.8f)
    }
    wRect(Color(0xFF15181D), doorLeft - 4f, 19f, 4f, floor - 19f)
    wRect(Color(0xFF15181D), doorLeft + doorWidth, 19f, 4f, floor - 19f)
    wRect(Color(0xFFEE0015), doorLeft - 4f, 17f, (doorWidth + 8f) / 2f, 4f)
    wRect(Color(0xFF0050A8), width / 2f, 17f, (doorWidth + 8f) / 2f, 4f)
    // Tool board on the left wall, with a drop shadow.
    wRect(Color(0x66000000), 15f, 33f, 62f, 46f)
    wFade(Color(0xFF4A3B2F), Color(0xFF2E241C), 12f, 30f, 62f, 46f)
    wRing(Color(0xFF1A1512), 26f, 44f, 5f, 3f)
    wLine(Color(0xFF9AA1AA), 26f, 49f, 26f, 68f, 3.5f)
    wLine(Color(0xFF9AA1AA), 41f, 39f, 41f, 67f, 2.5f)
    wRect(Color(0xFFEE0015), 37.5f, 56f, 7f, 14f)
    wLine(Color(0xFF9AA1AA), 57f, 39f, 57f, 68f, 3f)
    wRect(Color(0xFFB8BDC3), 50f, 36f, 15f, 8f)
    // Tyre stack on the right.
    for (i in 0 until 3) {
        val y = floor - 9f - i * 13f
        drawOval(Brush.verticalGradient(listOf(Color(0xFF2A2D33), Color(0xFF07080A)), startY = y - 7f, endY = y + 10f), Offset(width - 55f, y - 7f), Size(44f, 17f))
        drawOval(Color(0xFF0B0C0F), Offset(width - 45f, y - 4f), Size(24f, 7f))
        drawArc(Color(0x22FFFFFF), 200f, 100f, false, Offset(width - 53f, y - 6f), Size(40f, 14f), style = Stroke(1f))
    }
    // Polished floor.
    wFade(Color(0xFF3B4048), Color(0xFF101216), 0f, floor, width, height - floor)
    wFade(Color(0x00000000), Color(0x66000000), 0f, floor - 12f, width, 12f)
    wLine(Color(0xFF0B0C0F), 0f, floor, width, floor, 2f)
    // Oil stain and a worn lane marking on the concrete.
    drawOval(Color(0x33000000), Offset(width * 0.52f, floor + 20f), Size(46f, 8f))
    wLine(Color(0x33E6C84A), width * 0.12f, floor + 30f, width * 0.88f, floor + 30f, 1.4f)
    for (i in 0 until 9) {
        val x = width / 2f + (i - 4f) * 46f
        wLine(Color(0x14FFFFFF), x, floor, width / 2f + (i - 4f) * 104f, height, 1f)
    }
    wGlow(Color(0x660050A8), width * 0.25f, floor + 26f, 80f)
    wGlow(Color(0x55EE0015), width * 0.75f, floor + 26f, 80f)
    // Hanging lamps.
    for (i in 0 until 2) {
        val x = width * (0.3f + 0.4f * i)
        val tint = if (i == 0) Color(0xFF2E8BFF) else Color(0xFFFF2A3D)
        val flicker = 0.96f + 0.04f * sin(phase * 6.2832f * 9f + i)
        val strength = (if (i == 0) pulse else 1f - pulse) * flicker
        wBeam(x, 14f, floor + 18f, tint)
        wLine(Color(0xFF07080A), x, 0f, x, 8f, 1.5f)
        wRect(Color(0xFF0C0D10), x - 11f, 7f, 22f, 6f)
        wGlow(tint.copy(alpha = 0.45f + 0.4f * strength), x, 14f, 18f)
        wRect(Color(0xFFFFFFFF), x - 7f, 13f, 14f, 2f)
        // Reflection of the lamp on the polished floor.
        wFade(tint.copy(alpha = 0.22f * strength + 0.06f), tint.copy(alpha = 0f), x - 3f, floor, 6f, 42f)
        wGlow(tint.copy(alpha = 0.35f * strength + 0.1f), x, floor + 12f, 26f)
    }
    // Dust motes drifting through the light.
    for (i in 0 until 16) {
        val hx = hash(i, 1f)
        val hy = hash(i, 2f)
        val hs = hash(i, 3f)
        val px = hx * width + sin((phase + hs) * 6.2832f) * 8f
        val py = 22f + hy * (floor - 30f) + cos((phase + hx) * 6.2832f) * 5f
        val twinkle = 0.5f + 0.5f * sin((phase * 2f + hs) * 6.2832f)
        drawCircle(Color.White.copy(alpha = 0.10f + 0.22f * twinkle), 0.5f + hs * 0.8f, Offset(px, py))
    }
    // Light streaks sweeping across the wall, like the speed lines in the logo.
    for (i in 0 until 3) {
        val x = ((phase + i * 0.33f) % 1f) * (width + 180f) - 90f
        val y = 34f + i * 17f
        wLine(if (i == 1) Color(0x662E8BFF) else Color(0x66FF2A3D), x - 46f, y, x, y, 1.6f)
        wLine(Color(0xAAFFFFFF), x - 8f, y, x, y, 1.2f)
    }
    // Shade the edges and the lower part so text stays readable.
    wFade(Color(0x00000000), Color(0xD9000000), 0f, floor + 14f, width, height - floor - 14f)
    drawRect(
        Brush.horizontalGradient(listOf(Color(0xD9000000), Color(0x00000000)), startX = 0f, endX = width * 0.65f),
        Offset.Zero,
        Size(width, height)
    )
    // Vignette pulls the eye toward the middle of the card.
    drawRect(
        Brush.radialGradient(listOf(Color(0x00000000), Color(0x8C000000)), Offset(width / 2f, height * 0.55f), width * 0.75f),
        Offset.Zero,
        Size(width, height)
    )
}
