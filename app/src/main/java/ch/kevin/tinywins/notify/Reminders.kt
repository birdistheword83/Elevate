package ch.kevin.tinywins.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ch.kevin.tinywins.MainActivity
import ch.kevin.tinywins.R
import ch.kevin.tinywins.data.HabitType
import ch.kevin.tinywins.data.Logic
import ch.kevin.tinywins.data.Repository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Abend-Check (täglich) und Wochenbericht (Sonntag 18 Uhr). Inexakte Alarme genügen, keine Sonderrechte nötig. */
object Reminders {
    private const val CHANNEL = "tinywins_reminders"
    const val ACTION_EVENING = "ch.kevin.tinywins.EVENING"
    const val ACTION_WEEKLY = "ch.kevin.tinywins.WEEKLY"
    const val ACTION_CLOSE_DAY = "ch.kevin.tinywins.CLOSE_DAY"
    const val EXTRA_TAB = "tab"
    private const val ID_EVENING = 1
    private const val ID_WEEKLY = 2

    fun reschedule(context: Context) {
        val s = Repository.get(context).data.value.settings
        val am = context.getSystemService(AlarmManager::class.java)
        val evening = pending(context, ACTION_EVENING, ID_EVENING)
        val weekly = pending(context, ACTION_WEEKLY, ID_WEEKLY)
        am.cancel(evening); am.cancel(weekly)
        val now = LocalDateTime.now()
        if (s.eveningReminder) {
            var t = LocalDate.now().atTime(LocalTime.of(s.eveningMinutes / 60, s.eveningMinutes % 60))
            if (!t.isAfter(now)) t = t.plusDays(1)
            am.setWindow(AlarmManager.RTC_WAKEUP, millis(t), 10 * 60_000L, evening)
        }
        if (s.weeklyReport) {
            var t = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).atTime(18, 0)
            if (!t.isAfter(now)) t = t.plusWeeks(1)
            am.setWindow(AlarmManager.RTC_WAKEUP, millis(t), 10 * 60_000L, weekly)
        }
    }

    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun pending(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Erinnerungen", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Abend-Check und Wochenbericht"
            }
        )
    }

    private fun canNotify(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openApp(context: Context, tab: Int, code: Int): PendingIntent =
        PendingIntent.getActivity(
            context, code,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_TAB, tab)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun showEvening(context: Context) {
        val d = Repository.get(context).data.value
        val today = LocalDate.now()
        val s = Logic.summary(d, today, today)
        if (d.day(today).closed || (s.builds + s.avoids) == 0) return
        if (!canNotify(context)) return
        ensureChannel(context)
        val open = s.builds - s.done
        val text = buildString {
            append(if (open == 0) "Alles aufgebaut 💪 " else "Noch $open offen. ")
            if (Logic.scheduled(d, today, HabitType.AVOID).isNotEmpty()) append("Heute keine weiteren Rückfälle?")
            else append("Tag abschliessen?")
        }
        val close = PendingIntent.getBroadcast(
            context, 10,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_CLOSE_DAY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Abend-Check")
            .setContentText(text)
            .setContentIntent(openApp(context, 0, 11))
            .setAutoCancel(true)
            .addAction(0, "Tag abschliessen", close)
            .build()
        NotificationManagerCompat.from(context).notify(ID_EVENING, n)
    }

    fun showWeekly(context: Context) {
        if (!canNotify(context)) return
        val d = Repository.get(context).data.value
        if (d.activeHabits.isEmpty()) return
        val today = LocalDate.now()
        val w = Logic.week(d, Logic.monday(today), today)
        val q = w.quote?.let { "${(it * 100).toInt()} %" } ?: "–"
        ensureChannel(context)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Deine Woche: $q")
            .setContentText("${w.perfectDays} perfekte Tage, ${w.relapses} Rückfälle. Zeit fürs Review.")
            .setContentIntent(openApp(context, 2, 12))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_WEEKLY, n)
    }

    fun closeTodayFromNotification(context: Context) {
        val today = LocalDate.now()
        Repository.get(context).update { Logic.setClosed(it, today, true) }
        NotificationManagerCompat.from(context).cancel(ID_EVENING)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Reminders.ACTION_EVENING -> { Reminders.showEvening(context); Reminders.reschedule(context) }
            Reminders.ACTION_WEEKLY -> { Reminders.showWeekly(context); Reminders.reschedule(context) }
            Reminders.ACTION_CLOSE_DAY -> Reminders.closeTodayFromNotification(context)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Reminders.reschedule(context)
}
