package ch.kevin.elevate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.elevate.data.AppData
import ch.kevin.elevate.data.AvoidStatus
import ch.kevin.elevate.data.Habit
import ch.kevin.elevate.data.HabitType
import ch.kevin.elevate.data.Logic

@Composable
fun TodayScreen(vm: MainViewModel, data: AppData, modifier: Modifier) {
    val date = vm.selectedDate
    val today = vm.today
    val entry = data.day(date)
    val s = Logic.summary(data, date, today)
    val builds = Logic.scheduled(data, date, HabitType.BUILD)
    val avoids = Logic.scheduled(data, date, HabitType.AVOID)
    val weekly = data.activeHabits.filter { it.isWeekly && it.isAvailable(date) }
    val monday = Logic.monday(date)
    val future = date.isAfter(today)

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.selectedDate = date.minusDays(1) }) {
                    Icon(Icons.Filled.KeyboardArrowLeft, "Vortag")
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when (date) {
                            today -> "Heute"
                            today.minusDays(1) -> "Gestern"
                            else -> dateLong(date)
                        },
                        fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    )
                    if (date == today || date == today.minusDays(1))
                        Text(dateLong(date), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { vm.selectedDate = date.plusDays(1) }, enabled = date.isBefore(today)) {
                    Icon(Icons.Filled.KeyboardArrowRight, "Nächster Tag")
                }
            }
            if (date != today) {
                TextButton(onClick = { vm.selectedDate = today }, modifier = Modifier.fillMaxWidth()) { Text("Zurück zu heute") }
            }
        }

        if (data.activeHabits.isEmpty()) {
            item {
                SectionCard(title = "Willkommen bei Elevate") {
                    Text("Kleine Gewohnheiten, jeden Tag 1 % besser. Lege deine erste Gewohnheit an oder starte mit Beispielen.")
                    Button(onClick = { vm.tab = 4; vm.newHabit(HabitType.BUILD) }) { Text("Gewohnheit anlegen") }
                    OutlinedButton(onClick = vm::addStarters) { Text("Beispiel-Gewohnheiten laden") }
                }
            }
            return@LazyColumn
        }

        item { HeaderCard(s.done, s.builds, s.relapses, s.balance, s.perfect) }

        if (date == today) {
            val warn = Logic.neverTwice(data, today).filter { h ->
                when (h.type) {
                    HabitType.BUILD -> h.id !in entry.done
                    HabitType.AVOID -> (entry.relapses[h.id] ?: 0) == 0
                }
            }
            if (warn.isNotEmpty()) item { NeverTwiceCard(warn) }
        }

        if (future) {
            item { Text("Dieser Tag liegt in der Zukunft.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            return@LazyColumn
        }

        if (builds.isNotEmpty()) {
            item { GroupLabel("Aufbauen", BuildBlue, "${s.done} / ${s.builds}") }
            items(builds, key = { it.id }) { h ->
                BuildRow(h, h.id in entry.done) { vm.toggleDone(h.id) }
            }
        }
        if (avoids.isNotEmpty()) {
            item { GroupLabel("Vermeiden", AvoidOrange, if (s.relapses == 0) "keine Rückfälle" else "${s.relapses} Rückfall" + if (s.relapses > 1) "e" else "") }
            items(avoids, key = { it.id }) { h ->
                AvoidRow(
                    h, Logic.avoidStatus(data, date, h.id), entry.relapses[h.id] ?: 0,
                    onRelapse = { vm.relapse(h.id) }, onUndo = { vm.undoRelapse(h.id) },
                )
            }
        }
        if (weekly.isNotEmpty()) {
            val reached = weekly.count { Logic.weekReached(data, it, monday, date) }
            item { GroupLabel("Diese Woche", BuildBlue, "$reached / ${weekly.size} Ziele erreicht") }
            items(weekly, key = { "w-" + it.id }) { h ->
                WeeklyRow(h, h.id in entry.done, Logic.weeklyCount(data, h, monday, date)) { vm.toggleDone(h.id) }
            }
        }
        if (builds.isEmpty() && avoids.isEmpty()) {
            if (weekly.isEmpty()) item { Text("Für diesen Tag ist nichts geplant.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            item { CloseDayCard(entry.closed, avoids.isNotEmpty(), date == today) { vm.setClosed(!entry.closed) } }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun HeaderCard(done: Int, builds: Int, relapses: Int, balance: Int, perfect: Boolean) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                val track = MaterialTheme.colorScheme.surfaceContainerHigh
                val ratio = if (builds == 0) 0f else done.toFloat() / builds
                Canvas(Modifier.size(86.dp)) {
                    val st = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(track, -90f, 360f, false, style = st)
                    if (ratio > 0f) drawArc(BuildBlue, -90f, 360f * ratio, false, style = st)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$done/$builds", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("erledigt", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Tagesbilanz", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    (if (balance > 0) "+" else "") + balance,
                    fontSize = 34.sp, fontWeight = FontWeight.Bold,
                    color = when {
                        balance > 0 -> BuildBlue
                        balance < 0 -> AvoidOrange
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    if (perfect) "⭐ Perfekter Tag!" else "+1 pro Erfolg, −1 pro Rückfall" + if (relapses > 0) " ($relapses)" else "",
                    fontSize = 12.sp, color = if (perfect) Gold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NeverTwiceCard(habits: List<Habit>) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AmpelYellow.copy(alpha = 0.18f)),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, null, tint = Color(0xFFB45309))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Nie zweimal hintereinander", fontWeight = FontWeight.SemiBold)
                Text(
                    "Gestern nicht geklappt: " + habits.joinToString { "${it.emoji} ${it.name}" } + ". Heute zählt doppelt.",
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun GroupLabel(title: String, color: Color, right: String) {
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(right, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HabitText(h: Habit, modifier: Modifier) {
    Column(modifier) {
        Text(h.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val sub = h.twoMinute.ifBlank { h.cue }
        if (sub.isNotBlank()) Text(sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BuildRow(h: Habit, done: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) BuildBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
            HabitText(h, Modifier.weight(1f))
            Box(
                Modifier.size(32.dp)
                    .background(if (done) BuildBlue else Color.Transparent, CircleShape)
                    .border(2.dp, BuildBlue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(Icons.Filled.Check, "erledigt", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun WeeklyRow(h: Habit, doneToday: Boolean, count: Int, onToggle: () -> Unit) {
    val reached = count >= h.weeklyTarget
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (doneToday) BuildBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Diese Woche $count von ${h.weeklyTarget}" + if (reached) " ✓ Ziel erreicht" else "",
                    fontSize = 12.sp,
                    color = if (reached) BuildBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(h.weeklyTarget) { i ->
                        Box(Modifier.size(width = 18.dp, height = 6.dp).background(
                            if (i < count) BuildBlue else MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape,
                        ))
                    }
                }
            }
            Box(
                Modifier.size(32.dp)
                    .background(if (doneToday) BuildBlue else Color.Transparent, CircleShape)
                    .border(2.dp, BuildBlue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (doneToday) Icon(Icons.Filled.Check, "heute erledigt", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun AvoidRow(h: Habit, status: AvoidStatus, count: Int, onRelapse: () -> Unit, onUndo: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (status) {
                AvoidStatus.RELAPSED -> AvoidOrange.copy(alpha = 0.12f)
                AvoidStatus.AVOIDED -> BuildBlue.copy(alpha = 0.10f)
                AvoidStatus.OPEN -> MaterialTheme.colorScheme.surfaceContainer
            },
        ),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val (c, t) = when (status) {
                    AvoidStatus.OPEN -> Color.Gray to "offen"
                    AvoidStatus.AVOIDED -> BuildBlue to "vermieden"
                    AvoidStatus.RELAPSED -> AvoidOrange to if (count > 1) "passiert (${count}×)" else "passiert"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(c, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(t, fontSize = 12.sp, color = c)
                }
            }
            if (count > 0) TextButton(onClick = onUndo) { Text("Rückgängig") }
            OutlinedButton(
                onClick = onRelapse,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AvoidOrange),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
            ) { Text("Rückfall") }
        }
    }
}

@Composable
private fun CloseDayCard(closed: Boolean, hasAvoids: Boolean, isToday: Boolean, onToggle: () -> Unit) {
    SectionCard {
        if (closed) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, tint = BuildBlue)
                Spacer(Modifier.width(8.dp))
                Text("Tag abgeschlossen", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = onToggle) { Text("Wieder öffnen") }
            }
        } else {
            Text(
                if (hasAvoids) "Keine weiteren Rückfälle? Mit dem Abschluss zählen alle offenen Vermeiden-Gewohnheiten als vermieden."
                else "Schliesse den Tag ab, damit er als erfasst zählt.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isToday) Text("Nicht abgeschlossene Tage gelten als «nicht erfasst».", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onToggle, modifier = Modifier.fillMaxWidth()) { Text("Tag abschliessen") }
        }
    }
}
