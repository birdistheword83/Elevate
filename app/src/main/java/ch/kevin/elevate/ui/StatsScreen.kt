package ch.kevin.elevate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.elevate.data.AppData
import ch.kevin.elevate.data.HabitType
import ch.kevin.elevate.data.Logic
import java.time.DayOfWeek

@Composable
fun StatsScreen(vm: MainViewModel, data: AppData, modifier: Modifier) {
    val today = vm.today
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Statistik", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (data.activeHabits.isEmpty()) {
            Text("Noch keine Gewohnheiten erfasst.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        val allScores = data.activeHabits.map { Logic.totalScore(data, it, today) }
        val scores = allScores.filter { Logic.isMature(it.habit, today) }
        val young = data.activeHabits.filter { !Logic.isMature(it, today) }
        val votes = allScores.sumOf { it.successes }
        val tracked = data.days.count { it.value.closed }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Identitäts-Stimmen", votes.toString(), Modifier.weight(1f), BuildBlue)
            StatTile("perfekte Tage in Folge", Logic.perfectDayStreak(data, today).toString(), Modifier.weight(1f), Gold)
            StatTile("Tage erfasst", tracked.toString(), Modifier.weight(1f))
        }

        // Verlauf über 12 Wochen
        val thisMonday = Logic.monday(today)
        val weeks = (11 downTo 0).map { Logic.week(data, thisMonday.minusWeeks(it.toLong()), today) }
        SectionCard(title = "Verlauf (12 Wochen)") {
            val track = MaterialTheme.colorScheme.surfaceContainerHigh
            val line = MaterialTheme.colorScheme.outlineVariant
            Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                val slot = size.width / weeks.size
                val bw = slot * 0.6f
                val y80 = size.height * 0.2f
                drawLine(line, Offset(0f, y80), Offset(size.width, y80), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                weeks.forEachIndexed { i, w ->
                    val x = i * slot + (slot - bw) / 2
                    drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(6f))
                    val q = w.quote ?: return@forEachIndexed
                    val h = size.height * q
                    drawRoundRect(ampelColor(Logic.ampel(q)), Offset(x, size.height - h), Size(bw, h), CornerRadius(6f))
                }
            }
            Row {
                weeks.forEachIndexed { i, w ->
                    Text(
                        if (i % 2 == 1 || i == weeks.lastIndex) "KW${w.monday.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)}" else "",
                        Modifier.weight(1f), fontSize = 9.sp, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    )
                }
            }
            Text("Gestrichelt: 80 %-Ziel (grüne Ampel)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionCard(title = "Pro Gewohnheit") {
            Row {
                Text("", Modifier.weight(1f))
                Text("Quote", Modifier.width(52.dp), fontSize = 11.sp, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Serie", Modifier.width(44.dp), fontSize = 11.sp, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Rekord", Modifier.width(50.dp), fontSize = 11.sp, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (scores.isEmpty()) Text("Noch keine Gewohnheit läuft ${Logic.MIN_DAYS} Tage.", fontSize = 13.sp)
            scores.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider()
                val h = s.habit
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${h.emoji} ${h.name}", fontSize = 14.sp, maxLines = 1)
                        QuoteBar(s.quote ?: 0f, if (h.type == HabitType.BUILD) BuildBlue else AvoidOrange)
                    }
                    Text(pct(s.quote), Modifier.width(52.dp), fontSize = 13.sp, textAlign = TextAlign.End)
                    Text("🔥" + Logic.currentStreak(data, h, today) + if (h.isWeekly) "W" else "", Modifier.width(44.dp), fontSize = 13.sp, textAlign = TextAlign.End)
                    Text(Logic.bestStreak(data, h, today).toString() + if (h.isWeekly) "W" else "", Modifier.width(50.dp), fontSize = 13.sp, textAlign = TextAlign.End)
                }
                if (h.identity.isNotBlank()) Text(
                    "«${h.identity}» – ${s.successes} Stimmen dafür",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (young.isNotEmpty()) YoungHabitsInfo(young, today)
        }

        if (data.activeHabits.any { it.type == HabitType.AVOID }) {
            val byDay = Logic.relapsesByWeekday(data)
            val max = (byDay.maxOrNull() ?: 0).coerceAtLeast(1)
            SectionCard(title = "Rückfälle nach Wochentag") {
                Canvas(Modifier.fillMaxWidth().height(80.dp)) {
                    val slot = size.width / 7
                    val bw = slot * 0.55f
                    byDay.forEachIndexed { i, n ->
                        if (n == 0) return@forEachIndexed
                        val h = size.height * n / max
                        drawRoundRect(AvoidOrange, Offset(i * slot + (slot - bw) / 2, size.height - h), Size(bw, h), CornerRadius(6f))
                    }
                }
                Row {
                    DayOfWeek.entries.forEachIndexed { i, d ->
                        Text("${dayShort(d)}\n${byDay[i]}", Modifier.weight(1f), fontSize = 11.sp, textAlign = TextAlign.Center)
                    }
                }
                val worst = byDay.indices.maxByOrNull { byDay[it] }
                if (worst != null && byDay[worst] > 0) Text(
                    "Am ${DayOfWeek.of(worst + 1).getDisplayName(java.time.format.TextStyle.FULL, DE)} ist die Versuchung am grössten. Plane dort einen Ersatz ein.",
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
