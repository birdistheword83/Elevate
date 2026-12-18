package ch.kevin.elevate

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.kevin.elevate.notify.Reminders
import ch.kevin.elevate.ui.CalendarScreen
import ch.kevin.elevate.ui.HabitEditor
import ch.kevin.elevate.ui.HabitsScreen
import ch.kevin.elevate.ui.MainViewModel
import ch.kevin.elevate.ui.SettingsScreen
import ch.kevin.elevate.ui.StatsScreen
import ch.kevin.elevate.ui.ElevateTheme
import ch.kevin.elevate.ui.TodayScreen
import ch.kevin.elevate.ui.WeekScreen

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        Reminders.reschedule(this)
        setContent {
            val data by vm.data.collectAsStateWithLifecycle()
            ElevateTheme(data.settings.theme) {
                val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33 && !data.settings.askedNotificationPermission) {
                        vm.updateSettings { it.copy(askedNotificationPermission = true) }
                        notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                val snackbar = remember { SnackbarHostState() }
                LaunchedEffect(vm.message) {
                    vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
                }

                val editing = vm.editing
                // Surface setzt Hintergrund und Schriftfarbe (sonst bleibt Text ausserhalb des Scaffolds schwarz)
                androidx.compose.material3.Surface(
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
                ) { when {
                    editing != null -> {
                        BackHandler { vm.editing = null }
                        HabitEditor(vm, editing)
                    }
                    vm.showSettings -> {
                        BackHandler { vm.showSettings = false }
                        SettingsScreen(vm, data)
                    }
                    else -> Scaffold(
                        snackbarHost = { SnackbarHost(snackbar) },
                        bottomBar = {
                            NavigationBar {
                                val items = listOf(
                                    "Heute" to Icons.Filled.Home,
                                    "Kalender" to Icons.Filled.DateRange,
                                    "Woche" to Icons.Filled.ThumbUp,
                                    "Statistik" to Icons.Filled.Star,
                                    "Gewohnh." to Icons.Filled.List,
                                )
                                items.forEachIndexed { i, (label, icon) ->
                                    NavigationBarItem(
                                        selected = vm.tab == i,
                                        onClick = { vm.tab = i },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                    )
                                }
                            }
                        },
                    ) { pad ->
                        val m = Modifier.padding(pad)
                        when (vm.tab) {
                            0 -> TodayScreen(vm, data, m)
                            1 -> CalendarScreen(vm, data, m)
                            2 -> WeekScreen(vm, data, m)
                            3 -> StatsScreen(vm, data, m)
                            else -> HabitsScreen(vm, data, m)
                        }
                    }
                } }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val tab = intent?.getIntExtra(Reminders.EXTRA_TAB, -1) ?: -1
        if (tab >= 0) {
            vm.refreshToday()
            vm.tab = tab
            if (tab == 0) vm.selectedDate = vm.today
        }
    }
}
