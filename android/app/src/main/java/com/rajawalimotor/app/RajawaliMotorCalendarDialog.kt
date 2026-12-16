package com.rajawalimotor.app

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import com.rajawalimotor.app.designsystem.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import com.rajawalimotor.app.designsystem.BrandRed
import com.rajawalimotor.app.designsystem.DeepRed
import com.rajawalimotor.app.designsystem.Ink
import com.rajawalimotor.app.designsystem.Muted
import com.rajawalimotor.app.designsystem.Panel
import com.rajawalimotor.app.designsystem.RajawaliInvertedDialogTheme

@Composable
internal fun RajawaliMotorCalendarDialog(
    initialDate: LocalDate,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val language = currentAppLanguage()
    val locale = remember(language) { Locale.forLanguageTag(language.code) }
    var visibleMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    val monthTitle = visibleMonth.atDay(1)
        .format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }
    val firstDayOffset = visibleMonth.atDay(1).dayOfWeek.value - 1
    val dayLabels = DayOfWeek.values().map { day ->
        day.getDisplayName(TextStyle.SHORT, locale).replace(".", "")
    }
    val days = List(42) { index ->
        val dayOfMonth = index - firstDayOffset + 1
        if (dayOfMonth in 1..visibleMonth.lengthOfMonth()) visibleMonth.atDay(dayOfMonth) else null
    }
    val today = LocalDate.now()
    val canGoBack = minDate == null || visibleMonth.minusMonths(1).atEndOfMonth() >= minDate
    val canGoForward = maxDate == null || visibleMonth.plusMonths(1).atDay(1) <= maxDate

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TransparentDialogWindow()
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
            dialogWindow?.setDimAmount(DIALOG_DIM_AMOUNT)
            dialogWindow?.decorView?.setBackgroundColor(AndroidColor.TRANSPARENT)
        }
        RajawaliInvertedDialogTheme {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).widthIn(max = 380.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            // Dialog card: adaptive surface color only, no edge color.
            border = null
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PILIH TANGGAL", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(monthTitle, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                        enabled = canGoBack
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = localizedUiText("Bulan sebelumnya"), tint = Ink)
                    }
                    IconButton(
                        onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                        enabled = canGoForward
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = localizedUiText("Bulan berikutnya"), tint = Ink)
                    }
                }

                Row {
                    dayLabels.forEach { day ->
                        Text(
                            text = day,
                            modifier = Modifier.weight(1f),
                            color = Muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.fillMaxWidth().aspectRatio(7f / 6f).background(Panel),
                    userScrollEnabled = false
                ) {
                    items(days) { day ->
                        if (day == null) {
                            Box(Modifier.aspectRatio(1f))
                        } else {
                            val enabled = (minDate == null || day >= minDate) &&
                                (maxDate == null || day <= maxDate)
                            val selected = day == initialDate
                            val isSelected = selected
                            val buttonModifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(if (selected) BrandRed else Color.Transparent)
                                .then(
                                    if (day == today && !selected) {
                                        Modifier.border(1.dp, BrandRed, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .semantics {
                                    contentDescription = day.format(
                                        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
                                    )
                                    this.selected = isSelected
                                }
                                .clickable(enabled = enabled) { onDateSelected(day) }
                            Box(buttonModifier, contentAlignment = Alignment.Center) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    color = when {
                                        !enabled -> Muted.copy(alpha = 0.4f)
                                        selected -> MaterialTheme.colorScheme.onPrimary
                                        else -> Ink
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (selected || day == today) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = DeepRed)
                    }
                }
            }
        }
        }
    }
}
