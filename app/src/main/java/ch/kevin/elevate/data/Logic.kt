package ch.kevin.elevate.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class AvoidStatus { OPEN, AVOIDED, RELAPSED }

enum class DayState { FUTURE, OPEN, CLOSED, NOT_RECORDED, NOTHING_SCHEDULED }

data class DaySummary(
    val date: LocalDate,
    val builds: Int,
    val done: Int,
    val avoids: Int,
    val relapses: Int,
    val state: DayState,
    /** Erledigte Wochenziel-Gewohnheiten an diesem Tag (zählen +1, aber nicht in die Tagesquote). */
    val weeklyDone: Int = 0,
) {
    val balance get() = done + weeklyDone - relapses
    val ratio: Float? get() = if (builds == 0) (if (weeklyDone > 0) 1f else null) else done.toFloat() / builds
    val perfect get() = state == DayState.CLOSED && done == builds && relapses == 0 && (builds + avoids) > 0
}

data class HabitScore(val habit: Habit, val chances: Int, val successes: Int) {
    val quote: Float? get() = if (chances == 0) null else successes.toFloat() / chances
}

data class WeekStats(
    val monday: LocalDate,
    val days: List<DaySummary>,
    val chances: Int,
    val successes: Int,
    val relapses: Int,
    val perfectDays: Int,
    val notRecorded: List<LocalDate>,
    val perHabit: List<HabitScore>,
) {
    val quote: Float? get() = if (chances == 0) null else successes.toFloat() / chances
    val top: HabitScore? get() = Logic.top(perHabit)
    val worry: HabitScore? get() = Logic.worry(perHabit)
}

enum class Ampel { GREEN, YELLOW, RED, NONE }

object Logic {

    /** Eine Gewohnheit wird erst ausgewertet, wenn sie mindestens so viele Tage läuft. */
    const val MIN_DAYS = 7

    fun ageDays(h: Habit, today: LocalDate): Long = java.time.temporal.ChronoUnit.DAYS.between(h.created, today) + 1

    fun isMature(h: Habit, today: LocalDate) = ageDays(h, today) >= MIN_DAYS

    fun daysUntilMature(h: Habit, today: LocalDate): Long = (MIN_DAYS - ageDays(h, today)).coerceAtLeast(0)

    /** Top: beste Quote, nur wenn grösser als 0. */
    fun top(scores: List<HabitScore>): HabitScore? =
        scores.filter { (it.quote ?: 0f) > 0f }.maxByOrNull { it.quote!! }

    /** Sorgenkind: schlechteste Quote unter 100 %, nie dieselbe Gewohnheit wie Top. */
    fun worry(scores: List<HabitScore>): HabitScore? {
        val t = top(scores)
        return scores.filter { it.quote != null && it.quote!! < 1f && it.habit.id != t?.habit?.id }.minByOrNull { it.quote!! }
    }

    fun monday(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun ampel(quote: Float?): Ampel = when {
        quote == null -> Ampel.NONE
        quote >= 0.8f -> Ampel.GREEN
        quote >= 0.5f -> Ampel.YELLOW
        else -> Ampel.RED
    }

    // ---------- Zustände ----------

    fun avoidStatus(d: AppData, date: LocalDate, habitId: String): AvoidStatus {
        val e = d.day(date)
        return when {
            (e.relapses[habitId] ?: 0) > 0 -> AvoidStatus.RELAPSED
            e.closed -> AvoidStatus.AVOIDED
            else -> AvoidStatus.OPEN
        }
    }

    fun scheduled(d: AppData, date: LocalDate, type: HabitType? = null): List<Habit> =
        d.activeHabits.filter { (type == null || it.type == type) && it.isScheduled(date) }

    fun summary(d: AppData, date: LocalDate, today: LocalDate): DaySummary {
        val e = d.day(date)
        val builds = scheduled(d, date, HabitType.BUILD)
        val avoids = scheduled(d, date, HabitType.AVOID)
        val done = builds.count { it.id in e.done }
        val relapses = avoids.sumOf { e.relapses[it.id] ?: 0 }
        val weeklyDone = d.activeHabits.count { it.isWeekly && it.isAvailable(date) && it.id in e.done }
        val state = when {
            date.isAfter(today) -> DayState.FUTURE
            builds.isEmpty() && avoids.isEmpty() -> DayState.NOTHING_SCHEDULED
            e.closed -> DayState.CLOSED
            date == today -> DayState.OPEN
            else -> DayState.NOT_RECORDED
        }
        return DaySummary(date, builds.size, done, avoids.size, relapses, state, weeklyDone)
    }

    /** Chance/Erfolg einer Gewohnheit an einem Tag; null = zählt nicht (nicht geplant, Zukunft, Vermeiden offen). */
    fun outcome(d: AppData, h: Habit, date: LocalDate, today: LocalDate): Boolean? {
        if (date.isAfter(today) || !h.isScheduled(date)) return null
        val e = d.day(date)
        return when (h.type) {
            HabitType.BUILD -> {
                val ok = h.id in e.done
                if (!ok && date == today && !e.closed) null else ok
            }
            HabitType.AVOID -> when {
                (e.relapses[h.id] ?: 0) > 0 -> false
                e.closed -> true
                else -> null
            }
        }
    }

    fun week(d: AppData, monday: LocalDate, today: LocalDate): WeekStats {
        val dates = (0L..6L).map { monday.plusDays(it) }
        val days = dates.map { summary(d, it, today) }
        val perHabit = d.activeHabits.map { h ->
            if (h.isWeekly) weekScore(d, h, monday, today)
            else {
                val outs = dates.mapNotNull { outcome(d, h, it, today) }
                HabitScore(h, outs.size, outs.count { it })
            }
        }
        return WeekStats(
            monday = monday,
            days = days,
            chances = perHabit.sumOf { it.chances },
            successes = perHabit.sumOf { it.successes },
            relapses = days.sumOf { it.relapses },
            perfectDays = days.count { it.perfect },
            notRecorded = days.filter { it.state == DayState.NOT_RECORDED }.map { it.date },
            perHabit = perHabit,
        )
    }

    /** Aktuelle Serie: aufeinanderfolgende Erfolge rückwärts ab heute; heute zählt nur, wenn schon entschieden. */
    fun currentStreak(d: AppData, h: Habit, today: LocalDate): Int {
        if (h.isWeekly) return currentWeekStreak(d, h, today)
        var date = today
        var streak = 0
        while (!date.isBefore(h.created)) {
            when (outcome(d, h, date, today)) {
                true -> streak++
                false -> return streak
                null -> if (date != today && h.isScheduled(date)) return streak // offener Vermeiden-Tag unterbricht
            }
            date = date.minusDays(1)
        }
        return streak
    }

    fun bestStreak(d: AppData, h: Habit, today: LocalDate): Int {
        if (h.isWeekly) return bestWeekStreak(d, h, today)
        var best = 0
        var cur = 0
        var date = h.created
        while (!date.isAfter(today)) {
            when (outcome(d, h, date, today)) {
                true -> { cur++; if (cur > best) best = cur }
                false -> cur = 0
                null -> if (date != today && h.isScheduled(date)) cur = 0
            }
            date = date.plusDays(1)
        }
        return best
    }

    fun totalScore(d: AppData, h: Habit, today: LocalDate): HabitScore {
        if (h.isWeekly) {
            var m = monday(h.created); var c = 0; var ok = 0
            while (!m.isAfter(today)) { val w = weekScore(d, h, m, today); c += w.chances; ok += w.successes; m = m.plusWeeks(1) }
            return HabitScore(h, c, ok)
        }
        var chances = 0
        var ok = 0
        var date = h.created
        while (!date.isAfter(today)) {
            outcome(d, h, date, today)?.let { chances++; if (it) ok++ }
            date = date.plusDays(1)
        }
        return HabitScore(h, chances, ok)
    }

    // ---------- Wochenziel-Gewohnheiten ----------

    /** Wie oft die Gewohnheit in der Woche ab monday erledigt wurde (bis heute). */
    fun weeklyCount(d: AppData, h: Habit, monday: LocalDate, today: LocalDate): Int =
        (0L..6L).map { monday.plusDays(it) }
            .count { !it.isAfter(today) && h.isAvailable(it) && h.id in d.day(it).done }

    /**
     * Wochenwertung: Gelegenheiten = Wochenziel, Erfolge = erledigt (höchstens Ziel).
     * Laufende Woche (oder angebrochene erste Woche) bestraft nicht: dort zählt nur, was schon erledigt ist.
     */
    fun weekScore(d: AppData, h: Habit, monday: LocalDate, today: LocalDate): HabitScore {
        if (monday.isAfter(today) || monday.plusDays(6).isBefore(h.created)) return HabitScore(h, 0, 0)
        val done = minOf(weeklyCount(d, h, monday, today), h.weeklyTarget)
        val ended = monday.plusDays(6).isBefore(today)
        val full = !h.created.isAfter(monday)
        return HabitScore(h, if (ended && full) h.weeklyTarget else done, done)
    }

    fun weekReached(d: AppData, h: Habit, monday: LocalDate, today: LocalDate) =
        weeklyCount(d, h, monday, today) >= h.weeklyTarget

    /** Serie in Wochen: laufende Woche zählt nur, wenn das Ziel schon erreicht ist. */
    fun currentWeekStreak(d: AppData, h: Habit, today: LocalDate): Int {
        var m = monday(today)
        var n = 0
        if (weekReached(d, h, m, today)) n++
        m = m.minusWeeks(1)
        val first = monday(h.created)
        while (!m.isBefore(first) && weekReached(d, h, m, today)) { n++; m = m.minusWeeks(1) }
        return n
    }

    fun bestWeekStreak(d: AppData, h: Habit, today: LocalDate): Int {
        var m = monday(h.created); var best = 0; var cur = 0
        val now = monday(today)
        while (!m.isAfter(now)) {
            if (weekReached(d, h, m, today)) { cur++; if (cur > best) best = cur }
            else if (m != now) cur = 0
            m = m.plusWeeks(1)
        }
        return best
    }

    /** «Nie zweimal»: Gewohnheiten, die gestern nicht geklappt haben. */
    fun neverTwice(d: AppData, today: LocalDate): List<Habit> {
        val y = today.minusDays(1)
        return d.activeHabits.filter { h ->
            h.isScheduled(y) && when (h.type) {
                HabitType.BUILD -> h.id !in d.day(y).done
                HabitType.AVOID -> (d.day(y).relapses[h.id] ?: 0) > 0
            }
        }
    }

    fun relapsesByWeekday(d: AppData): IntArray {
        val arr = IntArray(7)
        val active = d.activeHabits.filter { it.type == HabitType.AVOID }.map { it.id }.toSet()
        d.days.forEach { (date, e) ->
            arr[date.dayOfWeek.value - 1] += e.relapses.filterKeys { it in active }.values.sum()
        }
        return arr
    }

    fun perfectDayStreak(d: AppData, today: LocalDate): Int {
        var date = today
        var n = 0
        if (!summary(d, today, today).perfect) date = date.minusDays(1)
        while (true) {
            val s = summary(d, date, today)
            if (s.state == DayState.NOTHING_SCHEDULED && date.isAfter(d.habits.minOfOrNull { it.created } ?: date)) {
                date = date.minusDays(1); continue
            }
            if (!s.perfect) return n
            n++
            date = date.minusDays(1)
        }
    }

    // ---------- Änderungen ----------

    private fun AppData.editDay(date: LocalDate, f: (DayEntry) -> DayEntry) =
        copy(days = days + (date to f(day(date))))

    fun toggleDone(d: AppData, date: LocalDate, id: String) = d.editDay(date) {
        it.copy(done = if (id in it.done) it.done - id else it.done + id)
    }

    fun addRelapse(d: AppData, date: LocalDate, id: String) = d.editDay(date) {
        it.copy(relapses = it.relapses + (id to (it.relapses[id] ?: 0) + 1))
    }

    fun removeRelapse(d: AppData, date: LocalDate, id: String) = d.editDay(date) {
        val n = (it.relapses[id] ?: 0) - 1
        it.copy(relapses = if (n <= 0) it.relapses - id else it.relapses + (id to n))
    }

    fun setClosed(d: AppData, date: LocalDate, closed: Boolean) = d.editDay(date) { it.copy(closed = closed) }

    fun upsertHabit(d: AppData, hIn: Habit): AppData {
        val h = if (hIn.type == HabitType.AVOID) hIn.copy(weeklyTarget = 0) else hIn
        val exists = d.habits.any { it.id == h.id }
        val habit = if (exists) h else h.copy(order = (d.habits.maxOfOrNull { it.order } ?: 0) + 1)
        return d.copy(habits = if (exists) d.habits.map { if (it.id == h.id) habit else it } else d.habits + habit)
    }

    fun deleteHabit(d: AppData, id: String) = d.copy(
        habits = d.habits.filter { it.id != id },
        days = d.days.mapValues { (_, e) -> e.copy(done = e.done - id, relapses = e.relapses - id) },
    )

    fun move(d: AppData, id: String, up: Boolean): AppData {
        val h = d.habits.find { it.id == id } ?: return d
        val same = d.activeHabits.filter { it.type == h.type }
        val i = same.indexOfFirst { it.id == id }
        val j = if (up) i - 1 else i + 1
        if (j !in same.indices) return d
        val other = same[j]
        // Reihenfolge neu durchnummerieren, dann tauschen
        val orders = same.mapIndexed { idx, x -> x.id to idx }.toMap().toMutableMap()
        orders[h.id] = j; orders[other.id] = i
        return d.copy(habits = d.habits.map { x -> orders[x.id]?.let { x.copy(order = it) } ?: x })
    }

    fun starterHabits(today: LocalDate): List<Habit> = listOf(
        Habit("s1", "1 Seite lesen", "📖", HabitType.BUILD, identity = "Ich bin ein Leser.",
            cue = "Nachdem ich mich abends ins Bett gelegt habe", twoMinute = "Eine Seite", created = today, order = 1),
        Habit("s2", "2 Min. bewegen", "🏃", HabitType.BUILD, identity = "Ich bin jemand, der sich täglich bewegt.",
            cue = "Nach dem Morgenkaffee", twoMinute = "Laufschuhe anziehen", created = today, order = 2),
        Habit("s3", "Glas Wasser", "💧", HabitType.BUILD, cue = "Nach dem Aufstehen", created = today, order = 3),
        Habit("s4", "Social Media scrollen", "📱", HabitType.AVOID,
            cue = "Apps in Ordner auf letzter Seite, Benachrichtigungen aus", created = today, order = 1),
        Habit("s5", "Snacks nach 20 Uhr", "🍫", HabitType.AVOID, created = today, order = 2),
    )
}
