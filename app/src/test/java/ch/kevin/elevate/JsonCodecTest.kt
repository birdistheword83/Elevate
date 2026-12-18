package ch.kevin.elevate

import ch.kevin.elevate.data.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class JsonCodecTest {
    @Test fun roundTrip() {
        val day = LocalDate.of(2026, 12, 17)
        var d = AppData(
            habits = Logic.starterHabits(day).map { if (it.id == "s2") it.copy(weeklyTarget = 3) else it },
            reviews = mapOf(Logic.monday(day) to WeekReview("Kaffee-Kopplung", "Mi vergessen", "Buch aufs Kissen")),
            settings = Settings(eveningMinutes = 20 * 60 + 30, theme = ThemeMode.DARK),
        )
        d = Logic.toggleDone(d, day, "s1")
        d = Logic.addRelapse(d, day, "s4"); d = Logic.addRelapse(d, day, "s4")
        d = Logic.setClosed(d, day, true)
        assertEquals(d, JsonCodec.decode(JsonCodec.encode(d)))
    }
}
