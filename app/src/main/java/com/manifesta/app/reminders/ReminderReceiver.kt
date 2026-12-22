package com.manifesta.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.manifesta.app.ManifestaApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Menerima picu alarm saat aplikasi tidak terbuka, menampilkan notifikasi, lalu menjadwalkan berikutnya. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        if (id < 0) return
        val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
        val isSnooze = intent.getBooleanExtra(EXTRA_SNOOZE, false)

        val pending = goAsync()
        val app = context.applicationContext as ManifestaApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = app.container.reminderRepository
                val reminder = repository.get(id)
                // Tundaan tetap berbunyi walau pengingat sekali-pakai sudah dinonaktifkan.
                if (reminder != null && (reminder.enabled || isSnooze)) {
                    ReminderNotifier.show(app, reminder)
                }
                // Tundaan adalah picu sekali jalan; jadwal rutin tidak disentuh.
                if (!isSnooze) repository.onFired(id, triggerAt)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.manifesta.app.action.FIRE_REMINDER"
        const val EXTRA_ID = "reminder_id"
        const val EXTRA_TRIGGER_AT = "trigger_at"
        const val EXTRA_SNOOZE = "snooze"
    }
}
