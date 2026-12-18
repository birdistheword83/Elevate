package ch.kevin.elevate.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.elevate.data.AppData
import ch.kevin.elevate.data.Habit
import ch.kevin.elevate.data.HabitType
import java.time.DayOfWeek

@Composable
fun HabitsScreen(vm: MainViewModel, data: AppData, modifier: Modifier) {
    val archived = data.habits.filter { it.archived }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Gewohnheiten", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.showSettings = true }) { Icon(Icons.Filled.Settings, "Einstellungen") }
            }
            Text(
                "Tipp: höchstens 1–2 neue Gewohnheiten gleichzeitig, und die erste lächerlich klein.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        for (type in HabitType.entries) {
            val list = data.activeHabits.filter { it.type == type }
            item {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (type == HabitType.BUILD) "Aufbauen" else "Vermeiden",
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                        color = if (type == HabitType.BUILD) BuildBlue else AvoidOrange,
                    )
                    TextButton(onClick = { vm.newHabit(type) }) { Text("+ Neu") }
                }
            }
            items(list, key = { it.id }) { h ->
                HabitListRow(h, onClick = { vm.editing = h }, onUp = { vm.moveHabit(h.id, true) }, onDown = { vm.moveHabit(h.id, false) })
            }
            if (list.isEmpty()) item {
                Text("Noch keine.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (data.activeHabits.isEmpty()) item {
            OutlinedButton(onClick = vm::addStarters, modifier = Modifier.padding(top = 8.dp)) { Text("Beispiel-Gewohnheiten laden") }
        }
        if (archived.isNotEmpty()) {
            item { Text("Archiviert", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp)) }
            items(archived, key = { it.id }) { h ->
                HabitListRow(h, onClick = { vm.editing = h }, onUp = null, onDown = null)
            }
        }
    }
}

private fun daysLabel(days: Set<Int>) = when {
    days.size == 7 -> "täglich"
    days == setOf(1, 2, 3, 4, 5) -> "Mo–Fr"
    days == setOf(6, 7) -> "Wochenende"
    else -> days.sorted().joinToString(" ") { dayShort(DayOfWeek.of(it)) }
}

@Composable
private fun HabitListRow(h: Habit, onClick: () -> Unit, onUp: (() -> Unit)?, onDown: (() -> Unit)?) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, fontWeight = FontWeight.Medium)
                Text(
                    (if (h.isWeekly) "${h.weeklyTarget}× pro Woche" else daysLabel(h.days)) + if (h.identity.isNotBlank()) " · ${h.identity}" else "",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                )
            }
            if (onUp != null) IconButton(onClick = onUp) { Icon(Icons.Filled.KeyboardArrowUp, "nach oben") }
            if (onDown != null) IconButton(onClick = onDown) { Icon(Icons.Filled.KeyboardArrowDown, "nach unten") }
        }
    }
}

private val EMOJIS = listOf(
    "⭐", "📖", "🏃", "💧", "🧘", "🦷", "🛏️", "🥗", "🍎", "💪", "🚶", "✍️", "🎸", "🧹", "💤", "🙏", "📵", "🧠",
    "🚫", "📱", "🍫", "🍺", "🚬", "🍟", "🛋️", "☕", "🎮", "💸", "😤", "🌙",
)

@Composable
fun HabitEditor(vm: MainViewModel, original: Habit) {
    var h by remember(original.id) { mutableStateOf(original) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showEmojis by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    val isNew = vm.data.value.habits.none { it.id == original.id }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.editing = null }) { Icon(Icons.Filled.ArrowBack, "Zurück") }
            Text(if (isNew) "Neue Gewohnheit" else "Gewohnheit bearbeiten", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            HabitType.entries.forEachIndexed { i, t ->
                SegmentedButton(
                    selected = h.type == t, onClick = { h = h.copy(type = t) },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(if (t == HabitType.BUILD) "Aufbauen" else "Vermeiden") }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Symbol antippen öffnet die Auswahl
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { showEmojis = true },
                contentAlignment = Alignment.Center,
            ) {
                Text(h.emoji, fontSize = 30.sp)
                Text("▾", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 1.dp))
            }
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(h.name, { h = h.copy(name = it) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1f))
        }

        if (h.type == HabitType.BUILD) {
            Text("Häufigkeit", fontWeight = FontWeight.SemiBold)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !h.isWeekly, onClick = { h = h.copy(weeklyTarget = 0) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Feste Tage") }
                SegmentedButton(
                    selected = h.isWeekly, onClick = { if (!h.isWeekly) h = h.copy(weeklyTarget = 2) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("x-mal pro Woche") }
            }
        }
        if (h.isWeekly) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ziel pro Woche", modifier = Modifier.weight(1f))
                IconButton(onClick = { h = h.copy(weeklyTarget = (h.weeklyTarget - 1).coerceAtLeast(1)) }, enabled = h.weeklyTarget > 1) {
                    Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Text("${h.weeklyTarget}×", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { h = h.copy(weeklyTarget = (h.weeklyTarget + 1).coerceAtMost(6)) }, enabled = h.weeklyTarget < 6) {
                    Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text("An beliebigen Tagen abhaken. Gezählt wird pro Woche (Mo–So); ist das Ziel erreicht, ist die Woche ein Erfolg.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("Wochentage", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { d ->
                    val on = d.value in h.days
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (on) AmpelGreen else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                val nd = if (on) h.days - d.value else h.days + d.value
                                if (nd.isNotEmpty()) h = h.copy(days = nd)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            dayShort(d).take(2), maxLines = 1, softWrap = false, fontSize = 14.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text("Grün = aktiv. Mindestens ein Tag bleibt aktiv.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bauplan (die 4 Gesetze)", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { showHelp = true },
                contentAlignment = Alignment.Center,
            ) { Text("?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
        }
        val build = h.type == HabitType.BUILD
        OutlinedTextField(h.identity, { h = h.copy(identity = it) }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Identität: Ich bin jemand, der …") })
        OutlinedTextField(h.cue, { h = h.copy(cue = it) }, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (build) "1. Offensichtlich: Nach … werde ich …" else "1. Unsichtbar: Auslöser entfernen") })
        OutlinedTextField(h.attractive, { h = h.copy(attractive = it) }, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (build) "2. Attraktiv: verbinden mit …" else "2. Unattraktiv: was es mich kostet") })
        OutlinedTextField(h.twoMinute, { h = h.copy(twoMinute = it) }, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (build) "3. Einfach: 2-Minuten-Version" else "3. Schwierig: Hürde einbauen") })
        OutlinedTextField(h.reward, { h = h.copy(reward = it) }, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (build) "4. Befriedigend: sofortige Belohnung" else "4. Unbefriedigend: Konsequenz / Partner") })

        Button(
            onClick = { vm.saveHabit(h.copy(name = h.name.trim())) },
            enabled = h.name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Speichern") }

        if (!isNew) {
            OutlinedButton(onClick = { vm.archiveHabit(h, !h.archived) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (h.archived) "Wieder aktivieren" else "Archivieren (Verlauf bleibt)")
            }
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Löschen", color = AmpelRed)
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showEmojis) AlertDialog(
        onDismissRequest = { showEmojis = false },
        title = { Text("Symbol wählen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EMOJIS.chunked(6).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { e ->
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (e == h.emoji) BuildBlue.copy(alpha = 0.18f) else Color.Transparent)
                                    .clickable { h = h.copy(emoji = e); showEmojis = false },
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = 26.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showEmojis = false }) { Text("Schliessen") } },
    )

    if (showHelp) AlertDialog(
        onDismissRequest = { showHelp = false },
        title = { Text("Der Bauplan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nach James Clear wirkt eine Gewohnheit, wenn sie die 4 Gesetze erfüllt. Alle Felder sind freiwillig; schon ein bis zwei helfen.", fontSize = 14.sp)
                HelpItem("Identität", "Wer willst du sein? «Ich bin jemand, der sich täglich bewegt.» Jedes Erledigen ist eine Stimme dafür.")
                HelpItem("1. Offensichtlich", "Fester Auslöser: «Nach dem Morgenkaffee gehe ich ins Gym.» Beim Vermeiden: Auslöser unsichtbar machen.")
                HelpItem("2. Attraktiv", "Mit etwas Angenehmem verbinden, z.B. Lieblingspodcast nur im Gym. Beim Vermeiden: bewusst machen, was es kostet.")
                HelpItem("3. Einfach", "2-Minuten-Version: «Sporttasche packen» statt «90 Min trainieren». Beim Vermeiden: Hürden einbauen.")
                HelpItem("4. Befriedigend", "Sofortige kleine Belohnung, z.B. das Häkchen oder ein Smoothie. Beim Vermeiden: spürbare Konsequenz oder Rechenschaftspartner.")
            }
        },
        confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Verstanden") } },
    )

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("«${h.name}» löschen?") },
        text = { Text("Der ganze Verlauf dieser Gewohnheit geht verloren. Archivieren behält ihn.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteHabit(h.id) }) { Text("Löschen", color = AmpelRed) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
    )
}


@Composable
private fun HelpItem(title: String, text: String) {
    Column {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
