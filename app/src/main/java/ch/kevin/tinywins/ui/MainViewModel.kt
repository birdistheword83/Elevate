package ch.kevin.tinywins.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import ch.kevin.tinywins.data.AppData
import ch.kevin.tinywins.data.Habit
import ch.kevin.tinywins.data.JsonCodec
import ch.kevin.tinywins.data.Logic
import ch.kevin.tinywins.data.Repository
import ch.kevin.tinywins.data.Settings
import ch.kevin.tinywins.data.WeekReview
import ch.kevin.tinywins.notify.Reminders
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository.get(app)
    val data = repo.data

    var today by mutableStateOf(LocalDate.now()); private set
    var selectedDate by mutableStateOf(LocalDate.now())
    var month by mutableStateOf(YearMonth.now())
    var weekMonday by mutableStateOf(Logic.monday(LocalDate.now()))
    var tab by mutableStateOf(0)
    var calendarFilter by mutableStateOf<String?>(null)
    var editing by mutableStateOf<Habit?>(null)
    var showSettings by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)

    /** Beim Zurückkehren in die App: Datumswechsel über Mitternacht erkennen. */
    fun refreshToday() {
        val now = LocalDate.now()
        if (now != today) {
            if (selectedDate == today) selectedDate = now
            if (weekMonday == Logic.monday(today)) weekMonday = Logic.monday(now)
            today = now
        }
    }

    private fun upd(f: (AppData) -> AppData) = repo.update(f)

    fun toggleDone(id: String) = upd { Logic.toggleDone(it, selectedDate, id) }
    fun relapse(id: String) = upd { Logic.addRelapse(it, selectedDate, id) }
    fun undoRelapse(id: String) = upd { Logic.removeRelapse(it, selectedDate, id) }
    fun setClosed(closed: Boolean) = upd { Logic.setClosed(it, selectedDate, closed) }

    fun openDay(date: LocalDate) { selectedDate = date; tab = 0 }

    fun newHabit(type: ch.kevin.tinywins.data.HabitType) {
        editing = Habit(id = UUID.randomUUID().toString(), name = "", emoji = if (type == ch.kevin.tinywins.data.HabitType.BUILD) "⭐" else "🚫", type = type, created = today)
    }

    fun saveHabit(h: Habit) { upd { Logic.upsertHabit(it, h) }; editing = null }
    fun deleteHabit(id: String) { upd { Logic.deleteHabit(it, id) }; editing = null }
    fun archiveHabit(h: Habit, archived: Boolean) { upd { Logic.upsertHabit(it, h.copy(archived = archived)) }; editing = null }
    fun moveHabit(id: String, up: Boolean) = upd { Logic.move(it, id, up) }

    fun addStarters() = upd { d ->
        Logic.starterHabits(today).fold(d) { acc, h -> Logic.upsertHabit(acc, h.copy(id = UUID.randomUUID().toString())) }
    }

    fun saveReview(monday: LocalDate, r: WeekReview) = upd { it.copy(reviews = it.reviews + (monday to r)) }

    fun updateSettings(f: (Settings) -> Settings) {
        upd { it.copy(settings = f(it.settings)) }
        Reminders.reschedule(getApplication())
    }

    fun exportTo(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                it.write(JsonCodec.encode(data.value).toByteArray())
            }
        }.onSuccess { message = "Sicherung gespeichert" }
            .onFailure { message = "Sicherung fehlgeschlagen: ${it.message}" }
    }

    fun importFrom(uri: Uri) {
        runCatching {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            JsonCodec.decode(text)
        }.onSuccess {
            repo.replaceAll(it)
            Reminders.reschedule(getApplication())
            message = "Sicherung geladen: ${it.habits.size} Gewohnheiten, ${it.days.size} Tage"
        }.onFailure { message = "Datei konnte nicht gelesen werden" }
    }
}
