package ch.kevin.elevate.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Speicherformat (auch für Export/Import). Version erhöhen, wenn sich das Format ändert. */
object JsonCodec {
    const val FORMAT = 1

    fun encode(d: AppData): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("app", "Elevate")
        root.put("habits", JSONArray().apply {
            d.habits.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id); put("name", h.name); put("emoji", h.emoji)
                    put("type", h.type.name)
                    put("days", JSONArray(h.days.sorted()))
                    put("identity", h.identity); put("cue", h.cue); put("attractive", h.attractive)
                    put("twoMinute", h.twoMinute); put("reward", h.reward)
                    put("created", h.created.toString()); put("archived", h.archived); put("order", h.order)
                    put("weeklyTarget", h.weeklyTarget)
                })
            }
        })
        root.put("days", JSONObject().apply {
            d.days.filterValues { !it.isEmpty }.forEach { (date, e) ->
                put(date.toString(), JSONObject().apply {
                    put("done", JSONArray(e.done.sorted()))
                    put("relapses", JSONObject().apply { e.relapses.forEach { (k, v) -> put(k, v) } })
                    put("closed", e.closed)
                })
            }
        })
        root.put("reviews", JSONObject().apply {
            d.reviews.forEach { (date, r) ->
                put(date.toString(), JSONObject().apply {
                    put("good", r.good); put("bad", r.bad); put("change", r.change)
                })
            }
        })
        val s = d.settings
        root.put("settings", JSONObject().apply {
            put("eveningReminder", s.eveningReminder); put("eveningMinutes", s.eveningMinutes)
            put("weeklyReport", s.weeklyReport); put("theme", s.theme.name)
            put("askedNotificationPermission", s.askedNotificationPermission)
        })
        return root.toString(1)
    }

    fun decode(text: String): AppData {
        val root = JSONObject(text)
        require(root.optString("app", "Elevate") in setOf("Elevate", "TinyWins")) { "Keine Elevate-Datei" }  // TinyWins = früherer Name
        val habits = root.optJSONArray("habits")?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Habit(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    emoji = o.optString("emoji", "⭐"),
                    type = runCatching { HabitType.valueOf(o.getString("type")) }.getOrDefault(HabitType.BUILD),
                    days = o.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: (1..7).toSet(),
                    identity = o.optString("identity"), cue = o.optString("cue"),
                    attractive = o.optString("attractive"), twoMinute = o.optString("twoMinute"),
                    reward = o.optString("reward"),
                    created = LocalDate.parse(o.getString("created")),
                    archived = o.optBoolean("archived", false),
                    order = o.optInt("order", i),
                    weeklyTarget = o.optInt("weeklyTarget", 0),
                )
            }
        } ?: emptyList()
        val days = mutableMapOf<LocalDate, DayEntry>()
        root.optJSONObject("days")?.let { obj ->
            obj.keys().forEach { k ->
                val o = obj.getJSONObject(k)
                val done = o.optJSONArray("done")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet()
                val rel = mutableMapOf<String, Int>()
                o.optJSONObject("relapses")?.let { r -> r.keys().forEach { rel[it] = r.getInt(it) } }
                days[LocalDate.parse(k)] = DayEntry(done, rel, o.optBoolean("closed", false))
            }
        }
        val reviews = mutableMapOf<LocalDate, WeekReview>()
        root.optJSONObject("reviews")?.let { obj ->
            obj.keys().forEach { k ->
                val o = obj.getJSONObject(k)
                reviews[LocalDate.parse(k)] = WeekReview(o.optString("good"), o.optString("bad"), o.optString("change"))
            }
        }
        val so = root.optJSONObject("settings")
        val settings = if (so == null) Settings() else Settings(
            eveningReminder = so.optBoolean("eveningReminder", true),
            eveningMinutes = so.optInt("eveningMinutes", 21 * 60),
            weeklyReport = so.optBoolean("weeklyReport", true),
            theme = runCatching { ThemeMode.valueOf(so.getString("theme")) }.getOrDefault(ThemeMode.SYSTEM),
            askedNotificationPermission = so.optBoolean("askedNotificationPermission", false),
        )
        return AppData(habits, days, reviews, settings)
    }
}
