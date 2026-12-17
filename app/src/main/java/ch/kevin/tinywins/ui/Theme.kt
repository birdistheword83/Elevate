package ch.kevin.tinywins.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.kevin.tinywins.data.Ampel
import ch.kevin.tinywins.data.ThemeMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Aufbauen = Blau, Vermeiden = Orange (auch bei Farbschwäche unterscheidbar). Grün/Gelb/Rot nur für die Ampel.
val BuildBlue = Color(0xFF2563EB)
val AvoidOrange = Color(0xFFEA580C)
val AmpelGreen = Color(0xFF16A34A)
val AmpelYellow = Color(0xFFEAB308)
val AmpelRed = Color(0xFFDC2626)
val Gold = Color(0xFFF59E0B)

fun ampelColor(a: Ampel) = when (a) {
    Ampel.GREEN -> AmpelGreen
    Ampel.YELLOW -> AmpelYellow
    Ampel.RED -> AmpelRed
    Ampel.NONE -> Color.Gray
}

val DE: Locale = Locale.GERMAN
fun dayShort(d: DayOfWeek) = d.getDisplayName(TextStyle.SHORT, DE).removeSuffix(".")
fun dateLong(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", DE))
fun dateShort(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("d.M.", DE))
fun pct(q: Float?) = if (q == null) "–" else "${Math.round(q * 100)} %"

@Composable
fun TinyWinsTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (dark) darkColorScheme(
        primary = Color(0xFF7AA2FF), secondary = AvoidOrange,
        background = Color(0xFF101318), surface = Color(0xFF101318),
        surfaceContainer = Color(0xFF1A1F27), surfaceContainerHigh = Color(0xFF222833),
    ) else lightColorScheme(
        primary = BuildBlue, secondary = AvoidOrange,
        background = Color(0xFFF6F7FB), surface = Color(0xFFF6F7FB),
        surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEDEFF5),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title != null) Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            content()
        }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Canvas(Modifier.padding(end = 4.dp).size(10.dp)) { drawCircle(color) }
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
