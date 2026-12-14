package com.rajawalimotor.app

import androidx.activity.ComponentActivity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.rajawalimotor.app.designsystem.BlueAccent
import com.rajawalimotor.app.designsystem.BrandRed
import com.rajawalimotor.app.designsystem.RajawaliMotionEnabled
import com.rajawalimotor.app.designsystem.Ink
import com.rajawalimotor.app.designsystem.Muted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Minimalist illustrations for the six home service cards, drawn directly on
 * the card surface (no stage background) in theme-adaptive monochrome brand
 * colours. Pure Compose Canvas: no assets and no extra libraries. Every
 * animation runs on one shared 6-second phase that is only read inside the
 * Canvas draw block, so frames invalidate just the animation area. Reduced
 * motion (system animator scale 0) and a non-resumed activity draw a single
 * static frame; cards scrolled out of the LazyColumn leave the composition
 * and their clocks stop with them.
 */
private val TireDark = Color(0xFF1C1C1C)

private const val DESIGN_W = 260f
private const val DESIGN_H = 120f
private const val LOOP_MS = 6000

private data class AnimPalette(
    val main: Color,
    val ink: Color,
    val muted: Color,
    val soft: Color,
    val panel: Color,
    val blue: Color
)

// Monochrome brand palette only: main is pale in dark theme and deep
// neutral ink in light theme, so highlights stay readable on the card.
@Composable
private fun rememberAnimPalette(): AnimPalette {
    return AnimPalette(
        main = BrandRed,
        ink = Ink,
        muted = Muted,
        soft = MaterialTheme.colorScheme.surfaceVariant,
        panel = MaterialTheme.colorScheme.surface,
        blue = BlueAccent
    )
}

@Composable
internal fun ServiceCardVisual(
    serviceId: String,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    val palette = rememberAnimPalette()
    Box(modifier.clearAndSetSemantics { }) {
        when (serviceId) {
            "servis-mesin" -> PistonAnimation(palette, Modifier.fillMaxSize())
            "tune-up" -> TuneUpGaugeAnimation(palette, Modifier.fillMaxSize())
            "ganti-oli" -> OilPourAnimation(palette, Modifier.fillMaxSize())
            "rem-transmisi" -> BrakeAnimation(palette, Modifier.fillMaxSize())
            "ac-service" -> AcAnimation(palette, Modifier.fillMaxSize())
            "car-modification" -> ModificationAnimation(palette, Modifier.fillMaxSize())
            "body-repainting" -> BodyPaintAnimation(palette, Modifier.fillMaxSize())
            "kelistrikan" -> ElectricalAnimation(palette, Modifier.fillMaxSize())
            "kaki-kaki" -> SuspensionAnimation(palette, Modifier.fillMaxSize())
            else -> Icon(
                fallbackIcon,
                contentDescription = null,
                tint = palette.main,
                modifier = Modifier.size(28.dp).align(Alignment.Center)
            )
        }
    }
}

private class AnimClock(
    val phase: State<Float>,
    val active: Boolean,
    val staticPhase: Float
) {
    /** Read inside Canvas draw blocks only, so phase changes redraw just the canvas. */
    val current: Float get() = if (active) phase.value else staticPhase
}

@Composable
private fun rememberAnimClock(label: String, staticPhase: Float): AnimClock {
    val motionEnabled = RajawaliMotionEnabled
    val resumed = rememberResumed()
    val transition = rememberInfiniteTransition(label = label)
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(LOOP_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "$label-phase"
    )
    return AnimClock(phase, motionEnabled && resumed, staticPhase)
}

@Composable
private fun rememberResumed(): Boolean {
    val context = LocalContext.current
    var resumed by remember(context) {
        val lifecycle = (context as? ComponentActivity)?.lifecycle
        mutableStateOf(lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true)
    }
    DisposableEffect(context) {
        val lifecycle = (context as? ComponentActivity)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    return resumed
}

/** Scales a fixed 260x120 design space to fit the drawing area, centred. */
private fun DrawScope.withDesign(block: DrawScope.() -> Unit) {
    val scale = min(size.width / DESIGN_W, size.height / DESIGN_H)
    val left = (size.width - DESIGN_W * scale) / 2f
    val top = (size.height - DESIGN_H * scale) / 2f
    withTransform({
        translate(left, top)
        scale(scale, scale, Offset.Zero)
    }) {
        block()
    }
}

private fun polar(center: Offset, radius: Float, angleRad: Float): Offset =
    Offset(center.x + radius * cos(angleRad), center.y + radius * sin(angleRad))

/** Polar with Y flipped: angle 0 = right, PI/2 = up, PI = left (gauge math). */
private fun polarUp(center: Offset, radius: Float, angleRad: Float): Offset =
    Offset(center.x + radius * cos(angleRad), center.y - radius * sin(angleRad))

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun gearPath(
    center: Offset,
    outerRadius: Float,
    rootRadius: Float,
    teeth: Int,
    rotationDeg: Float
): Path {
    val path = Path()
    val rotation = rotationDeg * (PI / 180.0)
    val stepsPerTooth = 4
    val total = teeth * stepsPerTooth
    for (i in 0 until total) {
        val angle = rotation + (i.toDouble() / total) * 2.0 * PI
        val step = i % stepsPerTooth
        val radius = if (step == 1 || step == 2) outerRadius else rootRadius
        val point = polar(center, radius, angle.toFloat())
        if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    return path
}

private fun DrawScope.drawGear(
    center: Offset,
    outerRadius: Float,
    rootRadius: Float,
    teeth: Int,
    rotationDeg: Float,
    color: Color,
    hubColor: Color
) {
    drawPath(gearPath(center, outerRadius, rootRadius, teeth, rotationDeg), color)
    drawCircle(hubColor, outerRadius * 0.3f, center)
    drawCircle(color, outerRadius * 0.12f, center)
}

// ---------------------------------------------------------------------------
// Tune Up: semicircular gauge. Needle/ticks use flipped-Y polar math so
// they sweep the UPPER semicircle with the arc (0 at left, max at right).
// ---------------------------------------------------------------------------

@Composable
private fun TuneUpGaugeAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("tune-up-gauge", staticPhase = 0.25f)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.current
            // Cosine sweep: 0.8 at t=0, 6.2 at t=0.5, back to 0.8; the
            // derivative is zero at both extremes so the loop never jumps.
            val rpm = 3.5f - 2.7f * cos(2.0 * PI * t).toFloat()
            withDesign {
                val center = Offset(130f, 106f)
                val radius = 82f
                val bounds = Size(radius * 2f, radius * 2f)
                val topLeft = Offset(center.x - radius, center.y - radius)
                drawArc(
                    palette.muted.copy(alpha = 0.45f), 180f, 180f, false, topLeft, bounds,
                    style = Stroke(8f, cap = StrokeCap.Round)
                )
                drawArc(
                    palette.main, 180f, (rpm / 7f) * 180f, false, topLeft, bounds,
                    style = Stroke(8f, cap = StrokeCap.Round)
                )
                for (value in 0..7) {
                    val angle = (PI - (value / 7.0) * PI).toFloat()
                    val lit = value <= rpm
                    drawLine(
                        if (lit) palette.main else palette.muted,
                        polarUp(center, radius - 13f, angle),
                        polarUp(center, radius - 20f, angle),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
                val needleAngle = (PI - (rpm / 7.0) * PI).toFloat()
                val dir = Offset(cos(needleAngle), -sin(needleAngle))
                drawLine(
                    palette.ink,
                    Offset(center.x - dir.x * 14f, center.y - dir.y * 14f),
                    Offset(center.x + dir.x * 60f, center.y + dir.y * 60f),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(palette.ink, 9f, center)
                drawCircle(palette.panel, 3.5f, center)
            }
        }
        Text(
            "×1000 rpm",
            color = palette.muted,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Servis Mesin: engine cross-section, three pistons on one crankshaft
// spinning three revolutions per loop, soft spark glow at firing tops.
// ---------------------------------------------------------------------------

@Composable
private fun PistonAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("engine-pistons", staticPhase = 0.3f)
    Canvas(modifier) {
        val t = clock.current
        // Three crank revolutions per 6s loop so the pistons visibly pump.
        val base = (4.0 * PI * 3.0 * t).toFloat()
        withDesign {
            val crankY = 94f
            val block = Path().apply {
                moveTo(30f, 28f); lineTo(190f, 28f); lineTo(184f, 106f); lineTo(36f, 106f); close()
            }
            drawPath(block, palette.soft.copy(alpha = 0.55f))
            drawPath(block, palette.ink, style = Stroke(3.5f, join = StrokeJoin.Round))
            drawLine(palette.ink, Offset(38f, crankY), Offset(202f, crankY), 4f, StrokeCap.Round)

            val centers = listOf(62f, 108f, 154f)
            centers.forEachIndexed { i, cx ->
                val ph = base - i * (2.0 * PI / 3.0).toFloat()
                val up = 0.5f + 0.5f * sin(ph)
                val pistonTop = 58f - up * 22f
                drawLine(palette.muted, Offset(cx - 17f, 30f), Offset(cx - 17f, 66f), 2.5f)
                drawLine(palette.muted, Offset(cx + 17f, 30f), Offset(cx + 17f, 66f), 2.5f)
                drawRoundRect(
                    palette.main,
                    Offset(cx - 14f, pistonTop), Size(28f, 13f), CornerRadius(4f)
                )
                drawLine(palette.panel, Offset(cx - 14f, pistonTop + 4.5f), Offset(cx + 14f, pistonTop + 4.5f), 1.8f)
                val pin = polar(Offset(cx, crankY), 8f, ph - (PI / 2.0).toFloat())
                drawCircle(palette.ink, 10f, Offset(cx, crankY), style = Stroke(3f))
                drawLine(palette.ink, pin, Offset(cx, pistonTop + 13f), 3.5f, StrokeCap.Round)
                drawCircle(palette.main, 3.5f, pin)
                val spark = ((up - 0.8f) / 0.2f).coerceIn(0f, 1f)
                if (spark > 0f) {
                    drawCircle(palette.main.copy(alpha = 0.35f * spark), 7f, Offset(cx, 31f))
                    drawCircle(palette.main.copy(alpha = spark), 2.5f, Offset(cx, 31f))
                }
            }
            drawGear(Offset(214f, crankY), 17f, 13f, teeth = 8, rotationDeg = t * 1080f, color = palette.main, hubColor = palette.panel)
        }
    }
}

// ---------------------------------------------------------------------------
// Ganti Oli: oil bottle tilted in pouring pose, particle droplets falling
// with gravity acceleration into a drain pan, splash ripple on landing.
// ---------------------------------------------------------------------------

@Composable
private fun OilPourAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("oil-pour", staticPhase = 0.35f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            // Drain pan with a calm oil surface
            val pan = Path().apply {
                moveTo(104f, 97f)
                quadraticTo(162f, 121f, 220f, 97f)
                close()
            }
            drawPath(pan, palette.soft)
            drawPath(pan, palette.ink, style = Stroke(3.5f, join = StrokeJoin.Round))
            drawOval(palette.main.copy(alpha = 0.85f), Offset(108f, 93f), Size(108f, 9f))

            // Oil bottle in pouring pose: drawn upright around the origin,
            // then rotated so the neck points down-right toward the pan.
            withTransform({
                translate(100f, 42f)
                rotate(115f, Offset.Zero)
            }) {
                // Body
                drawRoundRect(
                    palette.soft, Offset(-27f, -30f), Size(54f, 68f), CornerRadius(10f)
                )
                drawRoundRect(
                    palette.ink, Offset(-27f, -30f), Size(54f, 68f), CornerRadius(10f),
                    style = Stroke(3.5f)
                )
                // Shoulder tapering to the neck
                val shoulder = Path().apply {
                    moveTo(-27f, -30f); lineTo(27f, -30f); lineTo(11f, -48f); lineTo(-11f, -48f); close()
                }
                drawPath(shoulder, palette.soft)
                drawPath(shoulder, palette.ink, style = Stroke(3.5f, join = StrokeJoin.Round))
                // Neck and mouth opening
                drawRoundRect(palette.main, Offset(-11f, -58f), Size(22f, 11f), CornerRadius(3f))
                drawOval(palette.ink, Offset(-11f, -61f), Size(22f, 7f))
                // Label band and grip lines
                drawRect(palette.main.copy(alpha = 0.85f), Offset(-27f, -6f), Size(54f, 22f))
                drawLine(palette.muted, Offset(-18f, 24f), Offset(18f, 24f), 2.5f, StrokeCap.Round)
                drawLine(palette.muted, Offset(-18f, 31f), Offset(18f, 31f), 2.5f, StrokeCap.Round)
            }

            // Droplet particles: staggered spawns, accelerating fall.
            // Mouth lands at ~(152, 68); oil surface at y=97.
            val mouth = Offset(152f, 68f)
            val surfaceY = 97f
            val fallSpan = 0.16f // fraction of the loop each drop takes
            for (k in 0 until 12) {
                val frac = (t / fallSpan + k / 12f) % 1f
                val y = mouth.y + (surfaceY - mouth.y) * frac.pow(1.7f)
                val r = 2.4f + 2.4f * frac
                val alpha = 1f - smoothstep(0.9f, 1f, frac) * 0.35f
                if (frac > 0.92f) {
                    // Squash flat just before touching the surface
                    drawOval(
                        palette.main.copy(alpha = alpha),
                        Offset(mouth.x - r * 1.5f, y - r * 0.6f), Size(r * 3f, r * 1.2f)
                    )
                } else {
                    drawOval(
                        palette.main.copy(alpha = alpha),
                        Offset(mouth.x - r * 0.8f, y - r * (1f + frac * 0.5f)),
                        Size(r * 1.6f, r * (2f + frac))
                    )
                }
                // Expanding ripple when this droplet lands
                if (frac > 0.9f) {
                    val ripple = (frac - 0.9f) / 0.1f
                    drawOval(
                        palette.main.copy(alpha = (1f - ripple) * 0.7f),
                        Offset(mouth.x - 4f - 12f * ripple, surfaceY - 2f - 2.5f * ripple),
                        Size(8f + 24f * ripple, 4f + 5f * ripple),
                        style = Stroke(2f)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Rem & Transmisi: two-piece brake disc (friction ring with vent slots,
// centre bell) gripped by a caliper arc; rotation slows at each grip
// with a few sparks at the contact patch.
// ---------------------------------------------------------------------------

@Composable
private fun BrakeAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("brake-disc", staticPhase = 0.2f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            // Angular speed dips to ~25% twice per loop while gripped.
            val discRotation = 720f * t - 43f * sin(4.0 * PI * t).toFloat()
            val gripCos = cos(4.0 * PI * t).toFloat()
            val sparkIntensity = ((gripCos - 0.5f) / 0.5f).coerceIn(0f, 1f)
            val center = Offset(118f, 62f)
            val radius = 42f
            // Friction ring and machined grooves
            drawCircle(palette.soft, radius, center)
            drawCircle(palette.ink, radius, center, style = Stroke(4f))
            drawCircle(palette.muted.copy(alpha = 0.7f), radius - 7f, center, style = Stroke(1.8f))
            drawCircle(palette.muted.copy(alpha = 0.7f), radius - 13f, center, style = Stroke(1.8f))
            // Curved vent slots sweeping with the disc
            for (k in 0 until 6) {
                drawArc(
                    palette.muted,
                    discRotation + k * 60f, 20f, false,
                    Offset(center.x - 30f, center.y - 30f), Size(60f, 60f),
                    style = Stroke(4.5f, cap = StrokeCap.Round)
                )
            }
            // Centre bell, lug nuts, hub
            drawCircle(palette.main.copy(alpha = 0.45f), 17f, center)
            drawCircle(palette.ink, 17f, center, style = Stroke(3f))
            for (k in 0 until 5) {
                val a = (discRotation + k * 72f) * (PI / 180.0).toFloat()
                drawCircle(palette.panel, 2.4f, polar(center, 11f, a))
            }
            drawCircle(palette.ink, 6f, center)
            drawCircle(palette.panel, 2.5f, center)

            // Caliper astride the right edge of the disc
            drawArc(
                palette.main, -40f, 80f, false,
                Offset(center.x - radius - 2f, center.y - radius - 2f),
                Size((radius + 2f) * 2f, (radius + 2f) * 2f),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )
            // Caliper bolts
            for (deg in listOf(-24f, 24f)) {
                val a = deg * (PI / 180.0).toFloat()
                drawCircle(palette.panel, 3f, polar(center, radius + 2f, a))
            }
            // Short sparks at the leading contact point while gripping
            if (sparkIntensity > 0f) {
                val a = (42.0 * PI / 180.0).toFloat()
                val contact = polar(center, radius + 5f, a)
                val lengths = listOf(9f, 14f, 10f, 15f)
                lengths.forEachIndexed { k, len ->
                    val sa = (55f + k * 28f) * (PI / 180.0).toFloat()
                    drawLine(
                        palette.main.copy(alpha = sparkIntensity),
                        contact,
                        Offset(contact.x + cos(sa) * len, contact.y + sin(sa) * len),
                        2.8f, StrokeCap.Round
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Servis AC Mobil: fan behind a vent grille blowing wavy cold airflow
// streams with travelling particles to the right.
// ---------------------------------------------------------------------------

@Composable
private fun AcAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("ac-fan", staticPhase = 0.3f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            val fanCenter = Offset(78f, 62f)
            // Housing
            drawRoundRect(
                palette.soft, Offset(28f, 28f), Size(100f, 68f), CornerRadius(16f)
            )
            drawRoundRect(
                palette.ink, Offset(28f, 28f), Size(100f, 68f), CornerRadius(16f),
                style = Stroke(3.5f)
            )
            // Fan ring and rotating blades
            drawCircle(palette.panel, 30f, fanCenter)
            drawCircle(palette.ink, 30f, fanCenter, style = Stroke(3f))
            for (k in 0 until 3) {
                withTransform({ rotate(t * 720f + k * 120f, fanCenter) }) {
                    drawOval(
                        palette.blue.copy(alpha = 0.85f),
                        Offset(fanCenter.x - 10f, fanCenter.y - 27f), Size(20f, 27f)
                    )
                }
            }
            drawCircle(palette.ink, 7f, fanCenter)
            drawCircle(palette.panel, 3f, fanCenter)
            // Grille bars over the fan
            for (dx in listOf(-20f, -10f, 0f, 10f, 20f)) {
                drawLine(
                    palette.muted.copy(alpha = 0.7f),
                    Offset(fanCenter.x + dx, fanCenter.y - 27f),
                    Offset(fanCenter.x + dx, fanCenter.y + 27f), 2f
                )
            }
            // Cold airflow: three wavy streams with travelling particles
            for (row in 0 until 3) {
                val baseY = 42f + row * 20f
                val phase = -t * (4.0 * PI).toFloat() + row * 1.3f
                val stream = Path().apply {
                    moveTo(140f, baseY + 5f * sin(140f * 0.09f + phase))
                    var x = 146f
                    while (x <= 246f) {
                        lineTo(x, baseY + 5f * sin(x * 0.09f + phase))
                        x += 6f
                    }
                }
                drawPath(stream, palette.blue.copy(alpha = 0.75f), style = Stroke(3f, cap = StrokeCap.Round))
                for (k in 0 until 3) {
                    val frac = (t * 1.5f + k / 3f + row * 0.13f) % 1f
                    val x = 142f + frac * 100f
                    val y = baseY + 5f * sin(x * 0.09f + phase)
                    drawCircle(palette.blue.copy(alpha = 1f - frac * 0.4f), 2.6f, Offset(x, y))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Modifikasi Mobil: parked car silhouette, headlight beams pulsing, a
// shine band sweeping the body, soft underglow.
// ---------------------------------------------------------------------------

@Composable
private fun ModificationAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("car-modification", staticPhase = 0.35f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            val pulse = 0.5f + 0.5f * sin(4.0 * PI * t).toFloat()
            // Underglow pool
            drawOval(
                palette.blue.copy(alpha = 0.20f + 0.10f * pulse),
                Offset(34f, 100f), Size(192f, 10f)
            )
            val body = Path().apply {
                moveTo(26f, 78f)
                quadraticTo(30f, bodyY0(54f), 62f, bodyY0(44f))
                quadraticTo(88f, bodyY0(27f), 116f, bodyY0(29f))
                quadraticTo(142f, bodyY0(31f), 160f, bodyY0(47f))
                quadraticTo(198f, bodyY0(52f), 222f, bodyY0(60f))
                quadraticTo(236f, bodyY0(66f), 234f, bodyY0(79f))
                lineTo(210f, bodyY0(79f))
                quadraticTo(192f, bodyY0(58f), 174f, bodyY0(79f))
                lineTo(86f, bodyY0(79f))
                quadraticTo(66f, bodyY0(58f), 42f, bodyY0(79f))
                close()
            }
            drawPath(body, palette.blue.copy(alpha = 0.28f))
            drawPath(body, palette.ink, style = Stroke(3.5f, join = StrokeJoin.Round))
            // Shine band sweeping across the body (clipped to the silhouette)
            clipPath(body) {
                val sweepX = -60f + (t % 1f) * 320f
                withTransform({
                    translate(sweepX, 0f)
                    rotate(18f, Offset.Zero)
                }) {
                    drawRect(palette.blue.copy(alpha = 0.22f), Offset(-18f, 0f), Size(36f, 120f))
                }
            }
            // Glasshouse
            val glass = Path().apply {
                moveTo(74f, bodyY0(42f)); lineTo(96f, bodyY0(32f))
                lineTo(118f, bodyY0(33f)); lineTo(140f, bodyY0(46f)); lineTo(88f, bodyY0(46f)); close()
            }
            drawPath(glass, palette.panel.copy(alpha = 0.85f))
            drawLine(palette.muted, Offset(118f, bodyY0(42f)), Offset(118f, bodyY0(60f)), 2.2f)
            // Headlight beam pulsing from the nose
            val beam = Path().apply {
                moveTo(230f, 60f); lineTo(254f, 50f); lineTo(254f, 74f); lineTo(230f, 70f); close()
            }
            drawPath(beam, palette.main.copy(alpha = 0.12f + 0.25f * pulse))
            drawCircle(palette.main.copy(alpha = 0.35f + 0.45f * pulse), 6f, Offset(228f, 64f))
            drawCircle(palette.ink, 3f, Offset(228f, 64f))
            // Parked wheels
            for (cx in listOf(66f, 192f)) {
                val c = Offset(cx, 84f)
                drawCircle(TireDark, 17f, c)
                drawCircle(palette.panel, 9f, c)
                drawCircle(palette.ink, 9f, c, style = Stroke(2.5f))
                drawCircle(palette.main, 3.5f, c)
            }
        }
    }
}

private fun bodyY0(y: Float): Float = y

// ---------------------------------------------------------------------------
// Body Repair & Cat: polishing pad travelling over a body panel with
// shine sparkles appearing where it passes.
// ---------------------------------------------------------------------------

@Composable
private fun BodyPaintAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("body-paint", staticPhase = 0.3f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            // Ground line and simple body panel silhouette
            drawLine(palette.muted.copy(alpha = 0.7f), Offset(16f, 108f), Offset(244f, 108f), 3.5f, StrokeCap.Round)
            val body = Path().apply {
                moveTo(28f, 84f)
                quadraticTo(32f, 56f, 66f, 46f)
                quadraticTo(94f, bodyY0(30f), 124f, bodyY0(32f))
                quadraticTo(152f, bodyY0(34f), 172f, bodyY0(52f))
                quadraticTo(206f, bodyY0(58f), 226f, bodyY0(66f))
                quadraticTo(234f, bodyY0(72f), 232f, bodyY0(86f))
                lineTo(212f, 86f)
                quadraticTo(192f, 62f, 174f, 86f)
                lineTo(88f, 86f)
                quadraticTo(66f, 62f, 46f, 86f)
                close()
            }
            drawPath(body, palette.blue.copy(alpha = 0.18f))
            drawPath(body, palette.ink, style = Stroke(3.5f, join = StrokeJoin.Round))
            drawLine(palette.muted.copy(alpha = 0.6f), Offset(58f, 76f), Offset(202f, 76f), 2.2f)

            // Polishing pad travelling left/right over the panel
            val padX = 128f + 52f * sin(2.0 * PI * t).toFloat()
            val padY = 60f + 7f * cos(4.0 * PI * t).toFloat()
            val padCenter = Offset(padX, padY)
            withTransform({ rotate(t * 720f, padCenter) }) {
                drawCircle(palette.main.copy(alpha = 0.9f), 16f, padCenter)
                drawCircle(palette.ink, 16f, padCenter, style = Stroke(3f))
                for (k in 0 until 3) {
                    val a = (k * 120f) * (PI / 180.0).toFloat()
                    drawCircle(palette.panel, 3f, polar(padCenter, 9f, a))
                }
            }
            drawCircle(palette.ink, 4f, padCenter)
            // Pad handle
            drawLine(palette.ink, Offset(padX - 4f, padY - 14f), Offset(padX + 10f, padY - 26f), 5f, StrokeCap.Round)

            // Shine sparkles at fixed panel points, strongest as pad passes
            val sparkPoints = listOf(Offset(72f, 48f), Offset(128f, 40f), Offset(184f, 54f))
            sparkPoints.forEachIndexed { idx, point ->
                val proximity = 1f - (kotlin.math.abs(padX - point.x) / 70f).coerceIn(0f, 1f)
                val twinkle = 0.5f + 0.5f * sin(2.0 * PI * t * 3.0 + idx * 2.1f).toFloat()
                val intensity = (proximity * twinkle).coerceIn(0f, 1f)
                if (intensity > 0.08f) {
                    val len = 4f + 6f * intensity
                    for (k in 0 until 4) {
                        val a = (k * PI / 2.0).toFloat()
                        drawLine(
                            palette.blue.copy(alpha = intensity),
                            Offset(point.x - cos(a) * len, point.y - sin(a) * len),
                            Offset(point.x + cos(a) * len, point.y + sin(a) * len),
                            2.4f, StrokeCap.Round
                        )
                    }
                }
            }
            // Wheels
            for (cx in listOf(66f, 192f)) {
                val c = Offset(cx, 92f)
                drawCircle(TireDark, 15f, c)
                drawCircle(palette.panel, 8f, c)
                drawCircle(palette.ink, 8f, c, style = Stroke(2.2f))
                drawCircle(palette.main, 3f, c)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Kelistrikan: plug slides into its socket, current dots run to the bulb,
// the bulb glows, then the plug pulls out again.
// ---------------------------------------------------------------------------

@Composable
private fun ElectricalAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("electrical-loop", staticPhase = 0.4f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            val move = smoothstep(0f, 0.16f, t) - smoothstep(0.80f, 0.95f, t)
            val glow = smoothstep(0.18f, 0.30f, t) - smoothstep(0.72f, 0.84f, t)
            val plugLeft = 90f + 14f * move
            val wireY = 66f

            // Battery: soft body, ink outline, + / - marks
            drawRoundRect(palette.soft, Offset(24f, 44f), Size(62f, 44f), CornerRadius(8f))
            drawRoundRect(palette.ink, Offset(24f, 44f), Size(62f, 44f), CornerRadius(8f), style = Stroke(3.5f))
            drawRoundRect(palette.main, Offset(34f, 36f), Size(13f, 9f), CornerRadius(3f))
            drawRoundRect(palette.main, Offset(63f, 36f), Size(13f, 9f), CornerRadius(3f))
            drawLine(palette.ink, Offset(39f, 60f), Offset(51f, 60f), 3f, StrokeCap.Round)
            drawLine(palette.ink, Offset(45f, 54f), Offset(45f, 66f), 3f, StrokeCap.Round)
            drawLine(palette.ink, Offset(64f, 60f), Offset(76f, 60f), 3f, StrokeCap.Round)

            // Wires (plug pins drawn before the socket so they slide behind it)
            drawLine(palette.ink, Offset(86f, wireY), Offset(plugLeft + 4f, wireY), 3f)
            drawLine(palette.ink, Offset(138f, wireY), Offset(210f, wireY), 3f)
            drawLine(palette.main, Offset(plugLeft + 22f, 60f), Offset(plugLeft + 34f, 60f), 3f, StrokeCap.Round)
            drawLine(palette.main, Offset(plugLeft + 22f, 72f), Offset(plugLeft + 34f, 72f), 3f, StrokeCap.Round)
            // Socket plate
            drawRoundRect(palette.soft, Offset(120f, 48f), Size(18f, 36f), CornerRadius(6f))
            drawRoundRect(palette.ink, Offset(120f, 48f), Size(18f, 36f), CornerRadius(6f), style = Stroke(3.5f))
            drawCircle(palette.panel, 3f, Offset(129f, 60f))
            drawCircle(palette.panel, 3f, Offset(129f, 72f))
            // Plug body
            drawRoundRect(
                if (move > 0.9f) palette.main else palette.ink,
                Offset(plugLeft, wireY - 9f), Size(22f, 18f), CornerRadius(6f)
            )

            // Current dots while connected
            if (glow > 0.02f) {
                for (k in 0 until 3) {
                    val frac = (t * 3f + k / 3f) % 1f
                    drawCircle(
                        palette.blue.copy(alpha = glow), 3.2f,
                        Offset(88f + frac * (plugLeft - 84f).coerceAtLeast(6f), wireY)
                    )
                    drawCircle(
                        palette.blue.copy(alpha = glow), 3.2f,
                        Offset(140f + frac * 68f, wireY)
                    )
                }
            }

            // Bulb with soft glow
            val bulbCenter = Offset(222f, 52f)
            if (glow > 0.02f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(palette.main.copy(alpha = 0.5f * glow), palette.main.copy(alpha = 0f)),
                        center = bulbCenter,
                        radius = 36f
                    ),
                    radius = 36f,
                    center = bulbCenter
                )
            }
            drawCircle(palette.main.copy(alpha = 0.8f * glow), 20f, bulbCenter)
            drawCircle(palette.ink, 20f, bulbCenter, style = Stroke(3.5f))
            val filament = Path().apply {
                moveTo(211f, 57f); lineTo(216f, 47f); lineTo(222f, 55f); lineTo(228f, 47f); lineTo(233f, 57f)
            }
            drawPath(
                filament,
                if (glow > 0.4f) palette.panel else palette.muted,
                style = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawRoundRect(palette.main, Offset(213f, 70f), Size(18f, 12f), CornerRadius(3f))
        }
    }
}

// ---------------------------------------------------------------------------
// Kaki-kaki: side-profile car whose front wheel rolls over a travelling
// speed bump; the body lifts less than the wheel so the strut coil
// compresses, and the tyre stays planted on the bump surface.
// ---------------------------------------------------------------------------

@Composable
private fun SuspensionAnimation(palette: AnimPalette, modifier: Modifier = Modifier) {
    val clock = rememberAnimClock("suspension", staticPhase = 0.5f)
    Canvas(modifier) {
        val t = clock.current
        withDesign {
            val roadY = 112f
            val wheelX = 86f
            val wheelRadius = 30f
            val bumpCenterX = 275f - t * 310f
            val bumpProfile = if (bumpCenterX in 36f..136f) {
                sin(PI * ((bumpCenterX - 36f) / 100f)).toFloat().coerceAtLeast(0f)
            } else 0f
            val lift = 17f * bumpProfile
            val wheelCenter = Offset(wheelX, roadY - wheelRadius - lift)
            val bodyLift = lift * 0.5f
            fun bodyY(y: Float) = y - bodyLift

            // Road, travelling dashes, and the bump hump
            drawLine(palette.muted.copy(alpha = 0.7f), Offset(6f, roadY), Offset(254f, roadY), 3.5f, StrokeCap.Round)
            val dashOffset = (t * 310f) % 44f
            var dashX = 10f - dashOffset
            while (dashX < 254f) {
                drawLine(palette.muted, Offset(dashX, roadY), Offset(dashX + 20f, roadY), 3.5f, StrokeCap.Round)
                dashX += 44f
            }
            if (bumpCenterX in -30f..290f) {
                val hump = Path().apply {
                    moveTo(bumpCenterX - 26f, roadY)
                    quadraticTo(bumpCenterX, roadY - 20f * bumpProfile.coerceAtLeast(0.1f), bumpCenterX + 26f, roadY)
                    close()
                }
                drawPath(hump, palette.muted.copy(alpha = 0.45f))
                drawPath(hump, palette.ink.copy(alpha = 0.7f), style = Stroke(2.2f))
            }

            // Strut + coil wraps (drawn before body/wheel so joints tuck under)
            val strutTop = Offset(wheelX + 20f, bodyY(52f))
            val strutBottom = Offset(wheelX, wheelCenter.y - 6f)
            drawLine(palette.ink, strutTop, strutBottom, 4f, StrokeCap.Round)
            val strutDx = strutBottom.x - strutTop.x
            val strutDy = strutBottom.y - strutTop.y
            val strutLen = kotlin.math.sqrt(strutDx * strutDx + strutDy * strutDy).coerceAtLeast(1f)
            val perpX = -strutDy / strutLen
            val perpY = strutDx / strutLen
            for (i in 1..4) {
                val frac = i / 5f
                val cxp = strutTop.x + strutDx * frac
                val cyp = strutTop.y + strutDy * frac
                drawLine(
                    palette.main,
                    Offset(cxp - perpX * 9f, cyp - perpY * 9f),
                    Offset(cxp + perpX * 9f, cyp + perpY * 9f),
                    3.2f, StrokeCap.Round
                )
            }

            // Car body side silhouette with a proper wheel arch cut-out
            val body = Path().apply {
                moveTo(30f, bodyY(58f))
                quadraticTo(30f, bodyY(38f), 58f, bodyY(28f))
                quadraticTo(84f, bodyY(21f), 110f, bodyY(24f))
                quadraticTo(134f, bodyY(31f), 154f, bodyY(41f))
                quadraticTo(184f, bodyY(45f), 200f, bodyY(50f))
                quadraticTo(206f, bodyY(54f), 204f, bodyY(62f))
                lineTo(124f, bodyY(62f))
                quadraticTo(wheelX, bodyY(30f), 50f, bodyY(62f))
                close()
            }
            drawPath(body, palette.soft.copy(alpha = 0.75f))
            drawPath(body, palette.ink, style = Stroke(3.5f, join = StrokeJoin.Round))
            // Window glass and a door shut line
            val glass = Path().apply {
                moveTo(76f, bodyY(31f)); lineTo(106f, bodyY(30f))
                lineTo(126f, bodyY(41f)); lineTo(84f, bodyY(41f)); close()
            }
            drawPath(glass, palette.panel.copy(alpha = 0.85f))
            drawLine(
                palette.muted,
                Offset(120f, bodyY(42f)), Offset(120f, bodyY(60f)), 2.2f
            )

            // Wheel: dark tyre, pale rim, five rotating spokes
            drawCircle(TireDark, wheelRadius, wheelCenter)
            drawCircle(palette.panel, wheelRadius - 11f, wheelCenter)
            drawCircle(palette.ink, wheelRadius - 11f, wheelCenter, style = Stroke(3f))
            val rotation = t * 720f
            for (k in 0 until 5) {
                val a = (rotation + k * 72f) * (PI / 180.0).toFloat()
                drawLine(
                    palette.ink,
                    Offset(wheelCenter.x - cos(a) * 4f, wheelCenter.y - sin(a) * 4f),
                    polar(wheelCenter, wheelRadius - 13f, a),
                    3.5f, StrokeCap.Round
                )
            }
            drawCircle(palette.ink, 5.5f, wheelCenter)
            drawCircle(palette.panel, 2f, wheelCenter)
        }
    }
}
