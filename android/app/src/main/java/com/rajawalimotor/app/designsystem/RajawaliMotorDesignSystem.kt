package com.rajawalimotor.app.designsystem

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rajawalimotor.app.AppLanguage
import com.rajawalimotor.app.ProvideAppLanguage
import com.rajawalimotor.app.R
import com.rajawalimotor.app.Text
import java.util.Locale

private data class RajawaliMotorPalette(
    val brandRed: Color,
    val deepRed: Color,
    val paleRed: Color,
    val ink: Color,
    val muted: Color,
    val page: Color,
    val panel: Color,
    val panelSoft: Color,
    val success: Color,
    val successSurface: Color,
    val warning: Color,
    val warningSurface: Color,
    val danger: Color,
    val dangerSurface: Color,
    val info: Color,
    val infoSurface: Color,
    val blue: Color,
    val blueSecondary: Color,
    val blueDeep: Color,
    val brandOrange: Color,
    val orangeDeep: Color
)

// NEW RAJAWALI MOTOR primitives: pure black surfaces with racing red accent.
private val RajawaliAbyss = Color(0xFF000000)
private val RajawaliForest = Color(0xFF141414)
private val RajawaliEvergreen = Color(0xFF1C1C1C)
private val RajawaliPale = Color(0xFFFFFFFF)
private val RajawaliAccent = Color(0xFFE00027)
private val RajawaliHighlight = Color(0xFFFF3355)
private val RajawaliTextMuted = Color(0xFFA3A3A3)
private val RajawaliOnAccent = Color(0xFFFFFFFF)

// Orange tokens remain defined for compatibility but are no longer used by
// the floating header, bottom navigation, or admin selected chips (dark
// premium surfaces with blue #1677FF accent instead).
private val RajawaliOrange = Color(0xFFF26B1D)
private val RajawaliOrangeDeep = Color(0xFFD9540A)

// Dark premium floating chrome (header + customer downbar).
internal val RajawaliPremiumDark = Color(0xFF141414)
internal val RajawaliPremiumDarkAlt = Color(0xFF1C1C1C)
internal val RajawaliPremiumBorder = Color(0xFF292929)
internal val RajawaliPremiumBlue = Color(0xFF1677FF)

private val DarkRajawaliMotorPalette = RajawaliMotorPalette(
    brandRed = RajawaliAccent,
    deepRed = RajawaliPale,
    paleRed = RajawaliEvergreen,
    ink = RajawaliPale,
    muted = RajawaliTextMuted,
    page = RajawaliAbyss,
    panel = RajawaliForest,
    panelSoft = RajawaliEvergreen,
    success = Color(0xFF22C55E),
    successSurface = Color(0xFF0B2E1D),
    warning = Color(0xFFF59E0B),
    warningSurface = Color(0xFF33270A),
    danger = Color(0xFFFF6B6B),
    dangerSurface = Color(0xFF3A1517),
    info = Color(0xFF1677FF),
    infoSurface = Color(0xFF0A2547),
    blue = Color(0xFF1677FF),
    blueSecondary = Color(0xFF258BFF),
    blueDeep = Color(0xFF0B3D91),
    brandOrange = RajawaliOrange,
    orangeDeep = RajawaliOrangeDeep
)

private val LightRajawaliMotorPalette = RajawaliMotorPalette(
    // Racing red darkened slightly so small text/icons stay legible on white.
    brandRed = Color(0xFFC40023),
    deepRed = Color(0xFF111111),
    paleRed = Color(0xFFF5F5F5),
    ink = Color(0xFF111111),
    muted = Color(0xFF6B7280),
    page = Color(0xFFFFFFFF),
    panel = Color(0xFFFFFFFF),
    panelSoft = Color(0xFFF5F5F5),
    success = Color(0xFF15803D),
    successSurface = Color(0xFFE8F5EE),
    warning = Color(0xFFB45309),
    warningSurface = Color(0xFFFEF3C7),
    danger = Color(0xFFDC2626),
    dangerSurface = Color(0xFFFEE2E2),
    info = Color(0xFF0B3D91),
    infoSurface = Color(0xFFEAF2FD),
    blue = Color(0xFF1677FF),
    blueSecondary = Color(0xFF258BFF),
    blueDeep = Color(0xFF0B3D91),
    brandOrange = RajawaliOrange,
    orangeDeep = RajawaliOrangeDeep
)

private val LocalRajawaliMotorPalette = staticCompositionLocalOf { DarkRajawaliMotorPalette }
private val LocalHmMotionEnabled = staticCompositionLocalOf { true }

internal val BrandRed: Color @Composable get() = LocalRajawaliMotorPalette.current.brandRed
internal val BrandHighlight: Color @Composable get() = RajawaliHighlight
internal val DeepRed: Color @Composable get() = LocalRajawaliMotorPalette.current.deepRed
internal val PaleRed: Color @Composable get() = LocalRajawaliMotorPalette.current.paleRed
internal val Ink: Color @Composable get() = LocalRajawaliMotorPalette.current.ink
internal val Muted: Color @Composable get() = LocalRajawaliMotorPalette.current.muted
internal val Page: Color @Composable get() = LocalRajawaliMotorPalette.current.page
internal val Panel: Color @Composable get() = LocalRajawaliMotorPalette.current.panel
internal val PanelSoft: Color @Composable get() = LocalRajawaliMotorPalette.current.panelSoft
internal val SuccessTint: Color @Composable get() = LocalRajawaliMotorPalette.current.success
internal val SuccessSurface: Color @Composable get() = LocalRajawaliMotorPalette.current.successSurface
internal val DangerTint: Color @Composable get() = LocalRajawaliMotorPalette.current.danger
internal val WarningTint: Color @Composable get() = LocalRajawaliMotorPalette.current.warning
internal val BlueAccent: Color @Composable get() = LocalRajawaliMotorPalette.current.blue
internal val BlueSecondary: Color @Composable get() = LocalRajawaliMotorPalette.current.blueSecondary
internal val BlueDeep: Color @Composable get() = LocalRajawaliMotorPalette.current.blueDeep
internal val BrandOrange: Color @Composable get() = LocalRajawaliMotorPalette.current.brandOrange
internal val OrangeDeep: Color @Composable get() = LocalRajawaliMotorPalette.current.orangeDeep
internal val RajawaliMotionEnabled: Boolean @Composable get() = LocalHmMotionEnabled.current

private val LocalStatusColors = staticCompositionLocalOf {
    DarkRajawaliMotorPalette
}

private val DmSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_bold, FontWeight.Bold)
)
private val Manrope = FontFamily(Font(R.font.manrope_bold, FontWeight.Bold))

internal object RajawaliSpacing {
    val xSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val xLarge = 24.dp
}

internal object RajawaliShapes {
    val control = RoundedCornerShape(12.dp)
    val card = RoundedCornerShape(18.dp)
    val prominentCard = RoundedCornerShape(24.dp)
    val pill = CircleShape
}

@Composable
internal fun RajawaliMotorTheme(
    isDark: Boolean,
    language: AppLanguage = AppLanguage.INDONESIAN,
    content: @Composable () -> Unit
) {
    val palette = if (isDark) DarkRajawaliMotorPalette else LightRajawaliMotorPalette
    val context = LocalContext.current
    val motionEnabled = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
    val colorScheme: ColorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.brandRed,
            onPrimary = RajawaliOnAccent,
            secondary = palette.deepRed,
            onSecondary = RajawaliAbyss,
            background = palette.page,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.panelSoft,
            onSurfaceVariant = palette.muted,
            primaryContainer = palette.paleRed,
            onPrimaryContainer = RajawaliPale,
            error = palette.danger,
            onError = RajawaliAbyss,
            outline = RajawaliTextMuted,
            outlineVariant = Color(0xFF292929)
        )
    } else {
        lightColorScheme(
            primary = palette.brandRed,
            onPrimary = RajawaliPale,
            secondary = palette.deepRed,
            onSecondary = RajawaliPale,
            background = palette.page,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.panelSoft,
            onSurfaceVariant = palette.muted,
            primaryContainer = palette.paleRed,
            onPrimaryContainer = palette.ink,
            error = palette.danger,
            onError = Color.White,
            outline = RajawaliEvergreen.copy(alpha = .45f),
            outlineVariant = RajawaliEvergreen.copy(alpha = .18f)
        )
    }

    ProvideAppLanguage(language) {
        CompositionLocalProvider(
            LocalRajawaliMotorPalette provides palette,
            LocalStatusColors provides palette,
            LocalHmMotionEnabled provides motionEnabled
        ) {
            MaterialTheme(colorScheme = colorScheme, typography = RajawaliTypography, content = content)
        }
    }
}

private val RajawaliTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = Manrope, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = DmSans, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = DmSans, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = DmSans),
        bodyMedium = base.bodyMedium.copy(fontFamily = DmSans),
        bodySmall = base.bodySmall.copy(fontFamily = DmSans),
        labelLarge = base.labelLarge.copy(fontFamily = DmSans, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = DmSans, fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontFamily = DmSans, fontWeight = FontWeight.Medium)
    )
}

@Composable
internal fun RajawaliStatusBadge(status: String, modifier: Modifier = Modifier) {
    val palette = LocalStatusColors.current
    val normalized = status.lowercase(Locale.ROOT)
    val (foreground, container) = when {
        listOf("batal", "ditolak", "declined", "failed", "void").any(normalized::contains) ->
            palette.danger to palette.dangerSurface
        listOf("tunggu", "pending", "belum dibayar", "unpaid").any(normalized::contains) ->
            palette.warning to palette.warningSurface
        listOf("selesai", "dibayar", "lunas", "paid", "approved").any(normalized::contains) ->
            palette.success to palette.successSurface
        else -> palette.info to palette.infoSurface
    }
    Surface(modifier = modifier, shape = RajawaliShapes.pill, color = container) {
        Text(
            status,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = foreground,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun RajawaliEmptyState(
    title: String,
    detail: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RajawaliShapes.card,
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(RajawaliSpacing.xLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RajawaliSpacing.small)
        ) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
            if (!detail.isNullOrBlank()) {
                Text(detail, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            if (action != null && onAction != null) {
                Button(onClick = onAction) { Text(action) }
            }
        }
    }
}

@Composable
internal fun RajawaliErrorState(
    message: String,
    modifier: Modifier = Modifier
) {
    Text(
        message,
        modifier = modifier.padding(vertical = RajawaliSpacing.small),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun RajawaliLoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(RajawaliSpacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        Text(message, color = Muted, style = MaterialTheme.typography.bodyMedium)
        Card(
            shape = RajawaliShapes.card,
            colors = CardDefaults.cardColors(containerColor = Panel)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(RajawaliSpacing.large),
                verticalArrangement = Arrangement.spacedBy(RajawaliSpacing.small)
            ) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .fillMaxWidth(if (index == 2) .55f else 1f)
                            .height(if (index == 0) 16.dp else 10.dp)
                            .background(PanelSoft, RajawaliShapes.control)
                    )
                }
            }
        }
    }
}

/**
 * The one text-field style for the whole app: 12dp rounded corners, at least
 * 44dp tall, slimmer 14sp default text, theme container colours and a blue
 * focused border/label. The parameter list mirrors Material3's
 * OutlinedTextField so existing call sites migrate by name alone. Only the
 * DEFAULT text style changed; explicit call-site styles are untouched.
 */
@Composable
internal fun RajawaliTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 18.sp),
    interactionSource: MutableInteractionSource? = null
) {
    val blue = BlueAccent
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 44.dp),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = blue,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            disabledBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .12f),
            errorBorderColor = MaterialTheme.colorScheme.error,
            focusedLabelColor = blue,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            cursorColor = blue,
            errorCursorColor = MaterialTheme.colorScheme.error
        )
    )
}

@Composable
internal fun RajawaliPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier,
        shape = RajawaliShapes.control
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                // Button is disabled while loading, so onPrimary sits on the
                // disabled container; primary stays visible in both themes.
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Text(text)
        }
    }
}

@Composable
internal fun RajawaliSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RajawaliShapes.control
    ) {
        Text(text)
    }
}

@Composable
internal fun RajawaliSkeleton(
    modifier: Modifier = Modifier,
    lines: Int = 3
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(RajawaliSpacing.small)
    ) {
        repeat(lines) { index ->
            Box(
                Modifier
                    .fillMaxWidth(if (index == lines - 1) .58f else 1f)
                    .height(if (index == 0) 18.dp else 11.dp)
                    .background(PanelSoft, RajawaliShapes.control)
            )
        }
    }
}

@Composable
internal fun RajawaliMoneyText(
    amount: String,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = amount,
        modifier = modifier,
        color = if (prominent) BrandRed else Ink,
        style = if (prominent) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.bodyMedium
        },
        fontWeight = if (prominent) FontWeight.Black else FontWeight.SemiBold,
        textAlign = textAlign
    )
}

/**
 * Official complete NEW RAJAWALI MOTOR logo (eagle emblem + integrated
 * typography as one asset, proportions preserved). Light surfaces use the
 * supplied artwork unmodified; the pure-black dark surface uses the derived
 * white-wordmark variant (same shapes, only black wordmark pixels recolored).
 */
@Composable
internal fun RajawaliLogo(modifier: Modifier = Modifier, forceLightVariant: Boolean = false) {
    // rajawali_logo_dark is the white-wordmark (light-text) variant of the
    // same artwork; forceLightVariant selects it on dark surfaces such as
    // the dark premium header without touching the artwork itself.
    // Note: no internal padding is applied — the Image fills the caller's
    // bounds (Fit), so an aspect-ratio-correct caller box aligns exactly
    // with the PNG bounds. The Box itself is unclipped so the halo can
    // bleed slightly past those bounds (see below).
    val isDarkSurface = forceLightVariant || MaterialTheme.colorScheme.background == Color.Black
    val motionEnabled = RajawaliMotionEnabled
    val transition = if (motionEnabled) rememberInfiniteTransition(label = "rajawali-logo-shine") else null
    val sweepState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3800
                    0f at 0
                    1f at 1700
                    1f at 3800
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "logo-shine-sweep"
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    val painter = painterResource(
        if (isDarkSurface) R.drawable.rajawali_logo_dark else R.drawable.rajawali_logo
    )
    // NOTE: this Box intentionally does NOT clipToBounds(). The previous
    // outer clip hard-truncated the blurred halo at the logo box edges,
    // making it read as a solid block on some sides. The halo copy below is
    // scaled up slightly (graphicsLayer overscan) so its blur bleeds past
    // the logo bounds instead of being cut at them; clipping is left to the
    // nearest clipping ancestor (e.g. the floating header's rounded shape).
    // The shine sweep further down remains confined to the logo alpha by
    // its own drawWithContent + BlendMode.SrcIn, and animates in the draw
    // phase only (no recomposition).
    Box(modifier) {
        // Soft blue glow: a blue-tinted copy of the same artwork behind the
        // main image. Blurring the silhouette means the glow only halo-es
        // around opaque logo pixels; transparent PNG areas stay clean.
        // API 31+ uses a real blur at a softened alpha (0.35, previously
        // 0.55). API 24-30 has no RenderEffect blur, so it falls back to a
        // static tinted copy at a much lower alpha (0.18) instead of
        // showing nothing at all.
        val haloBlurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.1f
                    scaleY = 1.1f
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .then(if (haloBlurSupported) Modifier.blur(10.dp) else Modifier)
                .alpha(if (haloBlurSupported) 0.35f else 0.18f),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(Color(0xFF5B9DFF), BlendMode.SrcIn)
        )
        // Shine confined to the logo alpha: drawWithContent draws the main
        // image first, then paints the moving band with BlendMode.SrcIn,
        // which keeps source pixels only where the destination (the logo
        // itself, drawn in this inner layer) already has alpha. The band
        // therefore never sweeps across transparent PNG areas. The glow
        // copy above lives outside this layer, so the shine does not paint
        // over the halo either.
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (motionEnabled) {
                        Modifier.drawWithContent {
                            drawContent()
                            val sweep = sweepState.value
                            val bandWidth = size.width * 0.5f
                            // Band travels left -> right over the logo.
                            val bandX = sweep * (size.width + bandWidth) - bandWidth
                            withTransform({ rotate(-16f, center) }) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.28f),
                                            Color.Transparent
                                        ),
                                        startX = bandX,
                                        endX = bandX + bandWidth
                                    ),
                                    topLeft = Offset(bandX, -size.height * 0.3f),
                                    size = androidx.compose.ui.geometry.Size(
                                        bandWidth,
                                        size.height * 1.6f
                                    ),
                                    blendMode = BlendMode.SrcIn
                                )
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Image(
                painter = painter,
                contentDescription = "NEW RAJAWALI MOTOR",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

/**
 * Logo + tagline lockup. The PNG is 2172x724 (aspect 3.0); measured on the
 * artwork, the "RAJAWALI MOTOR" brand text spans x 33.1%..98.1% of the width
 * with its baseline at y 62.7% of the height. The tagline is overlaid in the
 * transparent area just below that baseline, centred on the brand-text span.
 * [RajawaliLogo] applies no internal padding (Box clip + Image Fit), so when
 * the caller box uses the PNG aspect ratio, Fit fills it exactly and these
 * offsets align to the actual image bounds.
 */
@Composable
internal fun RajawaliLogoLockup(
    tagline: String,
    logoWidth: Dp = 172.dp,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.width(logoWidth)) {
        // Captured explicitly: the inner BoxScope shadows this receiver.
        val contentWidth = maxWidth
        val imageHeight = contentWidth * (724f / 2172f)
        // Longer taglines (admin: "OPERASIONAL BENGKEL") shrink proportionally
        // so they fit the measured brand-text width instead of clipping.
        val lengthFactor = if (tagline.length > 15) 15f / tagline.length else 1f
        Box(Modifier.fillMaxWidth().aspectRatio(2172f / 724f)) {
            RajawaliLogo(
                modifier = Modifier.fillMaxSize(),
                forceLightVariant = true
            )
            Text(
                text = tagline,
                modifier = Modifier
                    .offset(x = contentWidth * 0.331f, y = imageHeight * 0.645f)
                    .width(contentWidth * 0.65f),
                // Flush-aligned with the brand text span: first letter at
                // the span's left edge (33.1%) and text stretched across
                // the full 65% span ending flush at ~98.1% — NOT centered.
                // The sizing below targets that full-span width; longer
                // taglines scale down via lengthFactor so they still end
                // flush at the same right edge.
                textAlign = TextAlign.Start,
                maxLines = 1,
                softWrap = false,
                color = Color(0xFF8FB6FF),
                fontWeight = FontWeight.ExtraBold,
                fontSize = (contentWidth.value * 0.040f * lengthFactor).sp,
                letterSpacing = (contentWidth.value * 0.0195f * lengthFactor).sp
            )
        }
    }
}

/**
 * Shared floating dark-premium header for the customer and admin apps
 * (#141414 grading to #1C1C1C, 1dp #292929 border, blue accent only in the
 * tagline). Minimal layout: logo lockup on the left; theme toggle and the
 * avatar on the same horizontal line on the right. No account name and no
 * refresh button (refresh is pull-to-refresh on the content lists). The
 * header stays in the normal layout flow — the floating look comes from
 * its margins, rounded corners, border and shadow, and callers can
 * collapse it in-flow with AnimatedVisibility so content below slides
 * with no leftover space.
 */
@Composable
internal fun RajawaliFloatingHeader(
    tagline: String,
    isDarkTheme: Boolean = true,
    onToggleThemeClick: (() -> Unit)? = null,
    avatarUrl: String = "",
    avatarInitial: String? = null,
    onAvatarClick: (() -> Unit)? = null,
    marginHorizontal: Dp = 12.dp,
    marginVertical: Dp = 10.dp,
    logoWidth: Dp = 176.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = marginHorizontal, vertical = marginVertical),
        shape = shape,
        color = RajawaliPremiumDark,
        border = BorderStroke(1.dp, RajawaliPremiumBorder),
        shadowElevation = 6.dp
    ) {
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(RajawaliPremiumDark, RajawaliPremiumDarkAlt)
                )
            )
            // Translucent ambient glow layered BEHIND the header content
            // (drawBehind runs before children are drawn, and the solid
            // gradient above it stays the base). Clipped to the header's
            // rounded shape by the .clip(shape) above; alpha is kept low
            // (0.08-0.16, blue tones) so it reads as a soft wash over the
            // dark surface and never paints over the logo or text.
            .drawBehind {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF5B9DFF).copy(alpha = 0.10f),
                            Color.Transparent,
                            Color(0xFF1677FF).copy(alpha = 0.06f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF5B9DFF).copy(alpha = 0.16f),
                            Color(0xFF1677FF).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.5f),
                        radius = size.width * 0.55f
                    )
                )
            }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RajawaliLogoLockup(tagline = tagline, logoWidth = logoWidth)
        Spacer(Modifier.weight(1f))
        if (onToggleThemeClick != null) {
            IconButton(onClick = onToggleThemeClick) {
                Icon(
                    if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = if (isDarkTheme) "Mode terang" else "Mode gelap",
                    tint = Color.White
                )
            }
        }
        if (onAvatarClick != null || avatarUrl.isNotBlank() || !avatarInitial.isNullOrBlank()) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(RajawaliPremiumBorder)
                    .then(
                        if (onAvatarClick != null) Modifier.clickable(onClick = onAvatarClick)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Profil",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (!avatarInitial.isNullOrBlank()) {
                    Text(
                        avatarInitial.take(1).uppercase(Locale.ROOT),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = "Profil",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
    }
}
