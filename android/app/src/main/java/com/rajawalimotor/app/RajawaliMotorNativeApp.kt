package com.rajawalimotor.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInVertically
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import com.rajawalimotor.app.designsystem.RajawaliTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.withTransform
import coil.compose.AsyncImage
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import com.rajawalimotor.app.designsystem.BlueAccent
import com.rajawalimotor.app.designsystem.BlueSecondary
import com.rajawalimotor.app.designsystem.BrandRed
import com.rajawalimotor.app.designsystem.DangerTint
import com.rajawalimotor.app.designsystem.DeepRed
import com.rajawalimotor.app.designsystem.RajawaliEmptyState
import com.rajawalimotor.app.designsystem.RajawaliMotorTheme
import com.rajawalimotor.app.designsystem.RajawaliMotionEnabled
import com.rajawalimotor.app.designsystem.RajawaliStatusBadge
import com.rajawalimotor.app.designsystem.Ink
import com.rajawalimotor.app.designsystem.Muted
import com.rajawalimotor.app.designsystem.Page
import com.rajawalimotor.app.designsystem.PaleRed
import com.rajawalimotor.app.designsystem.Panel
import com.rajawalimotor.app.designsystem.PanelSoft
import com.rajawalimotor.app.designsystem.RajawaliFloatingHeader
import com.rajawalimotor.app.designsystem.RajawaliPremiumBlue
import com.rajawalimotor.app.designsystem.RajawaliPremiumBorder
import com.rajawalimotor.app.designsystem.RajawaliPremiumDark
import com.rajawalimotor.app.designsystem.SuccessSurface
import com.rajawalimotor.app.designsystem.SuccessTint
import com.rajawalimotor.app.designsystem.WarningTint
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private enum class CustomerTab(val title: String) {
    HOME("Beranda"),
    BOOKING("Booking"),
    HISTORY("Riwayat"),
    CHAT("Chat"),
    ACCOUNT("Akun")
}

private fun CustomerTab.icon() = when (this) {
    CustomerTab.HOME -> Icons.Filled.Home
    CustomerTab.BOOKING -> Icons.Filled.CheckCircle
    CustomerTab.HISTORY -> Icons.Filled.History
    CustomerTab.CHAT -> Icons.Filled.ChatBubbleOutline
    CustomerTab.ACCOUNT -> Icons.Filled.Person
}

@Composable
private fun CustomerNavigationRail(selectedTab: CustomerTab, onSelect: (CustomerTab) -> Unit) {
    NavigationRail(containerColor = RajawaliPremiumDark) {
        CustomerTab.entries.forEach { destination ->
            NavigationRailItem(
                selected = selectedTab == destination,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(
                        destination.icon(),
                        contentDescription = localizedUiText(destination.title)
                    )
                },
                label = { Text(localizedUiText(destination.title)) },
                alwaysShowLabel = true,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = RajawaliPremiumBlue,
                    selectedTextColor = Color.White,
                    indicatorColor = RajawaliPremiumBlue.copy(alpha = .18f),
                    unselectedIconColor = Color(0xFF9A9A9A),
                    unselectedTextColor = Color(0xFF8E8E8E)
                )
            )
        }
    }
}

/**
 * One compact dark-premium downbar tab: 34dp icon pill box over a 9.5sp label,
 * blue active pill (animated colour + subtle 1.08 icon scale), grey inactive.
 * Press feedback scales the whole item to .94 via spring (snap when reduced
 * motion is enabled by the system animator setting).
 */
@Composable
private fun CustomerBottomBarItem(
    destination: CustomerTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motionEnabled = RajawaliMotionEnabled
    val interactionSource = remember(destination) { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val itemScale by animateFloatAsState(
        targetValue = if (motionEnabled && pressed) .94f else 1f,
        animationSpec = if (motionEnabled) {
            spring(dampingRatio = .7f, stiffness = 520f)
        } else {
            snap()
        },
        label = "bottombar-item-scale-${destination.name}"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (motionEnabled && selected) 1.08f else 1f,
        animationSpec = if (motionEnabled) tween(200) else snap(),
        label = "bottombar-icon-scale-${destination.name}"
    )
    val itemBackground by animateColorAsState(
        targetValue = if (selected) RajawaliPremiumBlue.copy(alpha = .12f) else Color.Transparent,
        animationSpec = if (motionEnabled) tween(220) else snap(),
        label = "bottombar-item-bg-${destination.name}"
    )
    val pillBackground by animateColorAsState(
        targetValue = if (selected) RajawaliPremiumBlue.copy(alpha = .18f) else Color.Transparent,
        animationSpec = if (motionEnabled) tween(220) else snap(),
        label = "bottombar-pill-bg-${destination.name}"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) RajawaliPremiumBlue else Color(0xFF9A9A9A),
        animationSpec = if (motionEnabled) tween(220) else snap(),
        label = "bottombar-icon-tint-${destination.name}"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFF8E8E8E),
        animationSpec = if (motionEnabled) tween(220) else snap(),
        label = "bottombar-label-${destination.name}"
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(itemBackground)
            .semantics(mergeDescendants = true) {}
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(pillBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                destination.icon(),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            localizedUiText(destination.title),
            color = labelColor,
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private data class ServiceOption(
    val id: String,
    val title: String,
    val note: String,
    val icon: ImageVector,
    val longDescription: String,
    val problems: List<String>,
    val symptoms: List<String>,
    val benefits: List<String>,
    val procedures: List<String>
)

private val serviceOptions = listOf(
    ServiceOption(
        id = "servis-mesin",
        title = "Servis Mesin",
        note = "Performa prima",
        icon = Icons.Filled.CarRepair,
        longDescription = "Pemeriksaan menyeluruh pada sistem mesin untuk menemukan sumber keluhan, lalu perbaikan disesuaikan dengan hasil diagnosa dan persetujuan Anda.",
        problems = listOf(
            "Mesin sulit menyala atau starter bekerja berat",
            "Tenaga mesin menurun dan akselerasi lemah",
            "Suara mesin kasar, bergetar, atau tidak stabil",
            "Konsumsi bahan bakar meningkat tanpa sebab jelas",
        ),
        symptoms = listOf(
            "Lampu indikator mesin menyala",
            "Asap knalpot berwarna tidak normal",
            "Mesin sering mati saat berhenti",
            "Getaran terasa di kabin saat idle",
        ),
        benefits = listOf(
            "Diagnosa terarah sebelum penggantian part",
            "Performa dan respons mesin kembali normal",
            "Pemakaian bahan bakar lebih terkendali",
            "Temuan dan tindakan dijelaskan lebih dulu",
        ),
        procedures = listOf(
            "Konsultasi keluhan dan riwayat perawatan",
            "Pemeriksaan mesin dan sistem pendukung",
            "Penjelasan temuan serta estimasi pekerjaan",
            "Perbaikan dan penyetelan sesuai persetujuan",
            "Uji jalan dan pengecekan akhir",
        ),
    ),
    ServiceOption(
        id = "tune-up",
        title = "Tune Up",
        note = "Lebih responsif",
        icon = Icons.Filled.Speed,
        longDescription = "Tune up mengembalikan kenyamanan dan respons kendaraan melalui pemeriksaan komponen pembakaran, filter, cairan, dan penyetelan dasar.",
        problems = listOf(
            "Kendaraan terasa lambat merespons gas",
            "Mesin bergetar atau berjalan tidak halus",
            "Konsumsi bahan bakar naik",
            "Perawatan berkala sudah waktunya dilakukan",
        ),
        symptoms = listOf(
            "Tarikan kendaraan terasa berat",
            "Mesin idle tidak stabil",
            "Sulit menyalakan mesin saat dingin",
            "Getaran terasa saat berakselerasi",
        ),
        benefits = listOf(
            "Respons gas lebih baik",
            "Mesin bekerja lebih halus",
            "Perawatan berkala tercatat rapi",
            "Komponen bermasalah ditemukan lebih awal",
        ),
        procedures = listOf(
            "Pemeriksaan kondisi mesin dan komponen tune up",
            "Pengecekan filter, busi, dan cairan",
            "Penyetelan dasar sesuai kondisi kendaraan",
            "Uji jalan singkat",
            "Ringkasan pekerjaan dan saran perawatan",
        ),
    ),
    ServiceOption(
        id = "ganti-oli",
        title = "Ganti Oli",
        note = "Perawatan rutin",
        icon = Icons.Filled.OilBarrel,
        longDescription = "Penggantian oli dan filter oli sesuai kebutuhan kendaraan, dengan pengecekan kebocoran dan level cairan agar mesin terlindungi.",
        problems = listOf(
            "Jadwal ganti oli sudah terlewati",
            "Oli mesin terlihat gelap atau berkurang",
            "Mesin terasa lebih kasar saat bekerja",
            "Ingin perawatan rutin sebelum perjalanan jauh",
        ),
        symptoms = listOf(
            "Lampu oli menyala saat idle",
            "Suara mesin lebih kasar dari biasanya",
            "Ada tetesan oli di area parkir",
            "Oli terasa encer atau berbau tidak normal",
        ),
        benefits = listOf(
            "Mesin terlindungi dari keausan",
            "Sirkulasi pelumasan tetap optimal",
            "Kebocoran dapat ditemukan lebih awal",
            "Riwayat perawatan rutin lebih tertata",
        ),
        procedures = listOf(
            "Pengecekan level dan kondisi oli",
            "Penggantian oli dan filter oli",
            "Pemeriksaan kebocoran dan baut pembuangan",
            "Pengecekan level cairan pendukung",
            "Uji mesin dan pengecekan akhir",
        ),
    ),
    ServiceOption(
        id = "rem-transmisi",
        title = "Rem & Transmisi",
        note = "Aman di jalan",
        icon = Icons.Filled.SettingsSuggest,
        longDescription = "Pemeriksaan rem dan transmisi untuk memastikan kendaraan berhenti dengan aman dan perpindahan gigi bekerja halus.",
        problems = listOf(
            "Rem berbunyi atau terasa bergetar",
            "Jarak pengereman terasa memanjang",
            "Perpindahan gigi tidak halus",
            "Kendaraan sulit masuk gigi tertentu",
        ),
        symptoms = listOf(
            "Pedal rem terasa dalam atau kenyal",
            "Getaran saat mengerem",
            "Suara mendesis atau berdecit",
            "Putaran mesin naik tanpa percepatan",
        ),
        benefits = listOf(
            "Pengereman lebih aman dan konsisten",
            "Perpindahan gigi lebih halus",
            "Keausan komponen terpantau",
            "Risiko masalah lebih besar dicegah",
        ),
        procedures = listOf(
            "Pemeriksaan sistem rem dan kondisinya",
            "Pengecekan transmisi dan perpindahan gigi",
            "Penjelasan temuan dan rekomendasi",
            "Perbaikan atau penggantian sesuai persetujuan",
            "Uji jalan dan pengecekan keamanan",
        ),
    ),
    ServiceOption(
        id = "kelistrikan",
        title = "Kelistrikan",
        note = "Diagnosa akurat",
        icon = Icons.Filled.ElectricalServices,
        longDescription = "Diagnosa sistem kelistrikan kendaraan, termasuk aki, pengisian, starter, dan komponen elektrik yang memengaruhi keandalan kendaraan.",
        problems = listOf(
            "Kendaraan sulit atau tidak mau menyala",
            "Lampu dan komponen listrik tidak berfungsi",
            "Aki cepat habis atau lemah",
            "Indikator kelistrikan menyala tidak wajar",
        ),
        symptoms = listOf(
            "Starter hanya berbunyi klik",
            "Lampu meredup saat mesin idle",
            "Aki perlu jump start berulang",
            "Sekring sering putus",
        ),
        benefits = listOf(
            "Sumber gangguan listrik ditemukan lebih tepat",
            "Sistem pengisian diperiksa menyeluruh",
            "Risiko mogok berkurang",
            "Perbaikan tidak sekadar menebak",
        ),
        procedures = listOf(
            "Wawancara gejala dan riwayat kelistrikan",
            "Pemeriksaan aki, pengisian, dan starter",
            "Pengukuran dan penelusuran rangkaian",
            "Perbaikan atau penggantian sesuai persetujuan",
            "Pengecekan fungsi kelistrikan akhir",
        ),
    ),
    ServiceOption(
        id = "kaki-kaki",
        title = "Kaki-kaki",
        note = "Berkendara nyaman",
        icon = Icons.Filled.TireRepair,
        longDescription = "Pemeriksaan kaki-kaki kendaraan untuk mengatasi bunyi, getaran, dan ketidakstabilan dengan tindakan yang sesuai kondisi komponen.",
        problems = listOf(
            "Bunyi dari area roda atau suspensi",
            "Kendaraan terasa tidak stabil",
            "Setir bergetar atau berbelok tidak lurus",
            "Bannya aus tidak merata",
        ),
        symptoms = listOf(
            "Bunyi saat melewati jalan bergelombang",
            "Getaran di setir atau kabin",
            "Kendaraan memantul berlebihan",
            "Ban depan terkikis di sisi tertentu",
        ),
        benefits = listOf(
            "Berkendara lebih nyaman dan stabil",
            "Bunyi dan getaran berkurang",
            "Keausan ban lebih merata",
            "Komponen paling bermasalah diprioritaskan",
        ),
        procedures = listOf(
            "Pemeriksaan suspensi, roda, dan lengan kaki-kaki",
            "Pengecekan kemudi dan kestabilan kendaraan",
            "Penjelasan temuan dan prioritas perbaikan",
            "Perbaikan atau penggantian sesuai persetujuan",
            "Uji jalan dan pengecekan akhir",
        ),
    ),
    ServiceOption(
        id = "ac-service",
        title = "Servis AC Mobil",
        note = "Kabin kembali dingin",
        icon = Icons.Filled.AcUnit,
        longDescription = "Pemeriksaan menyeluruh sistem AC mobil mulai dari kompresor, evaporator, dan condenser hingga filter kabin, disertai perbaikan bocor dan pengisian freon sesuai kondisi kendaraan.",
        problems = listOf(
            "AC tidak dingin atau hanya mengeluarkan angin",
            "Suhu kabin tidak turun meski AC dinyalakan lama",
            "Freon cepat habis karena kebocoran",
            "Kompresor berbunyi atau AC mati total",
        ),
        symptoms = listOf(
            "Udara dari ventilasi terasa hangat",
            "Muncul bau apek dari AC",
            "Kompresor tidak berputar atau bersuara kasar",
            "Kaca mobil cepat berembun dari dalam",
        ),
        benefits = listOf(
            "Suhu kabin kembali dingin dan stabil",
            "Sumber kebocoran freon ditemukan dan diperbaiki",
            "Performa kompresor diperiksa menyeluruh",
            "Udara kabin lebih bersih dengan filter yang layak",
        ),
        procedures = listOf(
            "Inspeksi dan diagnosa sistem AC",
            "Pemeriksaan tekanan dan pengisian freon",
            "Deteksi dan perbaikan kebocoran",
            "Pembersihan evaporator dan condenser",
            "Pemeriksaan kompresor dan filter kabin",
            "Uji suhu akhir di kabin",
        ),
    ),
    ServiceOption(
        id = "car-modification",
        title = "Modifikasi Mobil",
        note = "Tampil beda, tetap aman",
        icon = Icons.Filled.DirectionsCar,
        longDescription = "Modifikasi kendaraan untuk tampilan dan fungsi, mulai dari eksterior dan interior hingga upgrade pencahayaan serta pemasangan aksesori dengan memperhatikan keamanan instalasi.",
        problems = listOf(
            "Tampilan kendaraan terasa standar dan membosankan",
            "Pencahayaan malam hari kurang terang",
            "Aksesori yang diinginkan belum terpasang",
            "Kenyamanan kabin ingin ditingkatkan",
        ),
        symptoms = listOf(
            "Lampu bawaan terasa kurang terang di malam hari",
            "Interior terasa polos dan kurang fungsional",
            "Pemasangan aksesori pernah gagal atau longgar",
            "Tampilan mobil ingin dibedakan dari standar",
        ),
        benefits = listOf(
            "Tampilan mobil lebih personal dan segar",
            "Pencahayaan dan visibilitas malam meningkat",
            "Aksesori terpasang rapi dan berfungsi baik",
            "Bodi dan kelistrikan diperiksa sebelum pemasangan",
        ),
        procedures = listOf(
            "Konsultasi konsep dan kebutuhan modifikasi",
            "Pemeriksaan bodi dan kelistrikan kendaraan",
            "Penjelasan opsi pemasangan dan estimasi",
            "Pemasangan sesuai persetujuan",
            "Uji fungsi dan pengecekan akhir",
        ),
    ),
    ServiceOption(
        id = "body-repainting",
        title = "Body Repair & Cat",
        note = "Rapikan penampilan",
        icon = Icons.Filled.FormatPaint,
        longDescription = "Perbaikan kerusakan bodi seperti penyok dan panel yang tidak rata, dilanjutkan pengecatan ulang dan restorasi cat agar tampilan kendaraan kembali rapi dan warnanya segar.",
        problems = listOf(
            "Bodi penyok atau panel tidak rata",
            "Cat baret, terkelupas, atau kusam",
            "Warna cat tidak seragam antar panel",
            "Tampilan kendaraan terlihat lelah dan tua",
        ),
        symptoms = listOf(
            "Ada lekukan atau gelombang pada panel bodi",
            "Cat mengelupas sampai ke dasar",
            "Warna pudar karena usia dan cuaca",
            "Panel bergeser atau celah tidak sejajar",
        ),
        benefits = listOf(
            "Permukaan bodi kembali rata dan rapi",
            "Warna cat segar dan lebih seragam",
            "Perlindungan bodi dari korosi meningkat",
            "Nilai tampilan kendaraan kembali naik",
        ),
        procedures = listOf(
            "Inspeksi kerusakan bodi dan cat",
            "Perbaikan penyok dan panel sesuai kondisi",
            "Persiapan permukaan dan pendempulan",
            "Pengecatan dan penyelarasan warna",
            "Poles akhir dan inspeksi hasil",
        ),
    ),
)
private val carWheelCenters = listOf(101f, 258f)

private val vehicleTypes = listOf("Mobil", "Mobil Niaga", "Truk", "Bus", "Armada Perusahaan")
private val bookingSlots = listOf("08:00", "09:30", "11:00", "13:00", "14:30", "16:00")
internal val bookingStatuses = listOf(
    "Menunggu konfirmasi",
    "Dikonfirmasi",
    "Dijadwalkan",
    "Kendaraan masuk",
    "Sedang diperbaiki",
    "Dikerjakan",
    "Menunggu sparepart",
    "Selesai",
    "Siap Diambil",
    "Dibatalkan"
)

private val bookingDraftSaver = listSaver<BookingDraft, String>(
    save = { draft ->
        listOf(
            draft.name,
            draft.phone,
            draft.vehicleType,
            draft.brand,
            draft.model,
            draft.plate,
            draft.year.orEmpty(),
            draft.service,
            draft.complaint,
            draft.date,
            draft.time,
            draft.status,
            draft.customerId.orEmpty()
        )
    },
    restore = { saved ->
        BookingDraft(
            name = saved[0],
            phone = saved[1],
            vehicleType = saved[2],
            brand = saved[3],
            model = saved[4],
            plate = saved[5],
            year = saved[6].ifBlank { null },
            service = saved[7],
            complaint = saved[8],
            date = saved[9],
            time = saved[10],
            status = saved[11],
            customerId = saved[12].ifBlank { null }
        )
    }
)

private val selectedServicesSaver = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() }
)

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun RajawaliMotorNativeApp(activity: Activity) {
    val context = LocalContext.current
    val themePreferences = remember(context) {
        context.getSharedPreferences("rajawalimotor_preferences", Context.MODE_PRIVATE)
    }
    var isDarkTheme by rememberSaveable {
        mutableStateOf(themePreferences.getBoolean("dark_theme", true))
    }
    var language by rememberSaveable {
        mutableStateOf(AppLanguage.fromCode(themePreferences.getString("customer_language", "id")))
    }
    val scope = rememberCoroutineScope()
    val uploadSelections = LocalUploadSelections.current
    val authStatus by SupabaseBackend.client.auth.sessionStatus.collectAsState()
    // Same RefreshFailure guard as the admin app: keep the last signed-in
    // session during a transient token-refresh failure (e.g. right after
    // returning from the system file picker) instead of dropping to guest.
    var lastAuthenticatedSession by remember { mutableStateOf<UserSession?>(null) }
    LaunchedEffect(authStatus) {
        when (val status = authStatus) {
            is SessionStatus.Authenticated -> lastAuthenticatedSession = status.session
            is SessionStatus.NotAuthenticated -> lastAuthenticatedSession = null
            else -> Unit
        }
    }
    val session = (authStatus as? SessionStatus.Authenticated)?.session
        ?: if (authStatus is SessionStatus.RefreshFailure) lastAuthenticatedSession else null
    val customerId = session?.user?.id
    val email = session?.user?.email.orEmpty()

    var tab by rememberSaveable {
        mutableStateOf(
            CustomerTab.entries.firstOrNull {
                it.name == themePreferences.getString("customer_tab", CustomerTab.HOME.name)
            } ?: CustomerTab.HOME
        )
    }
    var serviceDetailId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    // Hoisted here (never leaves the composition) so the home scroll position
    // survives opening a service detail and switching tabs. Keeping it inside
    // HomeScreen lost the position on return, because rememberSaveable only
    // restores across activity recreation, not branch exit/re-entry.
    val homeListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    // Hide-on-scroll for the floating header (home list only): hide after
    // scrolling down cumulatively >24px past 220px of scroll, show on
    // cumulative up-scroll >24px, always show near the top (<160px). Other
    // tabs force the header visible (see the AnimatedVisibility at the
    // header call site, which also combines the IME-hidden condition).
    var headerVisibleByScroll by remember { mutableStateOf(true) }
    LaunchedEffect(homeListState, tab) {
        if (tab != CustomerTab.HOME) {
            headerVisibleByScroll = true
            return@LaunchedEffect
        }
        var previousPosition = homeListState.firstVisibleItemIndex * 10000 +
            homeListState.firstVisibleItemScrollOffset
        var accumulatedDelta = 0
        snapshotFlow {
            homeListState.firstVisibleItemIndex to homeListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            // Index stride >> any item height keeps the combined position
            // monotonic in scroll direction across item boundaries; exact
            // pixel thresholds only matter while index == 0.
            val position = index * 10000 + offset
            val delta = position - previousPosition
            if (delta != 0) {
                accumulatedDelta = if (
                    (accumulatedDelta > 0 && delta < 0) || (accumulatedDelta < 0 && delta > 0)
                ) {
                    delta
                } else {
                    accumulatedDelta + delta
                }
                previousPosition = position
                when {
                    index == 0 && offset < 160 -> {
                        headerVisibleByScroll = true
                        accumulatedDelta = 0
                    }
                    accumulatedDelta > 24 && position > 220 -> {
                        headerVisibleByScroll = false
                        accumulatedDelta = 0
                    }
                    accumulatedDelta < -24 -> {
                        headerVisibleByScroll = true
                        accumulatedDelta = 0
                    }
                }
            }
        }
    }
    var draft by rememberSaveable(stateSaver = bookingDraftSaver) {
        mutableStateOf(BookingDraft(date = todayIsoDate()))
    }
    var selectedServices by rememberSaveable(stateSaver = selectedServicesSaver) {
        mutableStateOf(emptySet())
    }
    var bookingStep by rememberSaveable { mutableStateOf(0) }
    var submittedId by rememberSaveable { mutableStateOf<String?>(null) }
    var bookingBusy by remember { mutableStateOf(false) }
    var bookingError by remember { mutableStateOf("") }
    var statusCode by rememberSaveable { mutableStateOf("") }
    var statusPhone by rememberSaveable { mutableStateOf("") }
    var statusPlate by rememberSaveable { mutableStateOf("") }
    var statusResult by remember { mutableStateOf<BookingStatusResult?>(null) }
    var statusError by remember { mutableStateOf("") }
    var statusBusy by remember { mutableStateOf(false) }
    var chatMessages by remember { mutableStateOf<List<ChatTurn>>(emptyList()) }
    var chatInput by rememberSaveable { mutableStateOf("") }
    var chatBusy by remember { mutableStateOf(false) }
    var chatNotice by remember { mutableStateOf("") }
    var bookings by remember { mutableStateOf<List<BookingRecord>>(emptyList()) }
    var invoices by remember { mutableStateOf<List<InvoiceRecord>>(emptyList()) }
    var invoiceItems by remember { mutableStateOf<List<InvoiceItemRecord>>(emptyList()) }
    var invoicePayments by remember { mutableStateOf<List<InvoicePaymentRecord>>(emptyList()) }
    var paymentProofs by remember { mutableStateOf<List<PaymentProofRecord>>(emptyList()) }
    var archivedHistory by remember { mutableStateOf<Set<String>>(emptySet()) }
    var billingProposals by remember { mutableStateOf<List<BillingProposalRecord>>(emptyList()) }
    var paymentSettings by remember { mutableStateOf(PaymentSettingsRecord()) }
    var paymentMethods by remember { mutableStateOf<List<PaymentMethodRecord>>(emptyList()) }
    var paymentSettingsError by remember { mutableStateOf("") }
    var accountError by remember { mutableStateOf("") }
    var accountNotice by remember { mutableStateOf("") }
    var accountBusy by remember { mutableStateOf(false) }
    var accountMode by rememberSaveable { mutableStateOf(false) }
    var accountEmail by rememberSaveable { mutableStateOf("") }
    var accountPassword by remember { mutableStateOf("") }
    var customerProfile by remember { mutableStateOf<ProfileRecord?>(null) }
    var customerNameDraft by rememberSaveable { mutableStateOf("") }
    var customerPhoneDraft by rememberSaveable { mutableStateOf("") }
    var customerProfileDraftUserId by rememberSaveable { mutableStateOf("") }
    var customerProfileDirty by rememberSaveable { mutableStateOf(false) }
    var customerAvatarUrl by remember { mutableStateOf("") }
    var profileBusy by remember { mutableStateOf(false) }
    var dataLoading by remember { mutableStateOf(false) }
    var dataRefreshToken by remember { mutableStateOf(0) }
    var payingInvoiceId by remember { mutableStateOf("") }
    var submittingProposalId by remember { mutableStateOf("") }

    fun contactCustomerService(message: String? = null) {
        openWhatsApp(context, message, paymentSettings.customerServiceWhatsapp)
    }

    BackHandler(enabled = serviceDetailId != null || tab != CustomerTab.HOME) {
        if (serviceDetailId != null) {
            serviceDetailId = null
        } else if (tab == CustomerTab.BOOKING && bookingStep > 0) {
            bookingStep -= 1
        } else {
            submittedId = null
            bookingError = ""
            tab = CustomerTab.HOME
        }
    }

    LaunchedEffect(customerId, dataRefreshToken) {
        dataLoading = customerId != null
        paymentSettingsError = ""
        val loadedPaymentSettings = runCustomerRequest({ paymentSettingsError = it }) {
            CustomerData.paymentSettings() ?: PaymentSettingsRecord()
        }
        if (loadedPaymentSettings != null) paymentSettings = loadedPaymentSettings
        paymentMethods = try {
            AdminData.fetchPaymentMethods(activeOnly = true)
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.w("RajawaliMotorCustomer", "Payment methods table unavailable; falling back to legacy settings.", failure)
            emptyList()
        }
        if (customerId == null) {
            bookings = emptyList()
            invoices = emptyList()
            invoiceItems = emptyList()
            invoicePayments = emptyList()
            paymentProofs = emptyList()
            archivedHistory = emptySet()
            billingProposals = emptyList()
            chatMessages = emptyList()
            customerProfile = null
            customerAvatarUrl = ""
            dataLoading = false
            return@LaunchedEffect
        }
        accountError = ""
        val loadedBookings = runCustomerRequest({ accountError = it }) {
            CustomerData.bookingsFor(customerId)
        }
        if (loadedBookings != null) bookings = loadedBookings
        val loadedInvoices = runCustomerRequest({ accountError = it }) {
            CustomerData.invoicesFor(customerId)
        }
        if (loadedInvoices != null) invoices = loadedInvoices
        val loadedInvoiceItems = runCustomerRequest({ accountError = it }) {
            CustomerData.invoiceItems()
        }
        if (loadedInvoiceItems != null) invoiceItems = loadedInvoiceItems
        val loadedInvoicePayments = runCustomerRequest({ accountError = it }) {
            CustomerData.invoicePayments()
        }
        if (loadedInvoicePayments != null) invoicePayments = loadedInvoicePayments
        val loadedPaymentProofs = runCustomerRequest({ accountError = it }) {
            CustomerData.paymentProofs()
        }
        if (loadedPaymentProofs != null) paymentProofs = loadedPaymentProofs
        val loadedArchivedHistory = runCustomerRequest({ accountError = it }) {
            CustomerData.archivedHistory()
        }
        if (loadedArchivedHistory != null) archivedHistory = loadedArchivedHistory.map { it.key }.toSet()
        val loadedProposals = runCustomerRequest({ accountError = it }) {
            CustomerData.billingProposalsFor(customerId)
        }
        if (loadedProposals != null) billingProposals = loadedProposals
        val loadedProfile = runCustomerRequest({ accountError = it }) {
            ProfileData.customer(customerId)
        }
        val profileFromServer = loadedProfile ?: ProfileRecord(customerId, "")
        if (customerProfileDraftUserId != customerId) {
            customerProfileDraftUserId = customerId
            customerNameDraft = profileFromServer.fullName
            customerPhoneDraft = profileFromServer.phone.orEmpty()
            customerProfileDirty = false
        } else if (!customerProfileDirty) {
            customerNameDraft = profileFromServer.fullName
            customerPhoneDraft = profileFromServer.phone.orEmpty()
        }
        customerProfile = profileFromServer.copy(
            fullName = if (customerProfileDirty) customerNameDraft else profileFromServer.fullName,
            phone = if (customerProfileDirty) customerPhoneDraft else profileFromServer.phone
        )
        customerAvatarUrl = loadedProfile?.avatarPath?.let { path ->
            runCustomerRequest({ accountError = it }) { ProfileData.signedAvatarUrl(path) }.orEmpty()
        }.orEmpty()
        dataLoading = false
    }

    LaunchedEffect(customerId) {
        val activeCustomerId = customerId ?: return@LaunchedEffect
        val channel = SupabaseBackend.client.channel("customer-payment-sync-$activeCustomerId") {}
        val paymentChanges = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "invoice_payments"
        }
        val proofChanges = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "payment_proofs"
        }
        val listener = launch {
            merge(paymentChanges, proofChanges).collect {
                try {
                    invoicePayments = CustomerData.invoicePayments()
                    paymentProofs = CustomerData.paymentProofs()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.e("RajawaliMotorCustomer", "Could not refresh payment files after a realtime update.", error)
                    accountError = error.toCustomerError()
                }
            }
        }
        try {
            channel.subscribe(blockUntilSubscribed = true)
            awaitCancellation()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("RajawaliMotorCustomer", "Payment realtime subscription failed.", error)
            accountError = error.toCustomerError()
        } finally {
            listener.cancel()
            SupabaseBackend.client.realtime.removeChannel(channel)
        }
    }

    // Hoisted out of AccountScreen so the selected account section
    // (profile/payments/settings) survives tab switches and can be set by
    // push deep links (payment -> payments section).
    var accountSection by rememberSaveable { mutableStateOf("profile") }
    var accountDeletionBusy by remember { mutableStateOf(false) }

    fun navigate(next: CustomerTab) {
        serviceDetailId = null
        if (next != CustomerTab.BOOKING) {
            submittedId = null
            bookingError = ""
        }
        tab = next
    }

    // Push deep link (tab-level): chat -> Chat, booking/status -> Riwayat,
    // payment -> Akun (Pembayaran section), info -> Beranda.
    val pushDestination by PushNavigation.destination.collectAsState()
    LaunchedEffect(pushDestination) {
        val destination = pushDestination ?: return@LaunchedEffect
        when (normalizedPushRoute(destination.route)) {
            "chat" -> navigate(CustomerTab.CHAT)
            "payment" -> {
                accountSection = "payments"
                navigate(CustomerTab.ACCOUNT)
            }
            "booking", "status" -> navigate(CustomerTab.HISTORY)
            else -> navigate(CustomerTab.HOME)
        }
        PushNavigation.clear()
    }

    fun submitChat(message: String) {
        val text = message.trim()
        if (text.isEmpty() || chatBusy) return

        val conversation = (chatMessages + ChatTurn("user", text)).takeLast(10)
        chatMessages = conversation
        chatInput = ""
        chatNotice = ""
        // AI assistant removed (Phase 3): answers come only from the local
        // FAQ data (FaqBot / faq.ts), for guests and signed-in users alike.
        chatMessages = (conversation + ChatTurn("assistant", FaqBot.reply(text), "faq")).takeLast(10)
    }

    LaunchedEffect(isDarkTheme) {
        themePreferences.edit().putBoolean("dark_theme", isDarkTheme).apply()
    }

    LaunchedEffect(language) {
        UiLanguageState.current = language
        themePreferences.edit().putString("customer_language", language.code).apply()
    }

    LaunchedEffect(tab) {
        // commit(): tab restore must survive an immediate process kill.
        themePreferences.edit().putString("customer_tab", tab.name).commit()
    }

    RajawaliMotorTheme(isDarkTheme, language) {
        PushPermissionAndRegistrationEffect(signedIn = customerId != null)
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val imeVisible = WindowInsets.isImeVisible
        if (showPrivacy) {
            PrivacyPolicyScreen(onBack = { showPrivacy = false })
        } else Scaffold(
            containerColor = Page,
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useNavigationRail && !imeVisible) {
                    // Compact dark-premium floating downbar sitting directly
                    // above the gesture safe area. Scaffold measures this
                    // bottomBar slot (incl. navigationBarsPadding) and exposes
                    // its height via `padding` below, so the content Row stays
                    // padded above the bar and last items scroll fully visible.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = RajawaliPremiumDark,
                            border = BorderStroke(1.dp, RajawaliPremiumBorder),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                for (destination in CustomerTab.entries) {
                                    CustomerBottomBarItem(
                                        destination = destination,
                                        selected = tab == destination,
                                        onClick = { navigate(destination) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (useNavigationRail && !imeVisible) {
                    CustomerNavigationRail(tab, ::navigate)
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    // Collapse-in-flow hide-on-scroll: AnimatedVisibility as a
                    // Column child shrinks/grows the header slot itself, so
                    // the weighted content below slides smoothly with no
                    // leftover empty space and no jump. Hidden while the IME
                    // is visible (existing behaviour); always visible at the
                    // top of the home list, on other tabs, and on service
                    // detail (which uses its own list state). Reduced motion
                    // falls back to an instant visibility toggle.
                    val headerVisible = !imeVisible &&
                        (tab != CustomerTab.HOME || serviceDetailId != null || headerVisibleByScroll)
                    val headerMotionEnabled = RajawaliMotionEnabled
                    AnimatedVisibility(
                        visible = headerVisible,
                        enter = if (headerMotionEnabled) {
                            fadeIn(tween(220)) + expandVertically(tween(220), clip = false)
                        } else {
                            EnterTransition.None
                        },
                        exit = if (headerMotionEnabled) {
                            fadeOut(tween(220)) + shrinkVertically(tween(220), clip = false)
                        } else {
                            ExitTransition.None
                        }
                    ) {
                        AppHeader(
                            onAccountClick = { navigate(CustomerTab.ACCOUNT) },
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { isDarkTheme = !isDarkTheme },
                            avatarUrl = customerAvatarUrl,
                            accountName = customerProfile?.fullName?.takeIf { it.isNotBlank() }
                                ?: email.substringBefore("@")
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().background(Page)
                    ) {
                when (tab) {
                    CustomerTab.HOME -> {
                        val detailService = serviceDetailId?.let { id ->
                            serviceOptions.firstOrNull { it.id == id }
                        }
                        if (detailService != null) {
                            ServiceDetailScreen(
                                service = detailService,
                                onBack = { serviceDetailId = null },
                                onBook = {
                                    selectedServices = setOf(detailService.title)
                                    bookingStep = 0
                                    draft = BookingDraft(date = todayIsoDate())
                                    submittedId = null
                                    navigate(CustomerTab.BOOKING)
                                },
                                onContact = { contactCustomerService("Halo NEW RAJAWALI MOTOR, saya ingin bertanya tentang layanan ${detailService.title}.") }
                            )
                        } else {
                            // Pull-to-refresh wraps the home LazyColumn
                            // (root of HomeScreen); same refresh as the old
                            // header button (dataRefreshToken increment).
                            PullToRefreshBox(
                                isRefreshing = dataLoading,
                                onRefresh = { dataRefreshToken += 1 },
                                modifier = Modifier.fillMaxSize()
                            ) {
                            HomeScreen(
                                homeListState = homeListState,
                                name = customerProfile?.fullName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
                                avatarUrl = customerAvatarUrl,
                                onProfileClick = { navigate(CustomerTab.ACCOUNT) },
                                latestBooking = bookings.firstOrNull(),
                                paymentSettings = paymentSettings,
                                paymentMethods = paymentMethods,
                                paymentSettingsError = paymentSettingsError,
                                payingInvoiceId = payingInvoiceId,
                                onBook = {
                                    selectedServices = emptySet()
                                    bookingStep = 0
                                    draft = BookingDraft(date = todayIsoDate())
                                    submittedId = null
                                    navigate(CustomerTab.BOOKING)
                                },
                                onOpenService = { serviceDetailId = it },
                                onHistory = { navigate(CustomerTab.HISTORY) },
                                onContact = { contactCustomerService() }
                            )
                            }
                        }
                    }

                    CustomerTab.BOOKING -> BookingScreen(
                        draft = draft,
                        services = selectedServices,
                        step = bookingStep,
                        submittedId = submittedId,
                        busy = bookingBusy,
                        error = bookingError,
                        sessionEmail = email.takeIf { customerId != null },
                        onDraftChange = { draft = it },
                        onServicesChange = { selectedServices = it },
                        onStepChange = { bookingStep = it },
                        onErrorChange = { bookingError = it },
                        onBack = {
                            if (submittedId != null) {
                                submittedId = null
                                bookingStep = 0
                            } else if (bookingStep > 0) {
                                bookingStep -= 1
                            } else {
                                navigate(CustomerTab.HOME)
                            }
                        },
                        onSubmit = {
                            bookingBusy = true
                            bookingError = ""
                            scope.launch {
                                val id = CustomerData.newBookingId()
                                val result = runCustomerRequest({ bookingError = it }) {
                                    CustomerData.createBooking(
                                        id,
                                        draft.copy(
                                            service = selectedServices.joinToString(", "),
                                            customerId = customerId
                                        )
                                    )
                                }
                                if (result != null) {
                                    submittedId = CustomerData.fetchBookingCode(id) ?: id
                                    if (customerId != null) {
                                        val refreshed = runCustomerRequest({ accountError = it }) {
                                            CustomerData.bookingsFor(customerId)
                                        }
                                        if (refreshed != null) bookings = refreshed
                                    }
                                }
                                bookingBusy = false
                            }
                        },
                        onHistory = { navigate(CustomerTab.HISTORY) },
                        onContact = {
                            contactCustomerService(submittedId?.let { "Halo NEW RAJAWALI MOTOR, saya ingin konfirmasi booking $it." })
                        },
                        onAccount = { navigate(CustomerTab.ACCOUNT) }
                    )

                    CustomerTab.HISTORY -> PullToRefreshBox(
                        isRefreshing = dataLoading,
                        onRefresh = { dataRefreshToken += 1 },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        HistoryScreen(
                        code = statusCode,
                        phone = statusPhone,
                        plate = statusPlate,
                        result = statusResult,
                        error = statusError,
                        busy = statusBusy,
                        bookings = bookings.filterNot { "booking:${it.id}" in archivedHistory },
                        signedIn = customerId != null,
                        onCodeChange = { statusCode = it.uppercase() },
                        onPhoneChange = { statusPhone = it },
                        onPlateChange = { statusPlate = it.uppercase() },
                        onLookup = {
                            statusBusy = true
                            statusError = ""
                            statusResult = null
                            val useCode = statusCode.isNotBlank()
                            if (!useCode && (statusPhone.isBlank() || statusPlate.isBlank())) {
                                statusError = "Masukkan kode booking atau lengkapi nomor telepon dan plat kendaraan."
                                statusBusy = false
                                return@HistoryScreen
                            }
                            if (!useCode && customerId == null) {
                                statusError = "Masuk ke akun pelanggan untuk mencari dengan nomor telepon dan plat, atau gunakan kode booking."
                                statusBusy = false
                                return@HistoryScreen
                            }
                            scope.launch {
                                var requestFailed = false
                                val found = runCustomerRequest({
                                    statusError = it
                                    requestFailed = true
                                }) {
                                    if (useCode) CustomerData.findBooking(statusCode)
                                    else CustomerData.findBookingByContact(statusPhone, statusPlate)
                                }
                                statusResult = found
                                if (!requestFailed && found == null) {
                                    statusError = "Booking tidak ditemukan. Periksa kembali kode atau pasangan nomor telepon dan plat."
                                }
                                statusBusy = false
                            }
                        },
                        onAccount = { navigate(CustomerTab.ACCOUNT) },
                        onBooking = { navigate(CustomerTab.BOOKING) },
                        accountError = accountError
                        )
                    }

                    CustomerTab.CHAT -> ChatScreen(
                        customerId = customerId,
                        signedIn = customerId != null,
                        messages = chatMessages,
                        input = chatInput,
                        busy = chatBusy,
                        notice = chatNotice,
                        onInputChange = { chatInput = it },
                        onSend = { submitChat(chatInput) },
                        onQuickQuestion = ::submitChat,
                        onAccount = { navigate(CustomerTab.ACCOUNT) },
                        onContact = { contactCustomerService() }
                    )

                    CustomerTab.ACCOUNT -> AccountScreen(
                        darkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme },
                        language = language,
                        onLanguageChange = { language = it },
                        authLoading = authStatus is SessionStatus.Initializing,
                        signedInEmail = email.takeIf { customerId != null },
                        modeSignup = accountMode,
                        email = accountEmail,
                        password = accountPassword,
                        busy = accountBusy,
                        dataLoading = dataLoading,
                        bookingCount = bookings.count { "booking:${it.id}" !in archivedHistory },
                        bookings = bookings,
                        invoices = invoices,
                        invoiceItems = invoiceItems,
                        invoicePayments = invoicePayments,
                        paymentProofs = paymentProofs,
                        archivedHistory = archivedHistory,
                        billingProposals = billingProposals,
                        paymentSettings = paymentSettings,
                        paymentMethods = paymentMethods,
                        paymentSettingsError = paymentSettingsError,
                        payingInvoiceId = payingInvoiceId,
                        submittingProposalId = submittingProposalId,
                        error = accountError,
                        notice = accountNotice,
                        profile = customerProfile,
                        avatarUrl = customerAvatarUrl,
                        profileBusy = profileBusy,
                        accountSection = accountSection,
                        onAccountSectionChange = { accountSection = it },
                        accountDeletionBusy = accountDeletionBusy,
                        onEmailChange = { accountEmail = it },
                        onPasswordChange = { accountPassword = it },
                        onProfileChange = { name, phone ->
                            if (customerId != null) {
                                customerNameDraft = name
                                customerPhoneDraft = phone
                                customerProfileDraftUserId = customerId
                                customerProfileDirty = true
                                customerProfile = customerProfile?.copy(fullName = name, phone = phone)
                                    ?: ProfileRecord(customerId, name, phone)
                            }
                            accountError = ""
                            accountNotice = ""
                        },
                        onSaveProfile = {
                            val current = customerProfile
                            if (customerId != null && current != null && !profileBusy) {
                                profileBusy = true
                                accountError = ""
                                accountNotice = ""
                                scope.launch {
                                    try {
                                        val updated = current.copy(fullName = customerNameDraft.trim())
                                        ProfileData.saveCustomer(updated)
                                        customerProfile = updated
                                        customerNameDraft = updated.fullName
                                        customerPhoneDraft = updated.phone.orEmpty()
                                        customerProfileDirty = false
                                        accountNotice = "Profil berhasil disimpan."
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        Log.e("RajawaliMotorProfile", "Could not save customer profile.", failure)
                                        accountError = failure.toCustomerError()
                                    } finally {
                                        profileBusy = false
                                    }
                                }
                            }
                        },
                        onUploadAvatar = { uri ->
                            val current = customerProfile
                            if (customerId != null && current != null && !profileBusy) {
                                profileBusy = true
                                accountError = ""
                                accountNotice = ""
                                scope.launch {
                                    var uploadedPath: String? = null
                                    var profileSaved = false
                                    try {
                                        uploadedPath = ProfileData.uploadAvatar(context, customerId, uri)
                                        val updated = current.copy(avatarPath = uploadedPath)
                                        ProfileData.saveCustomer(updated)
                                        profileSaved = true
                                        customerProfile = updated
                                        customerNameDraft = updated.fullName
                                        customerPhoneDraft = updated.phone.orEmpty()
                                        customerProfileDraftUserId = updated.userId
                                        customerProfileDirty = false
                                        uploadSelections.clear("cust_avatar")
                                        customerAvatarUrl = try {
                                            ProfileData.signedAvatarUrl(uploadedPath)
                                        } catch (failure: CancellationException) {
                                            throw failure
                                        } catch (failure: Exception) {
                                            Log.e("RajawaliMotorProfile", "Avatar saved but its preview URL could not be loaded.", failure)
                                            accountError = "Foto profil tersimpan, tetapi pratinjau belum dapat dimuat."
                                            ""
                                        }
                                        if (customerAvatarUrl.isNotBlank()) {
                                            accountNotice = "Foto profil berhasil diperbarui."
                                        }
                                        current.avatarPath?.let { oldPath ->
                                            runCatching { ProfileData.deleteAvatar(oldPath) }
                                                .onFailure { Log.w("RajawaliMotorProfile", "Could not remove previous customer avatar.", it) }
                                        }
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        if (!profileSaved) uploadedPath?.let { path ->
                                            runCatching { ProfileData.deleteAvatar(path) }
                                                .onFailure { Log.w("RajawaliMotorProfile", "Could not remove an unused customer avatar.", it) }
                                        }
                                        Log.e("RajawaliMotorProfile", "Could not update customer avatar.", failure)
                                        accountError = failure.toCustomerError()
                                    } finally {
                                        profileBusy = false
                                    }
                                }
                            }
                        },
                        onRemoveAvatar = {
                            val current = customerProfile
                            if (customerId != null && current?.avatarPath != null && !profileBusy) {
                                profileBusy = true
                                accountError = ""
                                accountNotice = ""
                                scope.launch {
                                    try {
                                        val updated = current.copy(avatarPath = null)
                                        ProfileData.saveCustomer(updated)
                                        customerProfile = updated
                                        uploadSelections.clear("cust_avatar")
                                        customerAvatarUrl = ""
                                        customerNameDraft = updated.fullName
                                        customerPhoneDraft = updated.phone.orEmpty()
                                        customerProfileDraftUserId = updated.userId
                                        customerProfileDirty = false
                                        try {
                                            ProfileData.deleteAvatar(current.avatarPath)
                                            accountNotice = "Foto profil berhasil dihapus."
                                        } catch (failure: CancellationException) {
                                            throw failure
                                        } catch (failure: Exception) {
                                            Log.w("RajawaliMotorProfile", "Avatar reference cleared but the old file could not be removed.", failure)
                                            accountError = "Foto profil dihapus dari akun, tetapi file lama belum dapat dihapus."
                                        }
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        Log.e("RajawaliMotorProfile", "Could not remove customer avatar.", failure)
                                        accountError = failure.toCustomerError()
                                    } finally {
                                        profileBusy = false
                                    }
                                }
                            }
                        },
                        onToggleMode = {
                            accountMode = !accountMode
                            accountError = ""
                            accountNotice = ""
                        },
                        onEmailSubmit = {
                            accountBusy = true
                            accountError = ""
                            accountNotice = ""
                            scope.launch {
                                val result = if (accountMode) {
                                    runCustomerRequest({ accountError = it }) {
                                        SupabaseBackend.client.auth.signUpWith(Email) {
                                            this.email = accountEmail.trim()
                                            this.password = accountPassword
                                        }
                                    }
                                } else {
                                    runCustomerRequest({ accountError = it }) {
                                        SupabaseBackend.client.auth.signInWith(Email) {
                                            this.email = accountEmail.trim()
                                            this.password = accountPassword
                                        }
                                    }
                                }
                                if (result != null) {
                                    if (accountMode) {
                                        accountNotice = "Akun dibuat. Cek email untuk verifikasi sebelum masuk."
                                    } else {
                                        accountPassword = ""
                                    }
                                }
                                accountBusy = false
                            }
                        },
                        onPasswordReset = { resetEmail ->
                            accountBusy = true
                            accountError = ""
                            accountNotice = ""
                            scope.launch {
                                val result = runCustomerRequest({ accountError = it }) {
                                    SupabaseBackend.client.auth.resetPasswordForEmail(
                                        email = resetEmail.trim()
                                    )
                                }
                                if (result != null) {
                                    accountNotice = "Jika email terdaftar, tautan pemulihan akan dikirim."
                                }
                                accountBusy = false
                            }
                        },
                        onPasswordUpdate = { newPassword ->
                            accountBusy = true
                            accountError = ""
                            accountNotice = ""
                            scope.launch {
                                val result = runCustomerRequest({ accountError = it }) {
                                    SupabaseBackend.client.auth.updateUser {
                                        password = newPassword
                                    }
                                }
                                if (result != null) {
                                    accountNotice = "Password berhasil diperbarui."
                                }
                                accountBusy = false
                            }
                        },
                        onGoogle = {
                            accountBusy = true
                            accountError = ""
                            scope.launch {
                                try {
                                    val result = runCustomerRequest({ accountError = it }) {
                                        GoogleSignIn.signIn(activity)
                                    }
                                    if (result != null) accountPassword = ""
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorAuth", "Native Google sign-in failed.", error)
                                    accountError = (error as? IllegalStateException)?.message
                                        ?: "Login Google gagal. Periksa koneksi, akun Google, dan konfigurasi OAuth Android."
                                } finally {
                                    accountBusy = false
                                }
                            }
                        },
                        onOpenPrivacy = { showPrivacy = true },
                        onSignOut = {
                            accountBusy = true
                            accountError = ""
                            scope.launch {
                                val result = runCustomerRequest({ accountError = it }) {
                                    SupabaseBackend.client.auth.signOut()
                                }
                                if (result != null) {
                                    accountNotice = ""
                                    navigate(CustomerTab.HOME)
                                }
                                accountBusy = false
                            }
                        },
                        onDeleteAccount = {
                            if (!accountDeletionBusy) {
                                accountDeletionBusy = true
                                accountError = ""
                                accountNotice = ""
                                scope.launch {
                                    try {
                                        AccountDeletion.deleteCurrentAccount()
                                        SupabaseBackend.client.auth.signOut()
                                        accountSection = "profile"
                                        navigate(CustomerTab.HOME)
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        Log.e("RajawaliMotorAccount", "Could not delete customer account.", failure)
                                        accountError = accountDeletionErrorMessage(
                                            failure,
                                            paymentSettings.customerServiceWhatsapp
                                        )
                                    } finally {
                                        accountDeletionBusy = false
                                    }
                                }
                            }
                        },
                        onHistory = { navigate(CustomerTab.HISTORY) },
                        onPay = { invoice, amount, method ->
                            accountError = ""
                            accountNotice = ""
                            payingInvoiceId = invoice.id
                            scope.launch {
                                try {
                                    if (method == "midtrans") {
                                        val redirectUrl = CustomerData.createPaymentCheckout(invoice.id)
                                        invoicePayments = CustomerData.invoicePayments()
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(redirectUrl)))
                                        accountNotice = "Checkout pembayaran dibuka. Status akan berubah setelah pembayaran terverifikasi."
                                    } else {
                                        CustomerData.submitManualPayment(invoice.id, amount, method)
                                        invoicePayments = CustomerData.invoicePayments()
                                        accountNotice = "Pembayaran dicatat dan menunggu verifikasi admin. Tagihan belum dinyatakan lunas."
                                    }
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: ActivityNotFoundException) {
                                    Log.e("RajawaliMotorPayment", "No browser available for payment checkout.", error)
                                    accountError = "Tidak ada browser yang dapat membuka halaman pembayaran."
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorPayment", "Customer payment request failed.", error)
                                    accountError = error.toCustomerError()
                                } finally {
                                    payingInvoiceId = ""
                                }
                            }
                        },
                        onSubmitProof = { invoice, amount, method, uri, transactionDate, note ->
                            accountError = ""
                            accountNotice = ""
                            payingInvoiceId = invoice.id
                            scope.launch {
                                try {
                                    val signedInCustomerId = customerId
                                        ?: throw IllegalStateException("Masuk ke akun pelanggan untuk mengirim bukti pembayaran.")
                                    CustomerData.submitPaymentProof(
                                        context,
                                        signedInCustomerId,
                                        invoice.id,
                                        amount,
                                        method,
                                        uri,
                                        transactionDate,
                                        note
                                    )
                                    paymentProofs = CustomerData.paymentProofs()
                                    uploadSelections.clear("proof_invoice_${invoice.id}")
                                    accountNotice = "Bukti pembayaran terkirim dan menunggu verifikasi admin. Tagihan belum lunas."
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorPayment", "Could not submit payment proof.", error)
                                    accountError = error.toCustomerError()
                                } finally {
                                    payingInvoiceId = ""
                                }
                            }
                        },
                        onRespondToProposal = { proposal, decision ->
                            accountError = ""
                            accountNotice = ""
                            submittingProposalId = proposal.id
                            scope.launch {
                                try {
                                    CustomerData.respondToBillingProposal(proposal.id, decision)
                                    billingProposals = CustomerData.billingProposalsFor(requireNotNull(customerId))
                                    accountNotice = if (decision == "accepted") {
                                        "Penawaran disetujui. Anda dapat membayar dan mengirim bukti di bawahnya."
                                    } else {
                                        "Penawaran ditolak. Hubungi admin melalui chat jika perlu dibahas."
                                    }
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorBilling", "Could not respond to billing proposal.", error)
                                    accountError = error.toCustomerError()
                                } finally {
                                    submittingProposalId = ""
                                }
                            }
                        },
                        onConfirmProposalUnpaid = { proposal ->
                            accountError = ""
                            accountNotice = ""
                            submittingProposalId = proposal.id
                            scope.launch {
                                try {
                                    CustomerData.confirmBillingProposalUnpaid(proposal.id)
                                    billingProposals = CustomerData.billingProposalsFor(requireNotNull(customerId))
                                    accountNotice = "Status belum dibayar sudah dikonfirmasi ke admin."
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorBilling", "Could not confirm unpaid billing proposal.", error)
                                    accountError = error.toCustomerError()
                                } finally {
                                    submittingProposalId = ""
                                }
                            }
                        },
                        onSubmitProposalProof = { proposal, uri, transactionDate, note ->
                            accountError = ""
                            accountNotice = ""
                            submittingProposalId = proposal.id
                            scope.launch {
                                try {
                                    val signedInCustomerId = customerId
                                        ?: throw IllegalStateException("Masuk ke akun pelanggan untuk mengirim bukti pembayaran.")
                                    CustomerData.submitBillingProposalProof(
                                        context,
                                        signedInCustomerId,
                                        proposal.id,
                                        proposal.amount,
                                        uri,
                                        transactionDate,
                                        note
                                    )
                                    billingProposals = CustomerData.billingProposalsFor(signedInCustomerId)
                                    uploadSelections.clear("proof_proposal_${proposal.id}")
                                    accountNotice = "Bukti pembayaran terkirim dan menunggu konfirmasi admin."
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorBilling", "Could not submit billing proposal proof.", error)
                                    accountError = error.toCustomerError()
                                } finally {
                                    submittingProposalId = ""
                                }
                            }
                        },
                        onContact = { contactCustomerService() }
                    )
                }
            }
                }
            }
        }
        }
    }
}

@Composable
private fun AppHeader(
    onAccountClick: () -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    avatarUrl: String = "",
    accountName: String = ""
) {
    RajawaliFloatingHeader(
        tagline = "AUTOMOTIVE CARE",
        isDarkTheme = isDarkTheme,
        onToggleThemeClick = onToggleTheme,
        avatarUrl = avatarUrl,
        avatarInitial = accountName.ifBlank { null },
        onAvatarClick = onAccountClick
    )
}

@Composable
private fun ServiceDetailSection(title: String, items: List<String>, bulletTint: Color = BrandRed) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            title,
            color = BrandRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = bulletTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(item, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}

@Composable
private fun ServiceDetailScreen(
    service: ServiceOption,
    onBack: () -> Unit,
    onBook: () -> Unit,
    onContact: () -> Unit
) {
    val detailListState = rememberSaveable(service.id, saver = LazyListState.Saver) { LazyListState() }
    // Book-opening transition: content swings in around its left edge
    // (rotationY -14deg -> 0, alpha 0 -> 1) and swings back out on close.
    // Reduced motion (RajawaliMotionEnabled == false) skips both.
    val motionEnabled = RajawaliMotionEnabled
    val density = LocalDensity.current.density
    val openRotation = remember(service.id) { Animatable(if (motionEnabled) -14f else 0f) }
    val openAlpha = remember(service.id) { Animatable(if (motionEnabled) 0f else 1f) }
    val detailScope = rememberCoroutineScope()
    var closing by remember(service.id) { mutableStateOf(false) }
    fun requestClose() {
        if (!motionEnabled) {
            onBack()
            return
        }
        if (closing) return
        closing = true
        detailScope.launch {
            val rotateJob = launch {
                openRotation.animateTo(14f, tween(260, easing = FastOutSlowInEasing))
            }
            val fadeJob = launch {
                openAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            }
            rotateJob.join()
            fadeJob.join()
            onBack()
        }
    }
    BackHandler { requestClose() }
    LaunchedEffect(service.id) {
        if (motionEnabled) {
            val rotateJob = launch {
                openRotation.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
            }
            val fadeJob = launch {
                openAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            }
            rotateJob.join()
            fadeJob.join()
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = openRotation.value
                transformOrigin = TransformOrigin(0f, 0.5f)
                cameraDistance = 14f * density
                alpha = openAlpha.value
            }
    ) {
    LazyColumn(
        state = detailListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { requestClose() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = localizedUiText("Kembali"), tint = Ink)
                }
                Column {
                    Text("DETAIL LAYANAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(
                        service.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = Ink
                    )
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Same looping illustration as the home card, larger here.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        ServiceCardVisual(
                            serviceId = service.id,
                            fallbackIcon = service.icon,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(service.note, color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                    Text(service.longDescription, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
        }
        item { ServiceDetailSection("Masalah yang ditangani", service.problems) }
        item { ServiceDetailSection("Gejala umum", service.symptoms, WarningTint) }
        item { ServiceDetailSection("Manfaat", service.benefits, SuccessTint) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Prosedur pengerjaan",
                    color = BrandRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                service.procedures.forEachIndexed { index, procedure ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Text(
                            (index + 1).toString().padStart(2, '0'),
                            color = BrandRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(procedure, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }
        }
        item {
            Text(
                "Estimasi durasi dan biaya dikonfirmasi admin sebelum pengerjaan dimulai.",
                color = Muted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, PaleRed, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onBook,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text("Booking layanan ini", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(7.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
                OutlinedButton(onClick = onContact, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = BrandRed)
                    Spacer(Modifier.width(7.dp))
                    Text("Tanya admin")
                }
            }
        }
    }
    }
}

@Composable
private fun HomeScreen(
    homeListState: LazyListState,
    name: String,
    avatarUrl: String,
    onProfileClick: () -> Unit,
    latestBooking: BookingRecord?,
    paymentSettings: PaymentSettingsRecord,
    paymentMethods: List<PaymentMethodRecord> = emptyList(),
    paymentSettingsError: String,
    payingInvoiceId: String,
    onBook: () -> Unit,
    onOpenService: (String) -> Unit,
    onHistory: () -> Unit,
    onContact: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        state = homeListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("BENGKEL ANDALAN ANDA", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(
                    if (name.isBlank()) "Selamat datang" else "Halo, $name",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                    color = Ink
                )
                Text("Siap buat kendaraanmu kembali prima?", color = Muted, fontSize = 11.sp)
            }
        }
        item {
            AnimatedVisibility(
                visible = true,
                enter = if (RajawaliMotionEnabled) {
                    fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 10 }
                } else {
                    EnterTransition.None
                }
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF141414), Color(0xFF1C1C1C))))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        ) {
                            CarHeroIllustration(
                                Modifier
                                    .align(Alignment.Center)
                                    .fillMaxHeight()
                                    .fillMaxWidth(.66f)
                            )
                            Row(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 12.dp, end = 12.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xCC141414))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PulsingStatusDot()
                                Spacer(Modifier.width(6.dp))
                                Text("SIAP MELAYANI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
                            }
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Rawat kendaraan, jalan lebih tenang.",
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = Color(0xFFD7D7DB),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(9.dp))
                            Button(
                                onClick = onBook,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Text("Booking servis", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(7.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
        item {
            SectionHeading("Layanan populer", "PILIH KEBUTUHAN")
        }
        itemsIndexed(serviceOptions.chunked(3)) { index, row ->
            AnimatedVisibility(
                visible = true,
                enter = if (RajawaliMotionEnabled) {
                    fadeIn(tween(260, delayMillis = index * 55)) +
                        slideInVertically(tween(260, delayMillis = index * 55)) { it / 12 }
                } else {
                    EnterTransition.None
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { service ->
                        val interactionSource = remember(service.title) { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val cardScale by animateFloatAsState(
                            targetValue = if (RajawaliMotionEnabled && pressed) .96f else 1f,
                            animationSpec = if (RajawaliMotionEnabled) {
                                spring(dampingRatio = .68f, stiffness = 650f)
                            } else {
                                snap()
                            },
                            label = "service-card-scale-${service.title}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (RajawaliMotionEnabled && pressed) 1.12f else 1f,
                            animationSpec = if (RajawaliMotionEnabled) {
                                spring(dampingRatio = .65f, stiffness = 700f)
                            } else {
                                snap()
                            },
                            label = "service-icon-scale-${service.title}"
                        )
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(118.dp)
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onOpenService(service.id) }
                                ),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Panel)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // Animated illustration drawn directly on the
                                // card surface (no stage background); falls back
                                // to the static icon inside ServiceCardVisual
                                // for unknown service ids.
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                ) {
                                    ServiceCardVisual(
                                        serviceId = service.id,
                                        fallbackIcon = service.icon,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    service.title,
                                    modifier = Modifier.height(30.dp),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    service.note,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(PaleRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CarRepair, contentDescription = null, tint = BrandRed, modifier = Modifier.size(32.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Pengecekan mesin", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                        Text("Diagnosa yang tepat, servis lebih terarah.", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Pilih Servis Mesin saat booking.", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandRed)
                    Column {
                        Text("Transparan dari awal.", fontWeight = FontWeight.Bold)
                        Text("Setiap pengerjaan dikonfirmasi sebelum dimulai.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = BrandRed)
                        Text("Tentang NEW RAJAWALI MOTOR", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "NEW RAJAWALI MOTOR adalah bengkel mobil di Kebumen. Bengkel ini beralamat di Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia dan melayani kebutuhan servis kendaraan pelanggan.",
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = BrandRed)
                        Text("Lokasi bengkel", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia",
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    OutlinedButton(onClick = { openMaps(context) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Buka Google Maps")
                    }
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = BrandRed)
                        Text("Butuh bantuan? Chat WhatsApp CS", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Tanya tentang layanan atau jadwal servis langsung lewat WhatsApp customer service.",
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    OutlinedButton(
                        onClick = {
                            openWhatsApp(
                                context,
                                "Halo NEW RAJAWALI MOTOR, saya ingin bertanya tentang layanan servis.",
                                paymentSettings.customerServiceWhatsapp
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Chat WhatsApp CS")
                    }
                }
            }
        }
        item { PaymentMethodsCard(paymentSettings, paymentSettingsError, paymentMethods) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeading("Booking servis", "UPDATE TERBARU", Modifier.weight(1f))
                TextButton(onClick = onHistory) { Text("Lihat semua", color = BrandRed) }
            }
        }
        item {
            if (latestBooking == null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onBook),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Row(
                        Modifier.padding(17.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandRed)
                        Column(Modifier.weight(1f)) {
                            Text("Belum ada jadwal servis", fontWeight = FontWeight.Bold)
                            Text("Atur booking pertamamu sekarang", color = Muted, fontSize = 12.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandRed)
                    }
                }
            } else {
                BookingCard(latestBooking)
            }
        }
        item {
            TextButton(onClick = onContact, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = BrandRed)
                Spacer(Modifier.width(8.dp))
                Text("Butuh bantuan? Chat NEW RAJAWALI MOTOR", color = BrandRed)
            }
        }
    }
}

@Composable
private fun CarHeroIllustration(modifier: Modifier = Modifier) {
    val blueAccent = BlueAccent
    val motionEnabled = RajawaliMotionEnabled
    val transition = if (motionEnabled) rememberInfiniteTransition(label = "hero-car-motion") else null
    val bobState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero-car-float"
        )
    } else remember { mutableStateOf(0f) }
    val wheelRotationState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(4600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero-wheel-rotation"
        )
    } else remember { mutableStateOf(0f) }
    val glowState = if (transition != null) {
        transition.animateFloat(
            initialValue = .24f,
            targetValue = .62f,
            animationSpec = infiniteRepeatable(
                animation = tween(1300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero-car-glow"
        )
    } else remember { mutableStateOf(.4f) }
    val bob by bobState
    val wheelRotation by wheelRotationState
    val glow by glowState

    Canvas(modifier.graphicsLayer { translationY = bob }) {
        val unitScale = min(size.width / 340f, size.height / 190f)
        val left = (size.width - 340f * unitScale) / 2f
        val top = (size.height - 190f * unitScale) / 2f
        withTransform({
            translate(left, top)
            scale(unitScale, unitScale, pivot = Offset.Zero)
        }) {
            drawCircle(
                color = Color(0x22258BFF).copy(alpha = glow),
                radius = 72f,
                center = Offset(194f, 104f)
            )
            drawArc(
                color = Color(0x66258BFF),
                startAngle = wheelRotation * .45f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(254f, 20f),
                size = Size(76f, 76f),
                style = Stroke(width = 1.6f)
            )
            drawCircle(Color(0xFFFFFFFF), 3.5f, Offset(292f, 58f))
            drawLine(
                color = Color(0x446F747F),
                start = Offset(24f, 163f),
                end = Offset(318f, 163f),
                strokeWidth = 1.4f
            )
            drawRoundRect(
                color = Color(0x1A258BFF),
                topLeft = Offset(55f, 150f),
                size = Size(245f, 9f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f)
            )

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
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFFFF), blueAccent, Color(0xFFE00027)),
                    start = Offset(90f, 50f),
                    end = Offset(245f, 150f)
                )
            )
            drawPath(body, color = Color(0xFFFFFFFF), style = Stroke(width = 1.2f))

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
            drawPath(rearWindow, color = Color(0xFF19232C))
            drawPath(frontWindow, color = Color(0xFF19232C))
            drawLine(Color(0xFF63717B), Offset(151f, 57f), Offset(161f, 55f), 1.4f)
            drawLine(Color(0xFF687780), Offset(194f, 59f), Offset(206f, 61f), 1.2f)
            drawLine(Color(0xFFFFFFFF), Offset(178f, 88f), Offset(178f, 126f), 1.2f)
            drawRoundRect(
                color = Color(0xFFFFFFFF),
                topLeft = Offset(296f, 108f),
                size = Size(7f, 11f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f)
            )
            drawRoundRect(
                color = Color(0xFFE00027),
                topLeft = Offset(37f, 108f),
                size = Size(7f, 12f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f)
            )

            carWheelCenters.forEach { wheelX ->
                val center = Offset(wheelX, 133f)
                drawCircle(Color(0xFF090B0F), 29f, center)
                drawCircle(Color(0xFF5B6068), 21f, center, style = Stroke(width = 2f))
                drawCircle(Color(0xFF141414), 16f, center)
                repeat(6) { spoke ->
                    val radians = Math.toRadians((wheelRotation + spoke * 60f).toDouble())
                    val cosine = cos(radians).toFloat()
                    val sine = sin(radians).toFloat()
                    drawLine(
                        Color(0xFFB8BDC3),
                        Offset(center.x + cosine * 5f, center.y + sine * 5f),
                        Offset(center.x + cosine * 13f, center.y + sine * 13f),
                        strokeWidth = 2f
                    )
                }
                drawCircle(Color(0xFFFFFFFF), 4f, center)
                drawCircle(Color(0xFFFFFFFF), 1.8f, center)
            }
        }
    }
}

@Composable
private fun PulsingStatusDot() {
    val transition = if (RajawaliMotionEnabled) rememberInfiniteTransition(label = "status-dot-pulse") else null
    val scaleState = if (transition != null) {
        transition.animateFloat(
            initialValue = .82f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "status-dot-scale"
        )
    } else remember { mutableStateOf(1f) }
    val scale by scaleState
    Box(
        Modifier
            .size(7.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(BrandRed)
    )
}

@Composable
private fun BookingScreen(
    draft: BookingDraft,
    services: Set<String>,
    step: Int,
    submittedId: String?,
    busy: Boolean,
    error: String,
    sessionEmail: String?,
    onDraftChange: (BookingDraft) -> Unit,
    onServicesChange: (Set<String>) -> Unit,
    onStepChange: (Int) -> Unit,
    onErrorChange: (String) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    onHistory: () -> Unit,
    onContact: () -> Unit,
    onAccount: () -> Unit
) {
    val formScrollState = rememberScrollState()
    val continueInteractionSource = remember { MutableInteractionSource() }
    LaunchedEffect(step, submittedId) {
        formScrollState.animateScrollTo(0)
    }

    if (submittedId != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(formScrollState)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandRed, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(16.dp))
            Text("BOOKING TERCATAT", color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Siap, kami tunggu!", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Gunakan kode ini untuk melihat status booking.", color = Muted)
            Spacer(Modifier.height(15.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = PaleRed) {
                Text(submittedId, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), color = DeepRed, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text("${formatDate(draft.date)} · ${draft.time} WIB", color = Muted)
            Spacer(Modifier.height(18.dp))
            Button(onClick = onContact, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.Person, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Konfirmasi via WhatsApp")
            }
            OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text("Lihat status booking")
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(formScrollState)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)) {
                Text("Kembali")
            }
            Column {
                Text("BOOKING SERVIS", color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Atur kunjunganmu", fontWeight = FontWeight.Bold, fontSize = 23.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(4) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            animateColorAsState(
                                targetValue = if (step >= index) BrandRed else PanelSoft,
                                animationSpec = if (RajawaliMotionEnabled) tween(220) else snap(),
                                label = "booking-step-$index"
                            ).value
                        )
                )
            }
        }
        Column {
            Text("LANGKAH ${step + 1} DARI 4", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(listOf("Pilih layanan", "Data kendaraan", "Jadwal & kontak", "Ringkasan")[step], fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (step) {
            0 -> {
                Text("Apa yang perlu diservis?", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("Pilih satu atau beberapa layanan.", color = Muted)
                serviceOptions.forEach { service ->
                    val selected = service.title in services
                    val cardColor by animateColorAsState(
                        targetValue = if (selected) PaleRed else Panel,
                        animationSpec = if (RajawaliMotionEnabled) tween(180) else snap(),
                        label = "service-selection-${service.title}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (RajawaliMotionEnabled && selected) 1.12f else 1f,
                        animationSpec = if (RajawaliMotionEnabled) {
                            spring(dampingRatio = .65f, stiffness = 700f)
                        } else {
                            snap()
                        },
                        label = "booking-service-icon-${service.title}"
                    )
                    val interactionSource = remember(service.title) { MutableInteractionSource() }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(interactionSource, .975f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    onServicesChange(if (selected) services - service.title else services + service.title)
                                    onErrorChange("")
                                }
                            ),
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                service.icon,
                                contentDescription = null,
                                tint = BrandRed,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(service.title, fontWeight = FontWeight.Bold)
                                Text(service.note, color = Muted, fontSize = 12.sp)
                            }
                            if (selected) Icon(Icons.Filled.Check, contentDescription = localizedUiText("Dipilih"), tint = BrandRed)
                        }
                    }
                }
            }

            1 -> {
                Text("Ceritakan kendaraanmu.", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("Supaya kami bisa menyiapkan teknisi yang tepat.", color = Muted)
                VehicleTypePicker(value = draft.vehicleType, onChange = { onDraftChange(draft.copy(vehicleType = it)) })
                RajawaliTextField(
                    value = draft.brand,
                    onValueChange = { onDraftChange(draft.copy(brand = it)) },
                    label = { Text("Merek") },
                    placeholder = { Text("Toyota") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    value = draft.model,
                    onValueChange = { onDraftChange(draft.copy(model = it)) },
                    label = { Text("Model") },
                    placeholder = { Text("Innova") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    value = draft.plate,
                    onValueChange = { onDraftChange(draft.copy(plate = it)) },
                    label = { Text("Nomor polisi") },
                    placeholder = { Text("B 1234 XX") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    value = draft.year.orEmpty(),
                    onValueChange = { onDraftChange(draft.copy(year = it.filter(Char::isDigit).take(4).ifBlank { null })) },
                    label = { Text("Tahun (opsional)") },
                    placeholder = { Text("2022") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            2 -> {
                Text("Pilih waktu yang nyaman.", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("Kami akan menghubungi untuk konfirmasi.", color = Muted)
                Text(
                    "Jam yang sudah lewat tidak dapat dipilih. Ketersediaan slot dikonfirmasi saat booking dikirim.",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall
                )
                RajawaliTextField(
                    value = draft.name,
                    onValueChange = { onDraftChange(draft.copy(name = it)) },
                    label = { Text("Nama lengkap") },
                    placeholder = { Text("Nama kamu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    value = draft.phone,
                    onValueChange = { onDraftChange(draft.copy(phone = it)) },
                    label = { Text("Nomor WhatsApp") },
                    placeholder = { Text("08xx xxxx xxxx") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DateChooser(date = draft.date, onDateChange = { onDraftChange(draft.copy(date = it)) })
                Text("Pilih jam", fontWeight = FontWeight.SemiBold)
                val slotDate = runCatching { LocalDate.parse(draft.date) }.getOrNull()
                val currentDateTime = LocalDateTime.now(ZoneId.of("Asia/Jakarta"))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    bookingSlots.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { slot ->
                                val selected = draft.time == slot
                                val slotTime = LocalTime.parse(slot)
                                val slotInFuture = slotDate?.let {
                                    isBookingSlotInFuture(it, slotTime, currentDateTime)
                                } == true
                                val interactionSource = remember(slot) { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = {
                                        val stillInFuture = slotDate?.let {
                                            isBookingSlotInFuture(
                                                it,
                                                slotTime,
                                                LocalDateTime.now(ZoneId.of("Asia/Jakarta"))
                                            )
                                        } == true
                                        if (stillInFuture) {
                                            onDraftChange(draft.copy(time = slot))
                                        } else {
                                            onErrorChange("Waktu booking sudah lewat. Pilih tanggal atau jam yang akan datang.")
                                        }
                                    },
                                    enabled = slotInFuture,
                                    interactionSource = interactionSource,
                                    modifier = Modifier.weight(1f).pressScale(interactionSource, .95f),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (selected) BrandRed else Ink
                                    ),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 9.dp)
                                ) {
                                    Text(slot, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
                RajawaliTextField(
                    value = draft.complaint,
                    onValueChange = { onDraftChange(draft.copy(complaint = it)) },
                    label = { Text("Keluhan kendaraan") },
                    placeholder = { Text("Ceritakan keluhan yang dirasakan...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (sessionEmail != null) {
                    Text("✓ Booking akan tersimpan di akun $sessionEmail", color = Muted, fontSize = 12.sp)
                } else {
                    TextButton(onClick = onAccount) {
                        Icon(Icons.Filled.Person, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Masuk agar booking tersimpan di akunmu", color = BrandRed)
                    }
                }
            }

            else -> {
                Text("Periksa detail booking", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("Pastikan informasi di bawah sudah benar sebelum dikirim.", color = Muted)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BookingSummaryRow("Layanan", services.joinToString(", "))
                        HorizontalDivider()
                        BookingSummaryRow(
                            "Kendaraan",
                            listOf(draft.vehicleType, draft.brand, draft.model)
                                .filter(String::isNotBlank)
                                .joinToString(" ")
                        )
                        BookingSummaryRow("Nomor polisi", draft.plate)
                        HorizontalDivider()
                        BookingSummaryRow("Tanggal", formatDate(draft.date))
                        BookingSummaryRow("Jam", "${draft.time} WIB")
                        BookingSummaryRow("Nama", draft.name)
                        BookingSummaryRow("WhatsApp", draft.phone)
                        HorizontalDivider()
                        BookingSummaryRow("Keluhan", draft.complaint)
                        if (sessionEmail != null) {
                            BookingSummaryRow("Akun", sessionEmail)
                        }
                    }
                }
                TextButton(onClick = { onStepChange(0) }, modifier = Modifier.align(Alignment.End)) {
                    Text("Ubah layanan")
                }
            }
        }
        }

        if (error.isNotBlank()) ErrorMessage(error)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${services.size} layanan dipilih", color = Muted, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    when (step) {
                        0 -> if (services.isEmpty()) {
                            onErrorChange("Pilih setidaknya satu layanan untuk lanjut.")
                        } else {
                            onErrorChange("")
                            onStepChange(1)
                        }
                        1 -> if (draft.vehicleType.isNotBlank() && draft.brand.isNotBlank() &&
                            draft.model.isNotBlank() && draft.plate.isNotBlank()
                        ) {
                            onErrorChange("")
                            onStepChange(2)
                        } else {
                            onErrorChange("Lengkapi jenis, merek, model, dan nomor polisi kendaraan.")
                        }
                        2 -> if (draft.name.isNotBlank() && draft.phone.isNotBlank() &&
                            draft.complaint.isNotBlank() && draft.date.isNotBlank() && draft.time.isNotBlank()
                        ) {
                            val slotDate = runCatching { LocalDate.parse(draft.date) }.getOrNull()
                            val slotTime = runCatching { LocalTime.parse(draft.time) }.getOrNull()
                            if (slotDate == null || slotTime == null ||
                                !isBookingSlotInFuture(
                                    slotDate,
                                    slotTime,
                                    LocalDateTime.now(ZoneId.of("Asia/Jakarta"))
                                )
                            ) {
                                onErrorChange("Waktu booking sudah lewat. Pilih tanggal atau jam yang akan datang.")
                            } else if (!isValidBookingPhone(draft.phone)) {
                                onErrorChange("Masukkan nomor WhatsApp yang valid (8-15 digit).")
                            } else {
                                onErrorChange("")
                                onStepChange(3)
                            }
                        } else {
                            onErrorChange("Lengkapi nama, WhatsApp, keluhan, tanggal, dan jam servis.")
                        }
                        else -> onSubmit()
                    }
                },
                interactionSource = continueInteractionSource,
                enabled = !busy,
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.pressScale(continueInteractionSource, .96f)
            ) {
                Text(if (busy) "Menyimpan..." else if (step == 3) "Kirim booking" else "Lanjut")
                Spacer(Modifier.width(6.dp))
                if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun BookingSummaryRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun VehicleTypePicker(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(value.ifBlank { "Pilih jenis kendaraan" }, modifier = Modifier.weight(1f), color = if (value.isBlank()) Muted else Ink)
            Icon(Icons.Filled.Build, contentDescription = null, tint = BrandRed)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            vehicleTypes.forEach { vehicle ->
                DropdownMenuItem(
                    text = { Text(vehicle) },
                    onClick = {
                        onChange(vehicle)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DateChooser(date: String, onDateChange: (String) -> Unit) {
    var showCalendar by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showCalendar = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandRed)
        Spacer(Modifier.width(8.dp))
        Text(formatDate(date), color = Ink)
    }
    if (showCalendar) {
        val today = LocalDate.now(ZoneId.of("Asia/Jakarta"))
        RajawaliMotorCalendarDialog(
            initialDate = runCatching { LocalDate.parse(date) }.getOrElse { today },
            minDate = today,
            maxDate = today.plusDays(13),
            onDateSelected = {
                onDateChange(it.toString())
                showCalendar = false
            },
            onDismiss = { showCalendar = false }
        )
    }
}

@Composable
private fun ChatScreen(
    customerId: String?,
    signedIn: Boolean,
    messages: List<ChatTurn>,
    input: String,
    busy: Boolean,
    notice: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onQuickQuestion: (String) -> Unit,
    onAccount: () -> Unit,
    onContact: () -> Unit
) {
    var showingSupportChat by rememberSaveable { mutableStateOf(false) }
    if (showingSupportChat) {
        CustomerSupportChat(
            customerId = customerId,
            onBack = { showingSupportChat = false },
            onAccount = onAccount
        )
        return
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text("ASISTEN NEW RAJAWALI MOTOR", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Ada yang bisa dibantu?", fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Tanyakan servis, booking, atau cara menggunakan aplikasi.", color = Muted, fontSize = 13.sp)
        }
        OutlinedButton(
            onClick = { showingSupportChat = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Chat langsung dengan admin")
        }

        if (!signedIn) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("FAQ siap menjawab tanpa login", fontWeight = FontWeight.Bold)
                    Text("Masuk untuk chat langsung dengan admin. WhatsApp juga tetap tersedia.", color = Muted, fontSize = 13.sp)
                    Button(onClick = onAccount, modifier = Modifier.fillMaxWidth()) { Text("Masuk / buat akun") }
                    OutlinedButton(onClick = onContact, modifier = Modifier.fillMaxWidth()) { Text("Hubungi admin") }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    ChatBubble(
                        text = "Halo! Saya asisten NEW RAJAWALI MOTOR. Saya bisa membantu pertanyaan umum. Untuk harga, ketersediaan jadwal, atau status kendaraan yang spesifik, saya akan arahkan ke admin.",
                        fromCustomer = false
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Servis apa saja yang tersedia?",
                            "Bagaimana cara membuat booking?",
                            "Metode pembayaran apa yang tersedia?"
                        ).forEach { question ->
                            OutlinedButton(
                                onClick = { onQuickQuestion(question) },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(question, modifier = Modifier.fillMaxWidth()) }
                        }
                    }
                }
            }
            itemsIndexed(messages) { _, message ->
                ChatBubble(
                    text = message.content,
                    fromCustomer = message.role == "user",
                    fromFaq = message.source == "faq"
                )
            }
            if (busy) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Asisten sedang menyiapkan jawaban...", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }

        if (notice.isNotBlank()) {
            Text(notice, color = Muted, fontSize = 12.sp)
        }

        Row(
            Modifier.fillMaxWidth().imePadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RajawaliTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                label = { Text("Tulis pesan") },
                maxLines = 3,
                enabled = !busy
            )
            Button(
                onClick = onSend,
                enabled = !busy && input.isNotBlank(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 15.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Kirim")
            }
        }
    }
}

@Composable
private fun ChatBubble(text: String, fromCustomer: Boolean, fromFaq: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromCustomer) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(.88f),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (fromCustomer) 16.dp else 4.dp,
                bottomEnd = if (fromCustomer) 4.dp else 16.dp
            ),
            color = if (fromCustomer) BrandRed else BlueAccent
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (fromFaq && !fromCustomer) {
                    Text("FAQ NEW RAJAWALI MOTOR", color = Color.White.copy(alpha = .85f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(text, color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    code: String,
    phone: String,
    plate: String,
    result: BookingStatusResult?,
    error: String,
    busy: Boolean,
    bookings: List<BookingRecord>,
    signedIn: Boolean,
    onCodeChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onPlateChange: (String) -> Unit,
    onLookup: () -> Unit,
    onAccount: () -> Unit,
    onBooking: () -> Unit,
    accountError: String
) {
    val context = LocalContext.current
    var historyQuery by rememberSaveable { mutableStateOf("") }
    var historyFilter by rememberSaveable { mutableStateOf(CustomerBookingFilter.ALL) }
    val visibleBookings = remember(bookings, historyQuery, historyFilter) {
        filterCustomerBookings(bookings, historyQuery, historyFilter)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PERJALANAN SERVIS", color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Status booking", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cari booking kamu", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Gunakan kode booking atau lengkapi nomor telepon dan plat kendaraan.", color = Muted, fontSize = 13.sp)
                    RajawaliTextField(
                        value = code,
                        onValueChange = onCodeChange,
                        label = { Text("Kode booking (opsional)") },
                        placeholder = { Text("RJW-001") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RajawaliTextField(
                        value = phone,
                        onValueChange = onPhoneChange,
                        label = { Text("Nomor telepon saat booking") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RajawaliTextField(
                        value = plate,
                        onValueChange = onPlateChange,
                        label = { Text("Plat kendaraan") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = onLookup,
                        enabled = !busy && (code.isNotBlank() || (phone.isNotBlank() && plate.isNotBlank())),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        else Text("Cek status")
                    }
                    if (error.isNotBlank()) ErrorMessage(error)
                    if (result != null) {
                        HorizontalDivider()
                        Text("${result.displayCode()} · ${result.brand} ${result.model}", color = Muted, fontSize = 12.sp)
                        Text(result.status, color = BrandRed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${formatDate(result.bookingDate)} · ${result.bookingTime} WIB", color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("AKUN SAYA", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Riwayat servis", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                if (signedIn) {
                    Surface(shape = CircleShape, color = PaleRed) {
                        Text("${bookings.size}", modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp), color = BrandRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (signedIn && bookings.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RajawaliTextField(
                        value = historyQuery,
                        onValueChange = { historyQuery = it },
                        label = { Text("Cari booking") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomerBookingFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = historyFilter == filter,
                                onClick = { historyFilter = filter },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }
            }
        }
        if (!signedIn) {
            item {
                EmptyStateCard(
                    title = "Simpan riwayatmu.",
                    detail = "Masuk ke akun pelanggan untuk melihat booking dan statusnya di satu tempat.",
                    action = "Masuk akun",
                    onAction = onAccount
                )
            }
        } else if (bookings.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Belum ada riwayat servis",
                    detail = "Booking pertamamu akan muncul di halaman ini.",
                    action = "Buat booking",
                    onAction = onBooking
                )
            }
        } else {
            if (visibleBookings.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Tidak ada booking yang cocok",
                        detail = "Ubah kata pencarian atau pilih filter lain.",
                        action = "Hapus pencarian",
                        onAction = {
                            historyQuery = ""
                            historyFilter = CustomerBookingFilter.ALL
                        }
                    )
                }
            } else {
                items(visibleBookings, key = BookingRecord::id) { booking -> BookingCard(booking) }
            }
        }
        if (accountError.isNotBlank()) item { ErrorMessage(accountError) }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = BrandRed)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("NEW RAJAWALI MOTOR · Kebumen", fontWeight = FontWeight.Bold)
                        Text("Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia", color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { openMaps(context) }) { Text("Peta", color = BrandRed) }
                }
            }
        }
    }
}

@Composable
private fun AccountScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    authLoading: Boolean,
    signedInEmail: String?,
    modeSignup: Boolean,
    email: String,
    password: String,
    busy: Boolean,
    dataLoading: Boolean,
    bookingCount: Int,
    bookings: List<BookingRecord>,
    invoices: List<InvoiceRecord>,
    invoiceItems: List<InvoiceItemRecord>,
    invoicePayments: List<InvoicePaymentRecord>,
    paymentProofs: List<PaymentProofRecord>,
    archivedHistory: Set<String>,
    billingProposals: List<BillingProposalRecord>,
    paymentSettings: PaymentSettingsRecord,
    paymentMethods: List<PaymentMethodRecord> = emptyList(),
    paymentSettingsError: String,
    payingInvoiceId: String,
    submittingProposalId: String,
    error: String,
    notice: String,
    profile: ProfileRecord?,
    avatarUrl: String,
    profileBusy: Boolean,
    accountSection: String,
    onAccountSectionChange: (String) -> Unit,
    accountDeletionBusy: Boolean = false,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onProfileChange: (String, String) -> Unit,
    onSaveProfile: () -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    onRemoveAvatar: () -> Unit,
    onToggleMode: () -> Unit,
    onEmailSubmit: () -> Unit,
    onPasswordReset: (String) -> Unit,
    onPasswordUpdate: (String) -> Unit,
    onGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onOpenPrivacy: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onHistory: () -> Unit,
    onPay: (InvoiceRecord, Double, String) -> Unit,
    onSubmitProof: (InvoiceRecord, Double, String, Uri, String, String) -> Unit,
    onRespondToProposal: (BillingProposalRecord, String) -> Unit,
    onConfirmProposalUnpaid: (BillingProposalRecord) -> Unit,
    onSubmitProposalProof: (BillingProposalRecord, Uri, String, String) -> Unit,
    onContact: () -> Unit
) {
    val context = LocalContext.current
    val visibleBillingProposals = billingProposals.filterNot {
        "billing_proposal:${it.id}" in archivedHistory
    }
    // accountSection is hoisted to the root (see RajawaliMotorNativeApp) so
    // it survives switching away from this tab and can be driven by push
    // deep links; it is no longer owned by this composable.
    var showDeleteAccountConfirm by rememberSaveable { mutableStateOf(false) }
    // BillingProposalCard proof-form open state, hoisted here so switching
    // account sections (which disposes the payments list) does not reset
    // an open proof form. Keyed by proposal id.
    var proofFormOpenProposalIds by rememberSaveable(stateSaver = selectedServicesSaver) {
        mutableStateOf(emptySet<String>())
    }
    // Central picker: selection survives process death in the Activity-root
    // UploadSelections store; the root clears "cust_avatar" only after a
    // successful avatar upload (or explicit remove/cancel here).
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val pendingAvatarUriString by uploadSelections.rememberSelection("cust_avatar")
    val pendingAvatarUri = pendingAvatarUriString?.let(Uri::parse)
    var resetPasswordMode by rememberSaveable { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    val passwordValidationError = validatePasswordReset(newPassword, confirmNewPassword)
        .takeIf { newPassword.isNotBlank() || confirmNewPassword.isNotBlank() }
    LaunchedEffect(signedInEmail) {
        if (signedInEmail != null) {
            resetPasswordMode = false
            newPassword = ""
            confirmNewPassword = ""
        }
    }
    val googleInteractionSource = remember { MutableInteractionSource() }
    // No local avatar picker: MainActivity's central launcher writes the
    // picked uri into UploadSelections("cust_avatar"), observed above.
    val accountListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    if (showDeleteAccountConfirm) {
        AccountDeletionConfirmDialog(
            busy = accountDeletionBusy,
            onDismiss = { showDeleteAccountConfirm = false },
            onConfirm = {
                showDeleteAccountConfirm = false
                onDeleteAccount()
            }
        )
    }
    LazyColumn(
        state = accountListState,
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("AKUN PELANGGAN", color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Akun saya", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (signedInEmail != null) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "profile" to "Profil",
                        "payments" to "Pembayaran",
                        "settings" to "Pengaturan"
                    ).forEach { (section, label) ->
                        FilterChip(
                            selected = accountSection == section,
                            onClick = { onAccountSectionChange(section) },
                            label = { Text(localizedUiText(label)) }
                        )
                    }
                }
            }
        }
        if (signedInEmail == null || accountSection == "settings") item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Tampilan aplikasi", fontWeight = FontWeight.SemiBold)
                        Text(if (darkTheme) "Mode gelap" else "Mode terang", color = Muted, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onToggleTheme) {
                        Text(if (darkTheme) "Gunakan terang" else "Gunakan gelap")
                    }
                }
            }
        }
        if (signedInEmail == null || accountSection == "settings") item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Bahasa aplikasi", fontWeight = FontWeight.SemiBold)
                    AppLanguagePicker(language, onLanguageChange)
                }
            }
        }
        if (signedInEmail != null && accountSection == "settings") item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ubah password", fontWeight = FontWeight.Bold)
                    Text(
                        "Gunakan setidaknya 8 karakter. Tautan pemulihan email juga akan membuka akun ini.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                    RajawaliTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it.take(128) },
                        label = { Text("Password baru") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RajawaliTextField(
                        value = confirmNewPassword,
                        onValueChange = { confirmNewPassword = it.take(128) },
                        label = { Text("Konfirmasi password baru") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (passwordValidationError != null) ErrorMessage(passwordValidationError)
                    Button(
                        onClick = {
                            if (validatePasswordReset(newPassword, confirmNewPassword) == null) {
                                onPasswordUpdate(newPassword)
                            }
                        },
                        enabled = !busy && passwordValidationError == null &&
                            newPassword.isNotBlank() && confirmNewPassword.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        else Text("Simpan password baru")
                    }
                }
            }
        }
        if (authLoading) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(12.dp))
                    Text("Memeriksa akun...")
                }
            }
        } else if (signedInEmail != null) {
            if (accountSection == "profile") item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(PaleRed),
                            contentAlignment = Alignment.Center
                        ) {
                            if (pendingAvatarUri != null || avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = pendingAvatarUri ?: avatarUrl,
                                    contentDescription = localizedUiText("Avatar profil"),
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = BrandRed)
                            }
                        }
                        Text("MASUK SEBAGAI", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(profile?.fullName?.takeIf(String::isNotBlank) ?: signedInEmail, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        RajawaliTextField(
                            value = profile?.fullName.orEmpty(),
                            onValueChange = { onProfileChange(it.take(120), profile?.phone.orEmpty()) },
                            label = { Text("Nama lengkap") },
                            singleLine = true,
                            enabled = !profileBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RajawaliTextField(
                            value = profile?.phone.orEmpty(),
                            onValueChange = { onProfileChange(profile?.fullName.orEmpty(), it.take(30)) },
                            label = { Text("Nomor telepon") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            enabled = !profileBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { uploadLauncher.launch("cust_avatar", arrayOf("image/jpeg", "image/png", "image/webp", "image/heic", "image/heif")) },
                                enabled = !profileBusy && profile != null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(localizedUiText(if (pendingAvatarUri == null) "Pilih avatar" else "Ganti avatar"))
                            }
                            CameraCaptureButton(
                                selectionKey = "cust_avatar",
                                enabled = !profileBusy && profile != null,
                                modifier = Modifier.weight(1f),
                                onDenied = {
                                    uploadLauncher.launch("cust_avatar", arrayOf("image/jpeg", "image/png", "image/webp", "image/heic", "image/heif"))
                                }
                            )
                        }
                        if (pendingAvatarUri != null) {
                            Text(
                                localizedUiText("Pratinjau foto baru"),
                                color = Muted,
                                fontSize = 12.sp
                            )
                            Button(
                                onClick = { onUploadAvatar(pendingAvatarUri!!) },
                                enabled = !profileBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (profileBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                else Text(localizedUiText("Simpan foto profil"))
                            }
                            TextButton(
                                onClick = { uploadSelections.clear("cust_avatar") },
                                enabled = !profileBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(localizedUiText("Batalkan pilihan foto"))
                            }
                        } else if (profile?.avatarPath != null) {
                            TextButton(
                                onClick = onRemoveAvatar,
                                enabled = !profileBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(localizedUiText("Hapus foto profil"))
                            }
                        }
                        Button(onClick = onSaveProfile, enabled = !profileBusy && !profile?.fullName.isNullOrBlank(), modifier = Modifier.fillMaxWidth()) {
                            Text(if (profileBusy) "Menyimpan..." else "Simpan profil")
                        }
                        Text("Booking setelah login akan otomatis tersimpan di akun ini.", color = Muted)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandRed)
                            Spacer(Modifier.width(8.dp))
                            Text("Booking tersimpan", modifier = Modifier.weight(1f))
                            if (dataLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("$bookingCount", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
                            Text("Lihat riwayat booking")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                        TextButton(onClick = onOpenPrivacy, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Kebijakan Privasi", color = Muted, fontSize = 12.sp)
                        }
                        TextButton(onClick = onSignOut, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandRed)
                            Spacer(Modifier.width(6.dp))
                            Text("Keluar dari akun", color = BrandRed)
                        }
                        TextButton(
                            onClick = { showDeleteAccountConfirm = true },
                            enabled = !busy && !accountDeletionBusy,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Hapus akun", color = BrandRed)
                        }
                    }
                }
            }
            if (accountSection == "payments") {
            item {
                SectionHeading("Tagihan & invoice", "PEMBAYARAN")
            }
            item { PaymentMethodsCard(paymentSettings, paymentSettingsError, paymentMethods) }
            item { SectionHeading("Penawaran tagihan", "MENUNGGU PERSETUJUAN") }
            if (visibleBillingProposals.isEmpty()) {
                item {
                    Text(
                        "Penawaran servis yang dikirim admin akan muncul di sini untuk ditinjau sebelum invoice resmi dibuat.",
                        color = Muted,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            } else {
                items(visibleBillingProposals, key = { "billing-proposal-${it.id}" }) { proposal ->
                    BillingProposalCard(
                        proposal = proposal,
                        booking = bookings.find { it.id == proposal.bookingId },
                        showProofForm = proposal.id in proofFormOpenProposalIds,
                        onShowProofFormChange = { open ->
                            proofFormOpenProposalIds = if (open) {
                                proofFormOpenProposalIds + proposal.id
                            } else {
                                proofFormOpenProposalIds - proposal.id
                            }
                        },
                        busy = submittingProposalId == proposal.id,
                        onRespond = { decision -> onRespondToProposal(proposal, decision) },
                        onConfirmUnpaid = { onConfirmProposalUnpaid(proposal) },
                        onSubmitProof = { uri, date, note -> onSubmitProposalProof(proposal, uri, date, note) }
                    )
                }
            }
            if (invoices.isEmpty()) {
                item {
                    Text(
                        "Invoice resmi yang diterbitkan admin akan muncul di sini untuk dibayar atau dicetak.",
                        color = Muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(invoices, key = InvoiceRecord::id) { invoice ->
                    InvoiceCard(
                        invoice = invoice,
                        booking = bookings.find { it.id == invoice.bookingId },
                        invoiceItems = invoiceItems.filter { it.invoiceId == invoice.id },
                        invoicePayments = invoicePayments.filter { it.invoiceId == invoice.id },
                        paymentProofs = paymentProofs.filter { it.invoiceId == invoice.id },
                        archivedHistory = archivedHistory,
                        paymentSettings = paymentSettings,
                        availableMethods = paymentMethods,
                        busy = payingInvoiceId == invoice.id,
                        onPay = onPay,
                        onSubmitProof = onSubmitProof
                    )
                }
            }
            }
        } else {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = BrandRed, modifier = Modifier.size(30.dp))
                        Text(if (modeSignup) "Buat akun pelanggan" else "Selamat datang kembali", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(
                            if (modeSignup) "Pantau booking servis dan statusnya kapan saja."
                            else "Masuk untuk melihat riwayat booking servis kamu.",
                            color = Muted
                        )
                        RajawaliTextField(
                            value = email,
                            onValueChange = onEmailChange,
                            label = { Text("Email") },
                            placeholder = { Text("nama@email.com") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!resetPasswordMode) {
                            RajawaliTextField(
                                value = password,
                                onValueChange = onPasswordChange,
                                label = { Text("Password") },
                                placeholder = { Text("Minimal 8 karakter") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (error.isNotBlank()) ErrorMessage(error)
                        if (notice.isNotBlank()) NoticeMessage(notice)
                        Button(
                            onClick = {
                                if (resetPasswordMode) onPasswordReset(email) else onEmailSubmit()
                            },
                            enabled = !busy && email.isNotBlank() &&
                                (resetPasswordMode || password.length >= 8),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                            else Text(
                                when {
                                    resetPasswordMode -> "Kirim tautan pemulihan"
                                    modeSignup -> "Buat akun"
                                    else -> "Masuk"
                                }
                            )
                        }
                        if (!modeSignup && !resetPasswordMode) {
                            OutlinedButton(
                                onClick = onGoogle,
                                enabled = !busy,
                                interactionSource = googleInteractionSource,
                                modifier = Modifier.fillMaxWidth().pressScale(googleInteractionSource, .96f)
                            ) {
                                Text("G", color = BrandRed, fontWeight = FontWeight.Black)
                                Spacer(Modifier.width(8.dp))
                                Text("Lanjutkan dengan Google")
                            }
                        }
                        TextButton(
                            onClick = onOpenPrivacy,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Kebijakan Privasi", color = Muted, fontSize = 12.sp)
                        }
                        if (!modeSignup) {
                            TextButton(
                                onClick = { resetPasswordMode = !resetPasswordMode },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    if (resetPasswordMode) "Kembali ke masuk" else "Lupa password?",
                                    color = BrandRed
                                )
                            }
                        }
                        if (!resetPasswordMode) {
                            TextButton(
                                onClick = {
                                    resetPasswordMode = false
                                    onToggleMode()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    if (modeSignup) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar",
                                    color = BrandRed
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Data pelanggan terlindungi.", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        if (error.isNotBlank() && signedInEmail != null) item { ErrorMessage(error) }
        if (notice.isNotBlank() && signedInEmail != null) item { NoticeMessage(notice) }
        item {
            OutlinedButton(onClick = onContact, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = BrandRed)
                Spacer(Modifier.width(7.dp))
                Text("Perlu bantuan? Hubungi NEW RAJAWALI MOTOR", color = BrandRed)
            }
        }
    }
}

@Composable
private fun PaymentMethodRows(methods: List<PaymentMethodRecord>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        methods.forEach { method ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(method.label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (!method.instructions.isNullOrBlank()) {
                    Text(method.instructions, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                }
                if (!method.bankName.isNullOrBlank() || !method.accountNumber.isNullOrBlank()) {
                    if (!method.bankName.isNullOrBlank()) {
                        Text(method.bankName, color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                    if (!method.accountNumber.isNullOrBlank()) {
                        Text(method.accountNumber, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    if (!method.accountName.isNullOrBlank()) {
                        Text("Atas nama ${method.accountName}", color = Muted, fontSize = 12.sp)
                    }
                }
                if (!method.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = method.imageUrl,
                        contentDescription = localizedUiText("Gambar ${method.label}"),
                        modifier = Modifier.width(240.dp).clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodsCard(
    settings: PaymentSettingsRecord,
    error: String,
    methods: List<PaymentMethodRecord> = emptyList()
) {
    val published = settings.enabledMethods.toSet()
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandRed)
                Spacer(Modifier.width(8.dp))
                Text("Metode pembayaran", fontWeight = FontWeight.Bold)
            }
            if (error.isNotBlank()) {
                Text(error, color = DeepRed, fontSize = 12.sp)
            } else if (methods.isNotEmpty()) {
                PaymentMethodRows(methods)
                Text(
                    "Pembayaran diverifikasi admin. Invoice resmi tersedia setelah tagihan lunas.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
            } else {
                if ("bank_transfer" in published && settings.bankAccountNumber.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(settings.bankName, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(settings.bankAccountNumber, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Atas nama ${settings.bankAccountName}", color = Muted, fontSize = 12.sp)
                    }
                } else if ("bank_transfer" in published) {
                    Text("Informasi rekening belum dilengkapi admin.", color = Muted, fontSize = 12.sp)
                }
                if ("qris" in published && settings.qrisImageUrl.isNotBlank()) {
                    Text("QRIS", color = BrandRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    AsyncImage(
                        model = settings.qrisImageUrl,
                        contentDescription = localizedUiText("QRIS pembayaran NEW RAJAWALI MOTOR"),
                        modifier = Modifier.width(240.dp).clip(RoundedCornerShape(10.dp))
                    )
                    StoredFileActions(
                        fileName = "QRIS pembayaran",
                        contentType = "image/jpeg",
                        onOpen = { settings.qrisImageUrl },
                        onDownload = { destination ->
                            writePublicDocument(context, settings.qrisImageUrl, destination)
                        }
                    )
                } else if ("qris" in published) {
                    Text("QRIS belum diunggah admin.", color = Muted, fontSize = 12.sp)
                }
                if ("midtrans" in published) {
                    Text("Pembayaran online melalui Midtrans tersedia saat memilih metode pada tagihan.", color = Muted, fontSize = 12.sp)
                }
                if (published.isEmpty()) {
                    Text("Informasi pembayaran belum tersedia. Silakan hubungi NEW RAJAWALI MOTOR.", color = Muted, fontSize = 12.sp)
                }
                if (settings.instructions.isNotBlank()) {
                    Text(settings.instructions, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                }
                Text(
                    "Pembayaran diverifikasi admin. Invoice resmi tersedia setelah tagihan lunas.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun BillingProposalCard(
    proposal: BillingProposalRecord,
    booking: BookingRecord?,
    // Proof-form open state is hoisted to AccountScreen (keyed by proposal
    // id) so switching account sections does not reset it; see there.
    showProofForm: Boolean,
    onShowProofFormChange: (Boolean) -> Unit,
    busy: Boolean,
    onRespond: (String) -> Unit,
    onConfirmUnpaid: () -> Unit,
    onSubmitProof: (Uri, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var attachmentError by rememberSaveable(proposal.id) { mutableStateOf("") }
    // Central picker selection, keyed per proposal; survives process death
    // and lazy-item disposal. Root clears it after a successful submit.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val proofKey = "proof_proposal_${proposal.id}"
    val selectedProofUriString by uploadSelections.rememberSelection(proofKey)
    val selectedProofUri = selectedProofUriString?.let(Uri::parse)
    LaunchedEffect(selectedProofUriString) {
        if (selectedProofUriString != null) attachmentError = ""
    }
    var transactionDate by rememberSaveable(proposal.id) { mutableStateOf(LocalDate.now(ZoneId.of("Asia/Jakarta")).toString()) }
    var showDatePicker by remember(proposal.id) { mutableStateOf(false) }
    var customerNote by rememberSaveable(proposal.id) { mutableStateOf("") }
    val statusText = when (proposal.status) {
        "sent" -> "Menunggu keputusan Anda"
        "accepted" -> "Disetujui"
        "declined" -> "Ditolak"
        "invoiced" -> "Invoice resmi diterbitkan"
        else -> proposal.status
    }
    val paymentStatusText = when {
        proposal.paymentStatus == "pending" -> "Bukti menunggu verifikasi admin"
        proposal.paymentStatus == "verified" -> "Pembayaran terverifikasi admin"
        proposal.adminPaymentStatus == "paid" -> "Admin konfirmasi sudah dibayar"
        proposal.adminPaymentStatus == "unpaid" -> "Admin konfirmasi belum dibayar"
        proposal.paymentStatus == "rejected" -> "Bukti perlu dikirim ulang"
        proposal.customerPaymentStatus == "unpaid" -> "Anda mengonfirmasi belum membayar"
        proposal.customerPaymentStatus == "paid" -> "Anda mengonfirmasi sudah membayar"
        else -> "Belum ada konfirmasi pembayaran"
    }
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PENAWARAN SERVIS", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(proposal.description, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Text(statusText, color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            booking?.let {
                Text("${it.brand} ${it.model} · ${it.plate}", color = Muted, fontSize = 12.sp)
            }
            proposal.items.forEach { item ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${item.description} · ${item.quantity} × ${formatRupiah(item.unitPrice)}",
                        modifier = Modifier.weight(1f),
                        color = Muted,
                        fontSize = 12.sp
                    )
                    Text(formatRupiah(item.quantity * item.unitPrice), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Total penawaran", modifier = Modifier.weight(1f), color = Muted)
                Text(formatRupiah(proposal.amount), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            proposal.dueAt?.let { Text("Batas penawaran: ${formatDate(it.take(10))}", color = Muted, fontSize = 12.sp) }
            Text(
                "Metode: ${if (proposal.paymentMethod == "qris") "QRIS" else "Transfer bank"} · $paymentStatusText",
                color = if (proposal.paymentStatus == "verified") SuccessTint else Muted,
                fontSize = 12.sp
            )
            proposal.proofObjectPath?.let { path ->
                StoredFileActions(
                    fileName = path.substringAfterLast('/'),
                    contentType = documentMimeType(path),
                    onOpen = { CustomerData.signedPaymentProofUrl(path) },
                    onDownload = { destination ->
                        writeStorageDocument(context, "payment-proofs", path, destination)
                    }
                )
            }
            if (proposal.paymentInstructions.isNotBlank()) {
                Text(proposal.paymentInstructions, color = Muted, fontSize = 12.sp)
            }
            if (proposal.paymentMethod == "qris" && proposal.qrisImageUrl.isNotBlank()) {
                AsyncImage(
                    model = proposal.qrisImageUrl,
                    contentDescription = localizedUiText("Gambar QRIS pembayaran"),
                    modifier = Modifier.fillMaxWidth().height(180.dp).background(PanelSoft, RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
                StoredFileActions(
                    fileName = "QRIS pembayaran",
                    contentType = "image/jpeg",
                    onOpen = { proposal.qrisImageUrl },
                    onDownload = { destination ->
                        writePublicDocument(context, proposal.qrisImageUrl, destination)
                    }
                )
            }
            proposal.attachments.forEach { attachment ->
                Text(attachment.fileName, color = Muted, fontSize = 12.sp)
                StoredFileActions(
                    fileName = attachment.fileName,
                    contentType = attachment.contentType,
                    onOpen = { CustomerData.signedBillingProposalAttachmentUrl(attachment.path) },
                    onDownload = { destination ->
                        writeStorageDocument(context, "billing-attachments", attachment.path, destination)
                    }
                )
            }
            if (attachmentError.isNotBlank()) {
                Text(attachmentError, color = DeepRed, fontSize = 12.sp)
            }
            proposal.reviewerNote?.takeIf(String::isNotBlank)?.let {
                Text("Catatan admin: $it", color = DeepRed, fontSize = 12.sp)
            }
            when (proposal.status) {
                "sent" -> {
                    Text("Periksa rincian dan metode pembayaran sebelum menyetujui.", color = Muted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onRespond("declined") },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Tolak") }
                        Button(
                            onClick = { onRespond("accepted") },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Setujui penawaran") }
                    }
                }
                "accepted" -> {
                    if (proposal.adminPaymentStatus != "unconfirmed") {
                        Text("Status pembayaran sudah dikonfirmasi admin: $paymentStatusText.", color = Muted, fontSize = 12.sp)
                    } else if (proposal.paymentStatus == "pending") {
                        Text(
                            "Bukti sebesar ${formatRupiah(proposal.paymentAmount)} sudah dikirim. Admin akan memeriksa sebelum invoice diterbitkan.",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    } else if (proposal.paymentStatus == "verified") {
                        Text("Pembayaran telah diverifikasi. Invoice resmi akan diterbitkan admin.", color = Muted, fontSize = 12.sp)
                    } else {
                        if (proposal.customerPaymentStatus != "unpaid") {
                            OutlinedButton(onClick = onConfirmUnpaid, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                                Text("Konfirmasi belum dibayar")
                            }
                        }
                        OutlinedButton(
                            onClick = { onShowProofFormChange(!showProofForm) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (showProofForm) "Tutup kirim bukti" else "Konfirmasi sudah dibayar · kirim bukti")
                        }
                        if (showProofForm) {
                            Text("Unggah bukti transfer agar admin dapat memverifikasi pembayaran.", color = Muted, fontSize = 12.sp)
                            OutlinedButton(onClick = { showDatePicker = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                                Text("Tanggal transaksi: ${formatDate(transactionDate)}")
                            }
                            if (showDatePicker) {
                                RajawaliMotorCalendarDialog(
                                    initialDate = LocalDate.parse(transactionDate),
                                    maxDate = LocalDate.now(ZoneId.of("Asia/Jakarta")),
                                    onDateSelected = {
                                        transactionDate = it.toString()
                                        showDatePicker = false
                                    },
                                    onDismiss = { showDatePicker = false }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { uploadLauncher.launch(proofKey, arrayOf("*/*")) },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (selectedProofUri == null) "Pilih file bukti JPG/PNG/PDF (maks. 5 MB)" else "File bukti dipilih")
                                }
                                CameraCaptureButton(
                                    selectionKey = proofKey,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                    onDenied = {
                                        uploadLauncher.launch(proofKey, arrayOf("*/*"))
                                    }
                                )
                            }
                            selectedProofUri?.let { uri ->
                                PickedFilePreview(uri = uri, onClear = { uploadSelections.clear(proofKey) })
                            }
                            if (attachmentError.isNotBlank()) {
                                Text(attachmentError, color = DeepRed, fontSize = 12.sp)
                            }
                            RajawaliTextField(
                                value = customerNote,
                                onValueChange = { customerNote = it.take(500) },
                                label = { Text("Catatan pembayaran (opsional)") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2
                            )
                            Button(
                                onClick = {
                                    selectedProofUri?.let { onSubmitProof(it, transactionDate, customerNote) }
                                },
                                enabled = !busy && selectedProofUri != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                                else Text("Kirim bukti ke admin")
                            }
                        }
                    }
                }
                "invoiced" -> Text(
                    "Invoice resmi${proposal.invoiceId?.let { " · $it" }.orEmpty()} dapat dibuka pada bagian invoice di bawah.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun InvoiceCard(
    invoice: InvoiceRecord,
    booking: BookingRecord?,
    invoiceItems: List<InvoiceItemRecord>,
    invoicePayments: List<InvoicePaymentRecord>,
    paymentProofs: List<PaymentProofRecord>,
    archivedHistory: Set<String>,
    paymentSettings: PaymentSettingsRecord,
    availableMethods: List<PaymentMethodRecord> = emptyList(),
    busy: Boolean,
    onPay: (InvoiceRecord, Double, String) -> Unit,
    onSubmitProof: (InvoiceRecord, Double, String, Uri, String, String) -> Unit
) {
    val context = LocalContext.current
    // Central picker selection, keyed per invoice; survives process death
    // and lazy-item disposal. Root clears it after a successful submit.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val proofKey = "proof_invoice_${invoice.id}"
    val selectedProofUriString by uploadSelections.rememberSelection(proofKey)
    val selectedProofUri = selectedProofUriString?.let(Uri::parse)
    var transactionDate by rememberSaveable(invoice.id) { mutableStateOf(LocalDate.now().toString()) }
    var showTransactionDatePicker by remember(invoice.id) { mutableStateOf(false) }
    var customerNote by rememberSaveable(invoice.id) { mutableStateOf("") }
    var proofSelectionError by rememberSaveable(invoice.id) { mutableStateOf("") }
    LaunchedEffect(selectedProofUriString) {
        if (selectedProofUriString != null) proofSelectionError = ""
    }
    val paymentMethods = if (availableMethods.isNotEmpty()) {
        // Data-driven rows: only the kinds the legacy payment flow already
        // supports can be selected; every row is still displayed below.
        availableMethods
            .filter { it.kind in setOf("bank_transfer", "qris", "midtrans") }
            .distinctBy(PaymentMethodRecord::kind)
            .map { it.kind to it.label }
    } else {
        buildList {
            if ("bank_transfer" in paymentSettings.enabledMethods) add("bank_transfer" to "Transfer bank")
            if ("qris" in paymentSettings.enabledMethods) add("qris" to "QRIS")
            if ("midtrans" in paymentSettings.enabledMethods) add("midtrans" to "Midtrans (online)")
        }
    }
    val visiblePayments = invoicePayments.filterNot { "invoice_payment:${it.id}" in archivedHistory }
    val visibleProofs = paymentProofs.filterNot { "payment_proof:${it.id}" in archivedHistory }
    val paymentProofsWithoutLedgerEntry = visibleProofs.filterNot {
        isPaymentProofLinkedToLedger(it, visiblePayments)
    }
    val paymentProofsByReference = visibleProofs.associateBy { "payment-proof:${it.id}" }
    // rememberSaveable keyed by invoice id: the previously plain remember
    // reset whenever this lazy item (or its parent branch) left the
    // composition. The effect below re-validates against the currently
    // available methods if the saved choice is no longer offered.
    var selectedMethod by rememberSaveable(invoice.id) {
        mutableStateOf(paymentMethods.firstOrNull()?.first.orEmpty())
    }
    LaunchedEffect(paymentMethods) {
        if (paymentMethods.isNotEmpty() && paymentMethods.none { it.first == selectedMethod }) {
            selectedMethod = paymentMethods.first().first
        }
    }
    var methodMenuExpanded by remember(invoice.id) { mutableStateOf(false) }
    val paidAmount = if (invoicePayments.isEmpty() && invoice.paymentStatus == "Dibayar") {
        invoice.amount
    } else {
        invoice.depositAmount + invoicePayments.filter { it.status == "paid" }.sumOf(InvoicePaymentRecord::amount)
    }
    val pendingProofAmount = paymentProofs.filter { it.status == "pending" }.sumOf(PaymentProofRecord::amount)
    val remainder = (invoice.amount - paidAmount - pendingProofAmount).coerceAtLeast(0.0)
    val manualPaymentPending = invoicePayments.any { it.status == "pending" && it.provider == null }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (invoice.paymentStatus == "Dibayar") invoice.invoiceNumber else "Tagihan servis",
                        fontWeight = FontWeight.Bold
                    )
                    if (invoice.description.isNotBlank()) Text(invoice.description, color = Muted, fontSize = 12.sp)
                    Text("Total ${formatRupiah(invoice.amount)} · Terbayar ${formatRupiah(paidAmount)}", color = Muted, fontSize = 12.sp)
                    Text("Sisa tagihan ${formatRupiah(remainder)}", color = Muted, fontSize = 13.sp)
                }
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = if (invoice.paymentStatus == "Dibayar") SuccessSurface else PaleRed
                ) {
                    Text(
                        invoice.paymentStatus,
                        color = if (invoice.paymentStatus == "Dibayar") SuccessTint else DeepRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            invoice.dueAt?.let { Text("Jatuh tempo ${formatDate(it.take(10))}", color = Muted, fontSize = 12.sp) }
            if (invoice.paymentStatus == "Dibayar" && invoiceItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Rincian invoice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    invoiceItems.forEach { item ->
                        Text(
                            "${item.description} · ${item.quantity} × ${formatRupiah(item.unitPrice)} = ${formatRupiah(item.lineTotal)}",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            if (invoice.paymentStatus == "Dibayar") {
                OutlinedButton(
                    onClick = { printInvoicePdf(context, invoice, booking, invoiceItems, paidAmount) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, tint = BrandRed)
                    Spacer(Modifier.width(8.dp))
                    Text("Cetak / Simpan PDF")
                }
            }
            if (visiblePayments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Riwayat pembayaran", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    visiblePayments.forEach { payment ->
                        val linkedProof = payment.reference?.let(paymentProofsByReference::get)
                        val paymentDate = linkedProof?.transactionAt ?: payment.createdAt
                        Text(
                            "${formatDate(paymentDate.take(10))} · ${formatRupiah(payment.amount)} · ${payment.paymentMethod} · ${payment.status}",
                            color = Muted,
                            fontSize = 11.sp
                        )
                        (payment.receiptObjectPath ?: linkedProof?.objectPath)?.let { path ->
                            StoredFileActions(
                                fileName = path.substringAfterLast('/'),
                                contentType = documentMimeType(path),
                                onOpen = { CustomerData.signedPaymentProofUrl(path) },
                                onDownload = { destination ->
                                    writeStorageDocument(context, "payment-proofs", path, destination)
                                }
                            )
                        }
                    }
                }
            }
            if (paymentProofsWithoutLedgerEntry.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Riwayat bukti pembayaran", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    paymentProofsWithoutLedgerEntry.forEach { proof ->
                        Text(
                            "${formatDate(proof.transactionAt.take(10))} · ${formatRupiah(proof.amount)} · ${proof.paymentMethod} · ${proof.status}",
                            color = Muted,
                            fontSize = 11.sp
                        )
                        StoredFileActions(
                            fileName = proof.objectPath.substringAfterLast('/'),
                            contentType = documentMimeType(proof.objectPath),
                            onOpen = { CustomerData.signedPaymentProofUrl(proof.objectPath) },
                            onDownload = { destination ->
                                writeStorageDocument(context, "payment-proofs", proof.objectPath, destination)
                            }
                        )
                        proof.reviewerNote?.takeIf(String::isNotBlank)?.let {
                            Text("Catatan admin: $it", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
            if (manualPaymentPending) {
                Text("Pembayaran menunggu verifikasi admin. Tagihan belum lunas.", color = Muted, fontSize = 12.sp)
            }
            if (pendingProofAmount > 0) {
                Text(
                    "Bukti menunggu verifikasi: ${formatRupiah(pendingProofAmount)}. Nominal ini sudah dicadangkan dari sisa tagihan.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            if (remainder > 0 && !manualPaymentPending && paymentMethods.isNotEmpty()) {
                if (availableMethods.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Metode pembayaran tersedia", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        PaymentMethodRows(availableMethods)
                    }
                }
                Box {
                    OutlinedButton(
                        onClick = { methodMenuExpanded = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(paymentMethods.firstOrNull { it.first == selectedMethod }?.second ?: "Pilih metode pembayaran")
                    }
                    DropdownMenu(
                        expanded = methodMenuExpanded,
                        onDismissRequest = { methodMenuExpanded = false }
                    ) {
                        paymentMethods.forEach { (method, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedMethod = method
                                    methodMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                if (selectedMethod != "midtrans") {
                    OutlinedButton(
                        onClick = {
                            showTransactionDatePicker = true
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tanggal transaksi: ${formatDate(transactionDate)}")
                    }
                    if (showTransactionDatePicker) {
                        RajawaliMotorCalendarDialog(
                            initialDate = LocalDate.parse(transactionDate),
                            maxDate = LocalDate.now(),
                            onDateSelected = {
                                transactionDate = it.toString()
                                showTransactionDatePicker = false
                            },
                            onDismiss = { showTransactionDatePicker = false }
                        )
                    }
                    RajawaliTextField(
                        value = customerNote,
                        onValueChange = { customerNote = it.take(500) },
                        label = { Text("Catatan transaksi (opsional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                uploadLauncher.launch(proofKey, arrayOf("*/*"))
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (selectedProofUri == null) "Pilih file bukti JPG/PNG/PDF (maks. 5 MB)" else "File bukti dipilih")
                        }
                        CameraCaptureButton(
                            selectionKey = proofKey,
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            onDenied = {
                                uploadLauncher.launch(proofKey, arrayOf("*/*"))
                            }
                        )
                    }
                    selectedProofUri?.let { uri ->
                        PickedFilePreview(uri = uri, onClear = { uploadSelections.clear(proofKey) })
                    }
                    if (proofSelectionError.isNotBlank()) {
                        Text(proofSelectionError, color = DeepRed, fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = {
                        if (selectedMethod == "midtrans") {
                            onPay(invoice, remainder, selectedMethod)
                        } else {
                            selectedProofUri?.let { uri ->
                                onSubmitProof(invoice, remainder, selectedMethod, uri, transactionDate, customerNote)
                            }
                        }
                    },
                    enabled = !busy && selectedMethod.isNotBlank() &&
                        (selectedMethod == "midtrans" || selectedProofUri != null),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(7.dp))
                        Text(if (selectedMethod == "midtrans") "Bayar dengan Midtrans" else "Kirim bukti pembayaran")
                    }
                }
            } else if (remainder > 0 && paymentMethods.isEmpty()) {
                Text("Admin belum mempublikasikan metode pembayaran.", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun BookingCard(booking: BookingRecord) {
    val statusIndex = bookingStatuses.indexOf(booking.status)
    val progress = if (statusIndex < 0) .12f else ((statusIndex + 1) / bookingStatuses.size.toFloat()).coerceIn(.12f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = if (RajawaliMotionEnabled) tween(420) else snap(),
        label = "booking-progress-${booking.id}"
    )
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Build, contentDescription = null, tint = BrandRed)
                Spacer(Modifier.width(8.dp))
                RajawaliStatusBadge(booking.status)
            }
            Text("${booking.brand} ${booking.model}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("${booking.plate} · ${booking.service}", color = Muted, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(formatDate(booking.date), color = Muted, fontSize = 12.sp)
                Text(booking.time.take(5), color = Muted, fontSize = 12.sp)
                Text(booking.displayCode(), color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(PanelSoft)
            ) {
                Box(Modifier.fillMaxWidth(animatedProgress).height(4.dp).background(BrandRed))
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, eyebrow: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(eyebrow, color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun EmptyStateCard(title: String, detail: String, action: String, onAction: () -> Unit) {
    RajawaliEmptyState(
        title = title,
        detail = detail,
        action = action,
        onAction = onAction,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ErrorMessage(text: String) {
    Text(text, color = DangerTint, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun NoticeMessage(text: String) {
    Text(text, color = SuccessTint, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = .97f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (RajawaliMotionEnabled && pressed) pressedScale else 1f,
        animationSpec = if (RajawaliMotionEnabled) {
            spring(dampingRatio = .68f, stiffness = 650f)
        } else {
            snap()
        },
        label = "touch-feedback"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private suspend fun <T> runCustomerRequest(
    onError: (String) -> Unit,
    request: suspend () -> T
): T? = try {
    request()
} catch (error: CancellationException) {
    throw error
} catch (error: PostgrestRestException) {
    onError(error.toCustomerError())
    null
} catch (error: RestException) {
    onError(error.toCustomerError())
    null
} catch (error: HttpRequestException) {
    onError(error.toCustomerError())
    null
} catch (error: HttpRequestTimeoutException) {
    onError(error.toCustomerError())
    null
} catch (error: SerializationException) {
    onError(error.toCustomerError())
    null
} catch (error: IllegalArgumentException) {
    onError(error.toCustomerError())
    null
}

private fun todayIsoDate(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

internal fun formatDate(value: String): String = try {
    LocalDate.parse(value.take(10)).format(
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag(UiLanguageState.current.code))
    )
} catch (_: DateTimeParseException) {
    value
}

internal fun formatRupiah(amount: Double): String =
    "Rp ${String.format(Locale.forLanguageTag(UiLanguageState.current.code), "%,.0f", amount)}"

private fun openWhatsApp(
    context: android.content.Context,
    message: String?,
    phoneNumber: String = "6281213429736"
) {
    val text = message.orEmpty()
    val normalizedPhone = phoneNumber.filter(Char::isDigit).ifBlank { "6281213429736" }
    val uri = Uri.parse("https://wa.me/$normalizedPhone" + if (text.isBlank()) "" else "?text=${Uri.encode(text)}")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "Browser tidak ditemukan untuk membuka WhatsApp.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun openMaps(context: android.content.Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=-7.665361,109.661494")))
    } catch (_: ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "Browser tidak ditemukan untuk membuka peta.", android.widget.Toast.LENGTH_SHORT).show()
    }
}
