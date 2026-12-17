package ch.kevin.tinywins.ui

import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.tinywins.BuildConfig
import ch.kevin.tinywins.data.AppData
import ch.kevin.tinywins.data.ThemeMode
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: MainViewModel, data: AppData) {
    val s = data.settings
    val ctx = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportTo)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importFrom)
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.showSettings = false }) { Icon(Icons.Filled.ArrowBack, "Zurück") }
            Text("Einstellungen", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        SectionCard(title = "Erinnerungen") {
            SwitchRow("Abend-Check", "Nur wenn der Tag noch nicht abgeschlossen ist. Direkt aus der Benachrichtigung abschliessbar.", s.eveningReminder) {
                vm.updateSettings { st -> st.copy(eveningReminder = it) }
            }
            TextButton(
                enabled = s.eveningReminder,
                onClick = {
                    TimePickerDialog(ctx, { _, h, m -> vm.updateSettings { it.copy(eveningMinutes = h * 60 + m) } },
                        s.eveningMinutes / 60, s.eveningMinutes % 60, true).show()
                },
            ) { Text("Uhrzeit: %02d:%02d".format(s.eveningMinutes / 60, s.eveningMinutes % 60)) }
            SwitchRow("Wochenbericht", "Sonntag um 18 Uhr: Quote, perfekte Tage und Review.", s.weeklyReport) {
                vm.updateSettings { st -> st.copy(weeklyReport = it) }
            }
        }

        SectionCard(title = "Darstellung") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val opts = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Hell", ThemeMode.DARK to "Dunkel")
                opts.forEachIndexed { i, (m, label) ->
                    SegmentedButton(
                        selected = s.theme == m, onClick = { vm.updateSettings { it.copy(theme = m) } },
                        shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                    ) { Text(label) }
                }
            }
        }

        SectionCard(title = "Sicherung") {
            Text(
                "Deine Daten bleiben bei Updates erhalten. Für einen Handywechsel oder zur Sicherheit kannst du sie als Datei speichern und wieder laden.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { exportLauncher.launch("TinyWins-Sicherung-${LocalDate.now()}.json") }, modifier = Modifier.fillMaxWidth()) {
                Text("Sicherung speichern")
            }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Sicherung laden (ersetzt aktuelle Daten)")
            }
        }

        Text(
            "TinyWins ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onChange)
    }
}
