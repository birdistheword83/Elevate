package ch.kevin.tinywins.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.tinywins.data.AppData
import ch.kevin.tinywins.data.DayState
import ch.kevin.tinywins.data.HabitType
import ch.kevin.tinywins.data.Logic
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(vm: MainViewModel, data: AppData, modifier: Modifier) {
    val month = vm.month
    val today = vm.today
    val filter = data.activeHabits.find { it.id == vm.calendarFilter }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.month = month.minusMonths(1) }) { Icon(Icons.Filled.KeyboardArrowLeft, "Vormonat") }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", DE)),
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            IconButton(onClick = { vm.month = month.plusMonths(1) }) { Icon(Icons.Filled.KeyboardArrowRight, "Nächster Monat") }
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filter == null, onClick = { vm.calendarFilter = null }, label = { Text("Alle") })
            data.activeHabits.forEach { h ->
                FilterChip(
                    selected = filter?.id == h.id,
                    onClick = { vm.calendarFilter = if (filter?.id == h.id) null else h.id },
                    label = { Text("${h.emoji} ${h.name}") },
                )
            }
        }

        SectionCard {
            Row {
                DayOfWeek.entries.forEach {
                    Text(
                        dayShort(it), Modifier.weight(1f), fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val first = month.atDay(1)
            val offset = first.dayOfWeek.value - 1
            val cells = offset + month.lengthOfMonth()
            val rows = (cells + 6) / 7
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c - offset
                        Box(Modifier.weight(1f).aspectRatio(1f)) {
                            if (idx in 0 until month.lengthOfMonth()) {
                                val date = first.plusDays(idx.toLong())
                                DayCell(data, date, today, filter?.id) { vm.openDay(date) }
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            LegendDot(BuildBlue, "erledigt (je dunkler, desto mehr)")
            LegendDot(AvoidOrange, "Rückfall")
            LegendDot(Gold, "perfekter Tag")
            LegendDot(Color.Gray, "nicht erfasst")
        }
        Text("Tippe auf einen Tag, um ihn anzusehen oder nachzutragen.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        // Monatszahlen
        val dates = (1..month.lengthOfMonth()).map { month.atDay(it) }.filter { !it.isAfter(today) }
        val sums = dates.map { Logic.summary(data, it, today) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("perfekte Tage", sums.count { it.perfect }.toString(), Modifier.weight(1f), Gold)
            StatTile("Rückfälle", sums.sumOf { it.relapses }.toString(), Modifier.weight(1f), AvoidOrange)
            StatTile("nicht erfasst", sums.count { it.state == DayState.NOT_RECORDED }.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayCell(data: AppData, date: LocalDate, today: LocalDate, filterId: String?, onClick: () -> Unit) {
    val s = Logic.summary(data, date, today)
    val e = data.day(date)
    val h = filterId?.let { id -> data.habits.find { it.id == id } }

    // Füllung 0..1 und Rückfall-Markierung bestimmen
    var fill: Float? = null
    var relapse = false
    var perfect = false
    if (h != null) {
        when (Logic.outcome(data, h, date, today)) {
            true -> fill = 1f
            false -> if (h.type == HabitType.AVOID) relapse = true else fill = 0f
            null -> {}
        }
    } else {
        fill = s.ratio
        relapse = s.relapses > 0
        perfect = s.perfect
    }
    val notRecorded = s.state == DayState.NOT_RECORDED && h == null
    val isToday = date == today
    val future = s.state == DayState.FUTURE
    val bg = when {
        fill != null && fill > 0f -> BuildBlue.copy(alpha = 0.18f + 0.72f * fill)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (future) 0.4f else 1f)
    }
    val onBg = if (fill != null && fill > 0.5f) Color.White else MaterialTheme.colorScheme.onSurface

    Box(
        Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (notRecorded || isToday) {
            val c = if (isToday) MaterialTheme.colorScheme.primary else Color.Gray
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    c, cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = if (notRecorded && !isToday) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null,
                    ),
                )
            }
        }
        Text(
            date.dayOfMonth.toString(), fontSize = 13.sp,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (future) onBg.copy(alpha = 0.4f) else onBg,
        )
        if (relapse) Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).size(7.dp).background(AvoidOrange, CircleShape))
        if (perfect) Text("★", color = Gold, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd).padding(end = 3.dp))
    }
}
