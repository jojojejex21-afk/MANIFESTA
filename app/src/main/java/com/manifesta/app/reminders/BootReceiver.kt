package com.manifesta.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.data.reminders.BootActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Memasang ulang alarm setelah restart, pembaruan aplikasi, atau perubahan zona waktu/jam. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!BootActions.shouldReschedule(intent.action)) return
        val recompute = BootActions.needsRecompute(intent.action)
        val pending = goAsync()
        val app = context.applicationContext as ManifestaApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.reminderRepository.rescheduleAll(recompute)
            } finally {
                pending.finish()
            }
        }
    }
}
