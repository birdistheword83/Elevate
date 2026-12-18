package ch.kevin.elevate

import ch.kevin.elevate.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private val mon = LocalDate.of(2026, 12, 14) // Montag
    private val read = Habit("r", "Lesen", "📖", HabitType.BUILD, created = mon)
    private val phone = Habit("p", "Handy", "📱", HabitType.AVOID, created = mon)
    private val base = AppData(habits = listOf(read, phone))

    @Test fun avoidStatusFollowsCloseAndRelapse() {
        var d = base
        assertEquals(AvoidStatus.OPEN, Logic.avoidStatus(d, mon, "p"))
        d = Logic.setClosed(d, mon, true)
        assertEquals(AvoidStatus.AVOIDED, Logic.avoidStatus(d, mon, "p"))
        d = Logic.addRelapse(d, mon, "p")
        assertEquals(AvoidStatus.RELAPSED, Logic.avoidStatus(d, mon, "p"))
        d = Logic.removeRelapse(d, mon, "p")
        assertEquals(AvoidStatus.AVOIDED, Logic.avoidStatus(d, mon, "p"))
    }

    @Test fun unclosedPastDayIsNotRecordedAndNeverPerfect() {
        val d = Logic.toggleDone(base, mon, "r")
        val s = Logic.summary(d, mon, mon.plusDays(1))
        assertEquals(DayState.NOT_RECORDED, s.state)
        assertFalse(s.perfect)
        val closed = Logic.summary(Logic.setClosed(d, mon, true), mon, mon.plusDays(1))
        assertTrue(closed.perfect)
        assertEquals(1, closed.balance)
    }

    @Test fun weekQuoteIgnoresOpenAvoidDays() {
        var d = base
        val today = mon.plusDays(2) // Mittwoch
        d = Logic.toggleDone(d, mon, "r"); d = Logic.setClosed(d, mon, true)       // Mo: 2/2
        d = Logic.addRelapse(d, mon.plusDays(1), "p")                               // Di: 0/2, nicht abgeschlossen
        val w = Logic.week(d, mon, today)                                           // Mi: heute offen -> zählt nicht
        assertEquals(4, w.chances)
        assertEquals(2, w.successes)
        assertEquals(listOf(mon.plusDays(1)), w.notRecorded)
        assertEquals(1, w.perfectDays)
        assertEquals(Ampel.YELLOW, Logic.ampel(w.quote))
    }

    @Test fun streaksSkipUnscheduledDaysAndOpenToday() {
        val weekdays = read.copy(days = setOf(1, 2, 3, 4, 5))
        var d = base.copy(habits = listOf(weekdays))
        (0L..4L).forEach { d = Logic.toggleDone(d, mon.plusDays(it), "r") }
        val nextMon = mon.plusDays(7)
        assertEquals(5, Logic.currentStreak(d, weekdays, nextMon)) // Wochenende ungeplant, heute noch offen
        d = Logic.toggleDone(d, nextMon, "r")
        assertEquals(6, Logic.currentStreak(d, weekdays, nextMon))
        assertEquals(6, Logic.bestStreak(d, weekdays, nextMon))
    }

    @Test fun neverTwiceFlagsYesterday() {
        val d = Logic.addRelapse(base, mon, "p")
        val list = Logic.neverTwice(d, mon.plusDays(1)).map { it.id }.toSet()
        assertEquals(setOf("r", "p"), list)
    }

    @Test fun deleteRemovesHistory() {
        var d = Logic.toggleDone(base, mon, "r")
        d = Logic.deleteHabit(d, "r")
        assertTrue(d.day(mon).done.isEmpty())
        assertEquals(1, d.habits.size)
    }

    @Test fun habitsAreAnalysedAfterSevenDays() {
        assertFalse(Logic.isMature(read, mon.plusDays(5)))
        assertEquals(1L, Logic.daysUntilMature(read, mon.plusDays(5)))
        assertTrue(Logic.isMature(read, mon.plusDays(6)))
    }

    @Test fun topAndWorryNeverSameHabit() {
        val only = listOf(HabitScore(phone, 1, 0))
        assertNull(Logic.top(only))
        assertEquals("p", Logic.worry(only)?.habit?.id)
        val two = listOf(HabitScore(read, 2, 2), HabitScore(phone, 2, 1))
        assertEquals("r", Logic.top(two)?.habit?.id)
        assertEquals("p", Logic.worry(two)?.habit?.id)
        val single = listOf(HabitScore(read, 2, 1))
        assertEquals("r", Logic.top(single)?.habit?.id)
        assertNull(Logic.worry(single))
    }
}
