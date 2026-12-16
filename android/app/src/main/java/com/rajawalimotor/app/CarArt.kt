package com.rajawalimotor.app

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
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Hero car in a 340 x 135 design space: lacquered body with clearcoat reflections, tinted glass,
 * lit headlamps and tail-lamps, alloy wheels and a floor shadow that reacts to the suspension.
 * [shine] (0..1) moves a reflection across the paint, [lift] is the body rise in design units.
 */
internal fun DrawScope.drawHeroCar(wheel: Float, lift: Float, shine: Float) {
    // Contact shadow plus a red light bounce on the polished floor.
    contactShadow(180f, 160f, 142f, 11f, .7f - lift * .04f)
    contactShadow(180f, 158f, 128f, 9f, .22f, Pal.Red)

    withTransform({ translate(0f, -lift) }) {
        // Headlight beam first, so it sits behind the body.
        val beam = Path().apply {
            moveTo(304f, 106f); lineTo(372f, 84f); lineTo(372f, 140f); lineTo(304f, 114f); close()
        }
        drawPath(beam, Brush.horizontalGradient(listOf(Color(0x59FFF3D0), Color(0x00FFF3D0)), startX = 304f, endX = 372f))

        // Tail-lamp bloom behind the paint edge.
        glow(Color(0xFFFF2233), 38f, 110f, 22f, .55f)
        // Body, glass and trim are mirrored so the long bonnet sits at the front, next to the headlamps.
        withTransform({ translate(342f, 0f); scale(-1f, 1f, pivot = Offset.Zero) }) {
            val body = Path().apply {
                moveTo(34f, 128f)
                cubicTo(37f, 109f, 48f, 100f, 72f, 96f)
                lineTo(111f, 89f)
                lineTo(137f, 60f)
                cubicTo(145f, 51f, 156f, 47f, 170f, 47f)
                lineTo(207f, 47f)
                cubicTo(225f, 50f, 240f, 64f, 254f, 81f)
                lineTo(276f, 92f)
                cubicTo(295f, 97f, 305f, 109f, 308f, 127f)
                lineTo(304f, 139f)
                lineTo(38f, 139f)
                close()
            }
            drawPath(
                body,
                Brush.verticalGradient(
                    0f to Color(0xFFFF5A68), .22f to Color(0xFFF2132A), .62f to Pal.Red, 1f to Color(0xFF7A000D),
                    startY = 47f, endY = 139f
                )
            )
            clipPath(body) {
                // Sill shadow and sky reflection on the upper panels.
                drawRect(Brush.verticalGradient(listOf(Color(0x00000000), Color(0x99000000)), startY = 118f, endY = 139f), Offset(0f, 118f), Size(340f, 21f))
                drawRect(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x00FFFFFF)), startY = 47f, endY = 78f), Offset(30f, 47f), Size(285f, 31f))
                // Moving clearcoat reflection.
                val sx = -60f + shine * 460f
                val sweep = Path().apply { moveTo(sx, 40f); lineTo(sx + 26f, 40f); lineTo(sx - 14f, 145f); lineTo(sx - 40f, 145f); close() }
                drawPath(sweep, Brush.horizontalGradient(listOf(Color(0x00FFFFFF), Color(0x59FFFFFF), Color(0x00FFFFFF)), startX = sx - 40f, endX = sx + 26f))
            }
            drawPath(body, Color(0x66C9CCD1), style = Stroke(1.2f))

            // Shoulder crease: a lit edge with a shadow right under it.
            val crease = Path().apply { moveTo(62f, 103f); cubicTo(120f, 97f, 220f, 95f, 292f, 100f) }
            drawPath(crease, Color(0x59FFFFFF), style = Stroke(1.2f, cap = StrokeCap.Round))
            val creaseShadow = Path().apply { moveTo(62f, 105.5f); cubicTo(120f, 99.5f, 220f, 97.5f, 292f, 102.5f) }
            drawPath(creaseShadow, Color(0x40000000), style = Stroke(1.6f, cap = StrokeCap.Round))

            // Blue racing stripe keeps the second logo colour.
            drawLine(Pal.Blue, Offset(48f, 114f), Offset(300f, 114f), 7f)
            drawLine(Pal.BlueLight.copy(alpha = .55f), Offset(48f, 111.6f), Offset(300f, 111.6f), 1.2f)
            drawLine(Color.White, Offset(52f, 121f), Offset(296f, 121f), 1.4f)

            // Glass: tinted gradient, a glare streak and a chrome trim line.
            val rearWindow = Path().apply {
                moveTo(121f, 84f); lineTo(143f, 60f)
                cubicTo(149f, 55f, 156f, 53f, 166f, 53f)
                lineTo(174f, 53f); lineTo(174f, 84f); close()
            }
            val frontWindow = Path().apply {
                moveTo(181f, 53f); lineTo(205f, 53f)
                cubicTo(220f, 57f, 230f, 69f, 241f, 84f)
                lineTo(181f, 84f); close()
            }
            val glass = Brush.linearGradient(listOf(Color(0xFF557089), Color(0xFF1B2733), Color(0xFF0B1118)), Offset(120f, 53f), Offset(240f, 84f))
            listOf(rearWindow, frontWindow).forEach { window ->
                drawPath(window, glass)
                drawPath(window, Color(0xB3D4D8DE), style = Stroke(1.3f))
            }
            clipPath(rearWindow) { drawLine(Color(0x2EFFFFFF), Offset(140f, 86f), Offset(160f, 50f), 9f) }
            clipPath(frontWindow) { drawLine(Color(0x2EFFFFFF), Offset(196f, 86f), Offset(216f, 50f), 9f) }

            // Door shut-lines with a highlight beside each, handles and the wing mirror.
            listOf(111f to 126f, 178f to 126f, 247f to 108f).forEach { (gx, bottom) ->
                drawLine(Color(0x73000000), Offset(gx, 90f), Offset(gx, bottom), 1.1f)
                drawLine(Color(0x26FFFFFF), Offset(gx + 1.2f, 90f), Offset(gx + 1.2f, bottom), .8f)
            }
            listOf(150f, 214f).forEach { hx ->
                drawRoundRect(Color(0x66000000), Offset(hx, 100.6f), Size(17f, 4f), CornerRadius(2f))
                drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFF9AA1AA)), startY = 99f, endY = 103f), Offset(hx, 99f), Size(17f, 3.6f), CornerRadius(1.8f))
            }
            drawRoundRect(Pal.RedDark, Offset(112f, 83f), Size(15f, 8f), CornerRadius(3f))
            drawRoundRect(Color(0x55FFFFFF), Offset(113f, 83.6f), Size(10f, 2f), CornerRadius(1f))

        }

        // Headlamp cluster with daytime-running strip, lower grille and fog lamp.
        val lamp = Path().apply {
            moveTo(288f, 104f); lineTo(304f, 106f)
            cubicTo(308f, 108f, 307f, 113f, 302f, 114f)
            lineTo(288f, 112f); close()
        }
        glow(Color(0xFFFFF1C4), 304f, 110f, 22f, .55f)
        drawPath(lamp, Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFE9A8)), startX = 288f, endX = 307f))
        drawLine(Color(0xFF9AA1AA), Offset(289f, 109f), Offset(303f, 110.5f), 1f)
        drawRoundRect(Color(0xFF0B0C10), Offset(286f, 122f), Size(20f, 9f), CornerRadius(3f))
        drawCircle(Color(0xCCFFF8E0), 1.8f, Offset(296f, 127f))

        // Tail-lamp.
        val tail = Path().apply {
            moveTo(34f, 104f); lineTo(46f, 105f); lineTo(46f, 115f); lineTo(36f, 116f)
            cubicTo(34f, 112f, 33f, 108f, 34f, 104f); close()
        }
        drawPath(tail, Brush.horizontalGradient(listOf(Color(0xFFFF6A74), Color(0xFFB4000F)), startX = 34f, endX = 46f))
        drawLine(Color(0x99FFFFFF), Offset(36f, 106.5f), Offset(44f, 107f), 1f)
    }

    // Wheel arches rise with the body; the wheels stay planted.
    withTransform({ translate(0f, -lift) }) {
        listOf(84f, 241f).forEach { cx ->
            drawArc(Color(0xFF05060A), 180f, 180f, true, Offset(cx - 33f, 134f - 33f), Size(66f, 66f))
        }
    }
    listOf(84f, 241f).forEach { cx -> drawAlloyWheel(cx, 134f, 29f, wheel) }
}
