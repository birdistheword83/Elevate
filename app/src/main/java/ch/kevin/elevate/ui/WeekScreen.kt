package ch.kevin.elevate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.elevate.data.AppData
import ch.kevin.elevate.data.DayState
import ch.kevin.elevate.data.Logic
import ch.kevin.elevate.data.WeekReview

@Composable
fun WeekScreen(vm: MainViewModel, data: AppData, modifier: Modifier) {
    val today = vm.today
    val monday = vm.weekMonday
    val w = Logic.week(data, monday, today)
    val prev = Logic.week(data, monday.minusWeeks(1), today)
    val current = monday == Logic.monday(today)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.weekMonday = monday.minusWeeks(1) }) { Icon(Icons.Filled.KeyboardArrowLeft, "Vorwoche") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (current) "Diese Woche" else "Wochenzusammenfassung", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "KW ${monday.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)} · ${dateShort(monday)} – ${dateShort(monday.plusDays(6))}",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { vm.weekMonday = monday.plusWeeks(1) }, enabled = !current) {
                Icon(Icons.Filled.KeyboardArrowRight, "Nächste Woche")
            }
        }

        if (data.activeHabits.isEmpty()) {
            Text("Noch keine Gewohnheiten erfasst.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }

        // Quote mit Ampel
        val ampel = Logic.ampel(w.quote)
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (current) "Quote bisher" else "Wochenquote", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(pct(w.quote), fontSize = 40.sp, fontWeight = FontWeight.Bold, color = ampelColor(ampel))
                    val diff = if (w.quote != null && prev.quote != null) Math.round((w.quote!! - prev.quote!!) * 100) else null
                    if (diff != null) Text(
                        (if (diff >= 0) "▲ +" else "▼ ") + "$diff Punkte zur Vorwoche",
                        fontSize = 13.sp, color = if (diff >= 0) AmpelGreen else AmpelRed,
                    )
                }
                Canvas(Modifier.size(54.dp)) { drawCircle(ampelColor(ampel)) }
            }
            Text(
                when (ampel) {
                    ch.kevin.elevate.data.Ampel.GREEN -> "🟢 Weiter so. Läuft eine Gewohnheit 3–4 Wochen stabil, darfst du sie leicht steigern."
                    ch.kevin.elevate.data.Ampel.YELLOW -> "🟡 Mach die Gewohnheit kleiner oder verbessere den Auslöser."
                    ch.kevin.elevate.data.Ampel.RED -> "🔴 Neu aufsetzen: Woran lag es? Vergessen, keine Lust, zu aufwendig oder keine Belohnung?"
                    ch.kevin.elevate.data.Ampel.NONE -> "Noch keine Daten in dieser Woche."
                },
                fontSize = 13.sp,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Erfolge", "${w.successes}/${w.chances}", Modifier.weight(1f), BuildBlue)
            StatTile("Rückfälle", w.relapses.toString(), Modifier.weight(1f), AvoidOrange)
            StatTile("perfekte Tage", w.perfectDays.toString(), Modifier.weight(1f), Gold)
        }

        if (w.notRecorded.isNotEmpty()) {
            SectionCard {
                Text(
                    "⚠ " + w.notRecorded.joinToString { dayShort(it.dayOfWeek) } + " nicht abgeschlossen. " +
                        "Diese Tage zählen weder als Erfolg noch als Rückfall.",
                    fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    w.notRecorded.forEach { d ->
                        androidx.compose.material3.OutlinedButton(onClick = { vm.openDay(d) }) { Text("${dayShort(d.dayOfWeek)} nachtragen") }
                    }
                }
            }
        }

        SectionCard(title = "Tagesbilanz") { WeekBars(w.days) }

        SectionCard(title = "Gewohnheiten") {
            val mature = w.perHabit.filter { Logic.isMature(it.habit, today) }
            val young = data.activeHabits.filter { !Logic.isMature(it, today) }
            if (mature.isNotEmpty()) {
                Logic.top(mature)?.let { Text("🏆 Top: ${it.habit.emoji} ${it.habit.name} (${pct(it.quote)})", fontSize = 14.sp) }
                Logic.worry(mature)?.let { Text("🩹 Sorgenkind: ${it.habit.emoji} ${it.habit.name} (${pct(it.quote)})", fontSize = 14.sp) }
                Spacer(Modifier.height(4.dp))
                mature.filter { it.chances > 0 }.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${s.habit.emoji} ${s.habit.name}", Modifier.weight(1f), fontSize = 14.sp, maxLines = 1)
                        Text("${s.successes}/${s.chances}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        QuoteBar(s.quote ?: 0f, if (s.habit.type == ch.kevin.elevate.data.HabitType.BUILD) BuildBlue else AvoidOrange)
                    }
                }
                Text("Erfolge / Gelegenheiten diese Woche, Balken = Quote", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (young.isNotEmpty()) YoungHabitsInfo(young, today)
        }

        ReviewCard(data.reviews[monday] ?: WeekReview(), monday.toString()) { vm.saveReview(monday, it); vm.message = "Review gespeichert" }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun QuoteBar(q: Float, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(Modifier.width(70.dp).height(8.dp)) {
        drawRoundRect(track, cornerRadius = CornerRadius(4.dp.toPx()))
        if (q > 0f) drawRoundRect(color, size = Size(size.width * q, size.height), cornerRadius = CornerRadius(4.dp.toPx()))
    }
}

@Composable
private fun WeekBars(days: List<ch.kevin.elevate.data.DaySummary>) {
    val maxAbs = (days.maxOfOrNull { maxOf(it.done, it.relapses) } ?: 1).coerceAtLeast(1)
    val grey = Color.Gray
    val axis = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val slot = size.width / 7f
        val bw = slot * 0.5f
        val mid = size.height * 0.62f
        val upH = mid - 8f
        val downH = size.height - mid - 4f
        drawLine(axis, Offset(0f, mid), Offset(size.width, mid), 2f)
        days.forEachIndexed { i, d ->
            val x = i * slot + (slot - bw) / 2
            if (d.state == DayState.FUTURE) return@forEachIndexed
            if (d.state == DayState.NOT_RECORDED) {
                drawRoundRect(
                    grey, Offset(x, mid - upH * 0.5f), Size(bw, upH * 0.5f), CornerRadius(6f),
                    style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
                )
            }
            if (d.done > 0) {
                val h = upH * d.done / maxAbs
                drawRoundRect(BuildBlue, Offset(x, mid - h), Size(bw, h), CornerRadius(6f))
            }
            if (d.relapses > 0) {
                val h = downH * d.relapses / maxAbs
                drawRoundRect(AvoidOrange, Offset(x, mid), Size(bw, h), CornerRadius(6f))
            }
        }
    }
    Row {
        days.forEach { d ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dayShort(d.date.dayOfWeek), fontSize = 12.sp, textAlign = TextAlign.Center)
                Text(
                    if (d.state == DayState.FUTURE) "" else (if (d.balance > 0) "+" else "") + d.balance + if (d.perfect) "★" else "",
                    fontSize = 11.sp, color = if (d.perfect) Gold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReviewCard(review: WeekReview, key: String, onSave: (WeekReview) -> Unit) {
    var good by rememberSaveable(key) { mutableStateOf(review.good) }
    var bad by rememberSaveable(key) { mutableStateOf(review.bad) }
    var change by rememberSaveable(key) { mutableStateOf(review.change) }
    SectionCard(title = "Wochen-Review") {
        Text("15 Minuten, ehrlich und ohne Selbstkritik.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(good, { good = it }, label = { Text("Was hat geholfen?") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bad, { bad = it }, label = { Text("Was hat gestört? Wo habe ich ausgesetzt?") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(change, { change = it }, label = { Text("Was passe ich nächste Woche an?") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(WeekReview(good, bad, change)) }, modifier = Modifier.fillMaxWidth()) { Text("Review speichern") }
    }
}

/** Hinweis für Gewohnheiten, die noch keine 7 Tage laufen. */
@Composable
fun YoungHabitsInfo(young: List<ch.kevin.elevate.data.Habit>, today: java.time.LocalDate) {
    Text(
        "ℹ Gewohnheiten werden erst nach ${Logic.MIN_DAYS} Tagen ausgewertet, damit ein einzelner Tag nicht das Bild verzerrt.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    young.forEach { h ->
        val n = Logic.daysUntilMature(h, today)
        Text(
            "${h.emoji} ${h.name}: noch $n Tag" + (if (n == 1L) "" else "e"),
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
