package com.rajawalimotor.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajawalimotor.app.R
import com.rajawalimotor.app.designsystem.Muted
import com.rajawalimotor.app.designsystem.RajawaliMotionEnabled
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

private val PoppinsTitle = FontFamily(Font(R.font.poppins_bold_italic, FontWeight.Bold, FontStyle.Italic))
private val PoppinsBody = FontFamily(Font(R.font.poppins_medium, FontWeight.Medium))

// Red and blue taken from the New Rajawali Motor logo.
private val LogoRed = Color(0xFFEE0015)
private val LogoBlue = Color(0xFF0050A8)

private const val CAR_SLIDE_MS = 5000L
private const val AD_SLIDE_MS = 3500L

/** Home billboard: the car plays first, then one slide per advertised product, on a loop. */
@Composable
internal fun HeroAdBanner(
    onBook: () -> Unit,
    onOpenAd: (String) -> Unit
) {
    val slideCount = productAds.size + 1
    var slide by rememberSaveable { mutableIntStateOf(0) }
    // Reduced motion or a paused activity stops the rotation; the dots still work.
    val autoPlay = RajawaliMotionEnabled && rememberResumed()
    LaunchedEffect(slide, autoPlay) {
        if (autoPlay) {
            delay(if (slide == 0) CAR_SLIDE_MS else AD_SLIDE_MS)
            slide = (slide + 1) % slideCount
        }
    }

    val backdropPhase = rememberInfiniteTransition(label = "hero-backdrop").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "hero-backdrop-phase"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101216)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawWorkshopBackdrop(if (autoPlay) backdropPhase.value else .25f) }
                .padding(12.dp)
        ) {
            AnimatedContent(
                targetState = slide,
                transitionSpec = {
                    (slideInHorizontally(tween(450)) { it / 3 } + fadeIn(tween(450))) togetherWith
                        (slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(300)))
                },
                label = "hero-ad-slide",
                modifier = Modifier.fillMaxWidth().height(112.dp)
            ) { target ->
                val ad = productAds.getOrNull(target - 1)
                if (ad == null) {
                    CarSlide(Modifier.fillMaxSize())
                } else {
                    AdSlide(ad, onClick = { onOpenAd(ad.serviceId) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Rawat kendaraan, jalan lebih tenang.",
                        fontFamily = PoppinsBody,
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = Color(0xFFC9CCD1)
                    )
                    Surface(
                        onClick = onBook,
                        shape = RoundedCornerShape(10.dp),
                        color = LogoRed,
                        contentColor = Color.White
                    ) {
                        Row(
                            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Booking servis", fontFamily = PoppinsTitle, fontStyle = FontStyle.Italic, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(slideCount) { index ->
                        val dotWidth by animateDpAsState(if (index == slide) 14.dp else 5.dp, label = "hero-dot")
                        Box(Modifier.clickable { slide = index }.padding(horizontal = 2.dp, vertical = 8.dp)) {
                            Box(
                                Modifier
                                    .size(width = dotWidth, height = 5.dp)
                                    .clip(CircleShape)
                                    .background(if (index == slide) LogoRed else Color.White.copy(alpha = .35f))
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Slides an element up and fades it in once [time] passes [delaySeconds]. */
private fun Modifier.reveal(time: () -> Float, delaySeconds: Float): Modifier = graphicsLayer {
    val progress = FastOutSlowInEasing.transform(((time() - delaySeconds) / .45f).coerceIn(0f, 1f))
    alpha = progress
    translationX = (1f - progress) * -18.dp.toPx()
}

@Composable
private fun AdSlide(ad: ProductAd, onClick: () -> Unit) {
    val motionEnabled = RajawaliMotionEnabled
    val clock = remember(ad.title) { Animatable(if (motionEnabled) 0f else 2f) }
    LaunchedEffect(ad.title, motionEnabled) {
        if (motionEnabled) clock.animateTo(2f, tween(2000, easing = LinearEasing))
    }
    val time = { clock.value }

    Row(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f).padding(PaddingValues(start = 4.dp))) {
            Box(
                Modifier
                    .reveal(time, .05f)
                    .clip(RoundedCornerShape(50))
                    .background(LogoBlue)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("PRODUK BENGKEL", color = Color.White, fontFamily = PoppinsBody, fontSize = 8.sp, lineHeight = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = .8.sp)
            }
            Spacer(Modifier.height(3.dp))
            Text(
                ad.title,
                modifier = Modifier.reveal(time, .2f),
                color = Color.White,
                fontFamily = PoppinsTitle,
                fontStyle = FontStyle.Italic,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            // Speed line under the title, echoing the logo.
            Box(
                Modifier
                    .size(width = 72.dp, height = 3.dp)
                    .graphicsLayer {
                        scaleX = FastOutSlowInEasing.transform(((time() - .4f) / .5f).coerceIn(0f, 1f))
                        transformOrigin = TransformOrigin(0f, .5f)
                    }
                    .background(Brush.horizontalGradient(listOf(LogoRed, LogoRed, Color.Transparent)))
            )
            Spacer(Modifier.height(3.dp))
            Text(ad.note, modifier = Modifier.reveal(time, .5f), color = Color(0xFFD5DAE4), fontFamily = PoppinsBody, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Lihat layanan ›", modifier = Modifier.reveal(time, .65f), color = Color(0xFF6FB1FF), fontFamily = PoppinsBody, fontWeight = FontWeight.Medium, fontSize = 9.5.sp, lineHeight = 14.sp)
        }
        ProductAdAnimation(
            ad.serviceId,
            Modifier
                .size(width = 150.dp, height = 90.dp)
                .graphicsLayer {
                    val progress = (time() / .6f).coerceIn(0f, 1f)
                    // Small overshoot so the product "lands" on its spot.
                    val pop = .7f + .3f * progress + .12f * sin(progress * 3.1416f)
                    scaleX = pop
                    scaleY = pop
                    alpha = progress
                }
        )
    }
}

@Composable
private fun CarSlide(modifier: Modifier = Modifier) {
    val motionEnabled = RajawaliMotionEnabled
    // Drive in from the left each time the car slide appears.
    val entrance = remember { Animatable(if (motionEnabled) -1f else 0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
    }
    val transition = rememberInfiniteTransition(label = "hero-car-motion")
    val wheel by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "hero-wheel-rotation"
    )
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hero-car-float"
    )
    val highlight = Color(0xFFFF3B4B)
    val red = LogoRed
    val outline = Color(0xFFC9CCD1)

    Box(modifier) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = entrance.value * size.width }
        ) {
            // Design space covers only the car and its road, so it fills the stage.
            val unit = min(size.width / 340f, size.height / 135f)
            val left = (size.width - 340f * unit) / 2f
            val top = (size.height - 135f * unit) / 2f
            val lift = if (motionEnabled) bob else 0f
            withTransform({
                translate(left, top - 40f * unit)
                scale(unit, unit, pivot = Offset.Zero)
            }) {
                // Soft contact shadow on the workshop floor.
                drawOval(Color.Black.copy(alpha = .55f), Offset(48f, 152f), Size(264f, 20f))
                withTransform({ translate(0f, -lift) }) {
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
                    drawPath(body, Brush.linearGradient(listOf(highlight, red), Offset(90f, 50f), Offset(245f, 150f)))
                    drawPath(body, outline.copy(alpha = .6f), style = Stroke(width = 1.4f))
                    // Blue racing stripe, the second logo colour.
                    drawLine(LogoBlue, Offset(48f, 114f), Offset(300f, 114f), 7f)
                    drawLine(Color.White, Offset(52f, 121f), Offset(296f, 121f), 1.6f)
                    val rearWindow = Path().apply {
                        moveTo(121f, 84f)
                        lineTo(143f, 60f)
                        cubicTo(149f, 55f, 156f, 53f, 166f, 53f)
                        lineTo(174f, 53f)
                        lineTo(174f, 84f)
                        close()
                    }
                    val frontWindow = Path().apply {
                        moveTo(181f, 53f)
                        lineTo(205f, 53f)
                        cubicTo(220f, 57f, 230f, 69f, 241f, 84f)
                        lineTo(181f, 84f)
                        close()
                    }
                    drawPath(rearWindow, Color(0xFF19232C))
                    drawPath(frontWindow, Color(0xFF19232C))
                    drawLine(Color.White.copy(alpha = .8f), Offset(178f, 88f), Offset(178f, 126f), 1.2f)
                    drawRoundRect(Color.White, Offset(296f, 108f), Size(7f, 11f), CornerRadius(3f))
                    drawRoundRect(Color.White, Offset(37f, 108f), Size(7f, 12f), CornerRadius(3f))
                }
                listOf(101f, 258f).forEach { wheelX ->
                    val center = Offset(wheelX, 134f)
                    drawCircle(Color(0xFF090B0F), 29f, center)
                    drawCircle(Color(0xFF5B6068), 21f, center, style = Stroke(width = 2f))
                    repeat(6) { spoke ->
                        val angle = Math.toRadians(((if (motionEnabled) wheel else 0f) + spoke * 60f).toDouble())
                        val x = cos(angle).toFloat()
                        val y = sin(angle).toFloat()
                        drawLine(
                            Color(0xFFB8BDC3),
                            Offset(center.x + x * 5f, center.y + y * 5f),
                            Offset(center.x + x * 16f, center.y + y * 16f),
                            strokeWidth = 2.4f
                        )
                    }
                    drawCircle(Color.White, 4f, center)
                }
            }
        }
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = .55f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(LogoRed))
            Spacer(Modifier.width(5.dp))
            Text("SIAP MELAYANI", color = Color.White, fontFamily = PoppinsBody, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .4.sp)
        }
    }
}
