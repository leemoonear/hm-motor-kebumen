package com.hmmotor.app.designsystem

import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hmmotor.app.AppLanguage
import com.hmmotor.app.ProvideAppLanguage
import com.hmmotor.app.R
import com.hmmotor.app.Text
import java.util.Locale

private data class HmMotorPalette(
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
    val infoSurface: Color
)

private val DarkHmMotorPalette = HmMotorPalette(
    brandRed = Color(0xFFD8232A),
    deepRed = Color(0xFFFF8A78),
    paleRed = Color(0xFF33211F),
    ink = Color(0xFFF5F4F2),
    muted = Color(0xFF9A9BA4),
    page = Color(0xFF101115),
    panel = Color(0xFF191A20),
    panelSoft = Color(0xFF202127),
    success = Color(0xFF7CE2A5),
    successSurface = Color(0xFF1D392A),
    warning = Color(0xFFFFD083),
    warningSurface = Color(0xFF49350E),
    danger = Color(0xFFFF8A80),
    dangerSurface = Color(0xFF4A2523),
    info = Color(0xFFA9C7FF),
    infoSurface = Color(0xFF1E2E4A)
)

private val LightHmMotorPalette = HmMotorPalette(
    brandRed = Color(0xFFD8232A),
    deepRed = Color(0xFFB63C34),
    paleRed = Color(0xFFFCE8E5),
    ink = Color(0xFF202126),
    muted = Color(0xFF666971),
    page = Color(0xFFF4F3EF),
    panel = Color(0xFFFFFFFF),
    panelSoft = Color(0xFFEDECE8),
    success = Color(0xFF146C43),
    successSurface = Color(0xFFE2F3EA),
    warning = Color(0xFF8A4F00),
    warningSurface = Color(0xFFFFF0D5),
    danger = Color(0xFFB3261E),
    dangerSurface = Color(0xFFFCE8E6),
    info = Color(0xFF1750A4),
    infoSurface = Color(0xFFE7F0FD)
)

private val LocalHmMotorPalette = staticCompositionLocalOf { DarkHmMotorPalette }
private val LocalHmMotionEnabled = staticCompositionLocalOf { true }

internal val BrandRed: Color @Composable get() = LocalHmMotorPalette.current.brandRed
internal val DeepRed: Color @Composable get() = LocalHmMotorPalette.current.deepRed
internal val PaleRed: Color @Composable get() = LocalHmMotorPalette.current.paleRed
internal val Ink: Color @Composable get() = LocalHmMotorPalette.current.ink
internal val Muted: Color @Composable get() = LocalHmMotorPalette.current.muted
internal val Page: Color @Composable get() = LocalHmMotorPalette.current.page
internal val Panel: Color @Composable get() = LocalHmMotorPalette.current.panel
internal val PanelSoft: Color @Composable get() = LocalHmMotorPalette.current.panelSoft
internal val HmMotionEnabled: Boolean @Composable get() = LocalHmMotionEnabled.current

private val LocalStatusColors = staticCompositionLocalOf {
    DarkHmMotorPalette
}

private val DmSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_bold, FontWeight.Bold)
)
private val Manrope = FontFamily(Font(R.font.manrope_bold, FontWeight.Bold))

internal object HmSpacing {
    val xSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val xLarge = 24.dp
}

internal object HmShapes {
    val control = RoundedCornerShape(12.dp)
    val card = RoundedCornerShape(18.dp)
    val prominentCard = RoundedCornerShape(24.dp)
    val pill = CircleShape
}

@Composable
internal fun HmMotorTheme(
    isDark: Boolean,
    language: AppLanguage = AppLanguage.INDONESIAN,
    content: @Composable () -> Unit
) {
    val palette = if (isDark) DarkHmMotorPalette else LightHmMotorPalette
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
            onPrimary = Color.White,
            secondary = palette.deepRed,
            background = palette.page,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.panelSoft,
            onSurfaceVariant = palette.muted,
            primaryContainer = palette.paleRed,
            onPrimaryContainer = Color(0xFFFFD3CB),
            error = palette.danger,
            onError = Color(0xFF38110E),
            outline = Color(0xFF3A3B42),
            outlineVariant = Color(0xFF2C2D34)
        )
    } else {
        lightColorScheme(
            primary = palette.brandRed,
            onPrimary = Color.White,
            secondary = palette.deepRed,
            background = palette.page,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.panelSoft,
            onSurfaceVariant = palette.muted,
            primaryContainer = palette.paleRed,
            onPrimaryContainer = Color(0xFF64211D),
            error = palette.danger,
            onError = Color.White,
            outline = Color(0xFFB9B8B3),
            outlineVariant = Color(0xFFD7D6D1)
        )
    }

    ProvideAppLanguage(language) {
        CompositionLocalProvider(
            LocalHmMotorPalette provides palette,
            LocalStatusColors provides palette,
            LocalHmMotionEnabled provides motionEnabled
        ) {
            MaterialTheme(colorScheme = colorScheme, typography = HmTypography, content = content)
        }
    }
}

private val HmTypography = Typography().let { base ->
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
internal fun HmStatusBadge(status: String, modifier: Modifier = Modifier) {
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
    Surface(modifier = modifier, shape = HmShapes.pill, color = container) {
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
internal fun HmEmptyState(
    title: String,
    detail: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = HmShapes.card,
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(HmSpacing.xLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HmSpacing.small)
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
internal fun HmErrorState(
    message: String,
    modifier: Modifier = Modifier
) {
    Text(
        message,
        modifier = modifier.padding(vertical = HmSpacing.small),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun HmLoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(HmSpacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        Text(message, color = Muted, style = MaterialTheme.typography.bodyMedium)
        Card(
            shape = HmShapes.card,
            colors = CardDefaults.cardColors(containerColor = Panel)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(HmSpacing.large),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.small)
            ) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .fillMaxWidth(if (index == 2) .55f else 1f)
                            .height(if (index == 0) 16.dp else 10.dp)
                            .background(PanelSoft, HmShapes.control)
                    )
                }
            }
        }
    }
}

@Composable
internal fun HmPrimaryButton(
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
        shape = HmShapes.control
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(text)
        }
    }
}

@Composable
internal fun HmSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = HmShapes.control
    ) {
        Text(text)
    }
}

@Composable
internal fun HmSkeleton(
    modifier: Modifier = Modifier,
    lines: Int = 3
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HmSpacing.small)
    ) {
        repeat(lines) { index ->
            Box(
                Modifier
                    .fillMaxWidth(if (index == lines - 1) .58f else 1f)
                    .height(if (index == 0) 18.dp else 11.dp)
                    .background(PanelSoft, HmShapes.control)
            )
        }
    }
}

@Composable
internal fun HmMoneyText(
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
