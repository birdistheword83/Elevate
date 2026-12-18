package ch.kevin.elevate.data

import java.time.LocalDate

enum class HabitType { BUILD, AVOID }

/** Eine Gewohnheit mit Bauplan nach den 4 Gesetzen. days = ISO-Wochentage 1 (Mo) .. 7 (So). */
data class Habit(
    val id: String,
    val name: String,
    val emoji: String,
    val type: HabitType,
    val days: Set<Int> = (1..7).toSet(),
    val identity: String = "",
    val cue: String = "",
    val attractive: String = "",
    val twoMinute: String = "",
    val reward: String = "",
    val created: LocalDate,
    val archived: Boolean = false,
    val order: Int = 0,
    /** 0 = feste Wochentage; 1..6 = so oft pro Woche, an beliebigen Tagen (nur Aufbauen). */
    val weeklyTarget: Int = 0,
) {
    val isWeekly: Boolean get() = type == HabitType.BUILD && weeklyTarget > 0

    /** Fester Tagesplan. Wochenziel-Gewohnheiten sind nie «fällig», sie zählen pro Woche. */
    fun isScheduled(date: LocalDate): Boolean =
        !isWeekly && !date.isBefore(created) && date.dayOfWeek.value in days

    /** An diesem Tag abhakbar (fester Tag oder Wochenziel). */
    fun isAvailable(date: LocalDate): Boolean = isScheduled(date) || (isWeekly && !date.isBefore(created))
}

/** Ein Tag: erledigte Aufbauen-Gewohnheiten, Rückfälle pro Vermeiden-Gewohnheit, Tagesabschluss. */
data class DayEntry(
    val done: Set<String> = emptySet(),
    val relapses: Map<String, Int> = emptyMap(),
    val closed: Boolean = false,
) {
    val isEmpty get() = done.isEmpty() && relapses.isEmpty() && !closed
}

data class WeekReview(
    val good: String = "",
    val bad: String = "",
    val change: String = "",
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val eveningReminder: Boolean = true,
    val eveningMinutes: Int = 21 * 60,
    val weeklyReport: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val askedNotificationPermission: Boolean = false,
)

data class AppData(
    val habits: List<Habit> = emptyList(),
    val days: Map<LocalDate, DayEntry> = emptyMap(),
    /** Schlüssel = Montag der Woche */
    val reviews: Map<LocalDate, WeekReview> = emptyMap(),
    val settings: Settings = Settings(),
) {
    fun day(date: LocalDate): DayEntry = days[date] ?: DayEntry()
    val activeHabits get() = habits.filter { !it.archived }.sortedWith(compareBy({ it.type }, { it.order }))
}
