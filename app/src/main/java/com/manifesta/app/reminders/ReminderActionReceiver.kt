package com.manifesta.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.data.reminders.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Tombol "Matikan" dan "Tunda" pada notifikasi alarm. */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        if (id < 0) return
        NotificationManagerCompat.from(context).cancel(id.toInt())

        if (intent.action == ACTION_SNOOZE) {
            val pending = goAsync()
            val app = context.applicationContext as ManifestaApplication
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app.container.reminderRepository.snooze(id, ReminderRepository.SNOOZE_MINUTES)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_DISMISS = "com.manifesta.app.action.DISMISS_REMINDER"
        const val ACTION_SNOOZE = "com.manifesta.app.action.SNOOZE_REMINDER"
        const val EXTRA_ID = "reminder_id"
    }
}
