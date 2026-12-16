package com.rajawalimotor.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.rajawalimotor.app.designsystem.RajawaliLogoArt
import kotlin.math.PI
import kotlin.math.sin

private val LoadingBackground = Color(0xFF000000)
private val LoadingRed = Color(0xFFEE0015)
private val LoadingBlue = Color(0xFF0053AF)

/**
 * Animated launch/loading screen shown over the app while it starts.
 *
 * The background matches `windowSplashScreenBackground` in styles.xml, so the
 * system splash hands over seamlessly. The wide logo lockup is drawn as pure
 * vector art ([RajawaliLogoArt]) inside a box with the artwork's own
 * 2172x724 aspect ratio, horizontally inset from the screen edges: unlike the
 * system splash icon (shown inside a circular mask), nothing here can be
 * cropped. The logo glows and sheens via its artwork animation, scales/fades
 * in on entry, and a red-to-blue segment sweeps the loading bar below it.
 * With motion disabled everything is drawn in its calm static state.
 */
@Composable
internal fun RajawaliAnimatedLoadingScreen(motionEnabled: Boolean, modifier: Modifier = Modifier) {
    val entrance = remember { Animatable(if (motionEnabled) 0f else 1f) }
    LaunchedEffect(motionEnabled) {
        if (motionEnabled) {
            entrance.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        }
    }

    val transition = rememberInfiniteTransition(label = "rajawali-loading")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "loading-bar-sweep"
    )

    Box(
        modifier
            .background(LoadingBackground)
            .semantics { contentDescription = "Memuat NEW RAJAWALI MOTOR" },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(30.dp),
            modifier = Modifier.graphicsLayer {
                val p = entrance.value
                scaleX = .72f + .28f * p
                scaleY = .72f + .28f * p
                alpha = p
            }
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                // 2172x724 artwork aspect: the lockup fits the box exactly and
                // is never clipped, unlike a wide bitmap in the splash mask.
                val logoWidth = min(maxWidth, 320.dp)
                RajawaliLogoArt(
                    modifier = Modifier
                        .width(logoWidth)
                        .aspectRatio(2172f / 724f),
                    textColor = Color.White,
                    animate = motionEnabled
                )
            }

            Canvas(Modifier.size(width = 168.dp, height = 4.dp)) {
                val h = size.height
                drawRoundRect(
                    color = Color.White.copy(alpha = .14f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(h / 2f, h / 2f)
                )
                val segmentWidth = size.width * .34f
                val phase = if (motionEnabled) sweep else .5f
                val x = -segmentWidth + phase * (size.width + segmentWidth)
                clipRect(0f, 0f, size.width, size.height) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(LoadingRed, LoadingBlue),
                            startX = x,
                            endX = x + segmentWidth
                        ),
                        topLeft = Offset(x, 0f),
                        size = Size(segmentWidth, h),
                        cornerRadius = CornerRadius(h / 2f, h / 2f)
                    )
                }
            }

            val labelAlpha = if (motionEnabled) {
                .45f + .3f * (.5f + .5f * sin((sweep * 2f * PI).toFloat()))
            } else {
                .65f
            }
            Text(
                text = "MEMUAT",
                color = Color(0xFFC9CCD1).copy(alpha = labelAlpha),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp
            )
        }
    }
}
