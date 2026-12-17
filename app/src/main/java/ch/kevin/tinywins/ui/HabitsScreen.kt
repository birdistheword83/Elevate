package ch.kevin.tinywins.ui

import androidx.compose.foundation.clickable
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
import ch.kevin.tinywins.data.AppData
import ch.kevin.tinywins.data.Habit
import ch.kevin.tinywins.data.HabitType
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
                    daysLabel(h.days) + if (h.identity.isNotBlank()) " · ${h.identity}" else "",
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
            Text(h.emoji, fontSize = 34.sp)
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(h.name, { h = h.copy(name = it) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            EMOJIS.forEach { e ->
                Text(e, fontSize = 24.sp, modifier = Modifier.clickable { h = h.copy(emoji = e) }.padding(4.dp))
            }
        }

        Text("Wochentage", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DayOfWeek.entries.forEach { d ->
                val on = d.value in h.days
                FilterChip(
                    selected = on,
                    onClick = {
                        val nd = if (on) h.days - d.value else h.days + d.value
                        if (nd.isNotEmpty()) h = h.copy(days = nd)
                    },
                    label = { Text(dayShort(d).take(2)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text("Bauplan (die 4 Gesetze)", fontWeight = FontWeight.SemiBold)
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

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("«${h.name}» löschen?") },
        text = { Text("Der ganze Verlauf dieser Gewohnheit geht verloren. Archivieren behält ihn.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteHabit(h.id) }) { Text("Löschen", color = AmpelRed) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
    )
}

