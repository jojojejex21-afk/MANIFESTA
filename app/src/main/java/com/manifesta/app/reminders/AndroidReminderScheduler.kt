package com.manifesta.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.manifesta.app.MainActivity
import com.manifesta.app.data.reminders.Reminder
import com.manifesta.app.data.reminders.ReminderKind
import com.manifesta.app.data.reminders.ReminderScheduler

object ExactAlarms {
    /** Izin alarm tepat waktu hanya ada di Android 12 ke atas. */
    fun isAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java)
        return manager.canScheduleExactAlarms()
    }
}

/**
 * Alarm (ALARM) memakai setAlarmClock: tepat waktu, tetap berbunyi di mode Doze, dan tidak butuh
 * izin alarm tepat waktu. Pengingat (REMINDER) memakai setExactAndAllowWhileIdle jika diizinkan,
 * jika tidak jatuh ke jadwal tidak tepat (bisa terlambat beberapa menit).
 * Tundaan memakai PendingIntent terpisah supaya tidak menimpa jadwal rutin berikutnya.
 */
class AndroidReminderScheduler(context: Context) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    override fun schedule(reminder: Reminder, triggerAtMillis: Long) {
        set(reminder, triggerAtMillis, fireIntent(reminder.id, triggerAtMillis, snooze = false))
    }

    override fun snooze(reminder: Reminder, triggerAtMillis: Long) {
        set(reminder, triggerAtMillis, fireIntent(reminder.id, triggerAtMillis, snooze = true))
    }

    override fun cancel(reminderId: Long) {
        alarmManager.cancel(fireIntent(reminderId, 0L, snooze = false))
        alarmManager.cancel(fireIntent(reminderId, 0L, snooze = true))
    }

    private fun set(reminder: Reminder, triggerAtMillis: Long, operation: PendingIntent) {
        if (reminder.kind == ReminderKind.ALARM) {
            val show = PendingIntent.getActivity(
                appContext,
                0,
                Intent(appContext, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, show), operation)
        } else {
            scheduleReminder(operation, triggerAtMillis)
        }
    }

    private fun scheduleReminder(operation: PendingIntent, triggerAtMillis: Long) {
        try {
            if (ExactAlarms.isAllowed(appContext)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        } catch (e: SecurityException) {
            // Izin dicabut tepat setelah dicek.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun fireIntent(id: Long, triggerAtMillis: Long, snooze: Boolean): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_FIRE)
            .putExtra(ReminderReceiver.EXTRA_ID, id)
            .putExtra(ReminderReceiver.EXTRA_TRIGGER_AT, triggerAtMillis)
            .putExtra(ReminderReceiver.EXTRA_SNOOZE, snooze)
        // Kode permintaan negatif untuk tundaan agar tidak bentrok dengan jadwal rutin.
        val requestCode = if (snooze) -id.toInt() - 1 else id.toInt()
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
