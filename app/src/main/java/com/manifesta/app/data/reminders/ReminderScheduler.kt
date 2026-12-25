package com.manifesta.app.data.reminders

/** Pemisah antara logika pengingat dan AlarmManager, supaya logikanya bisa diuji tanpa Android. */
interface ReminderScheduler {
    fun schedule(reminder: Reminder, triggerAtMillis: Long)

    /** Picu sekali jalan untuk "tunda"; tidak menimpa jadwal rutin pengingat yang sama. */
    fun snooze(reminder: Reminder, triggerAtMillis: Long)

    /** Membatalkan jadwal rutin dan tundaan. */
    fun cancel(reminderId: Long)
}
