package com.manifesta.app.reminders

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.manifesta.app.MainActivity
import com.manifesta.app.R
import com.manifesta.app.data.LanguageStore
import com.manifesta.app.data.reminders.Reminder
import com.manifesta.app.data.reminders.ReminderChannels
import com.manifesta.app.data.reminders.ReminderKind
import com.manifesta.app.data.reminders.ReminderRepository
import com.manifesta.app.data.reminders.ReminderSound

object ReminderNotifier {
    private const val ALARM_TIMEOUT_MS = 60_000L
    private val ALARM_VIBRATION = longArrayOf(0, 500, 300, 500, 300, 500)

    /**
     * Saluran notifikasi tidak bisa diubah setelah dibuat, jadi satu saluran dibuat untuk setiap
     * kombinasi jenis, getar, dan suara. createNotificationChannel aman dipanggil berulang.
     */
    private fun ensureChannel(context: Context, reminder: Reminder, localized: Context): String {
        val id = ReminderChannels.id(reminder.kind, reminder.vibrate, reminder.soundUri)
        val isAlarm = reminder.kind == ReminderKind.ALARM

        val parts = mutableListOf(
            localized.getString(if (isAlarm) R.string.channel_alarms else R.string.channel_reminders)
        )
        if (reminder.soundUri != null) parts.add(localized.getString(R.string.channel_custom_sound))
        if (!reminder.vibrate) parts.add(localized.getString(R.string.channel_no_vibration))

        val channel = NotificationChannel(
            id,
            parts.joinToString(" · "),
            if (isAlarm) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
        )
        channel.enableVibration(reminder.vibrate)
        if (reminder.vibrate && isAlarm) channel.vibrationPattern = ALARM_VIBRATION

        if (reminder.soundUri == ReminderSound.SILENT) {
            channel.setSound(null, null)
        } else {
            val uri = reminder.soundUri?.let { Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(
                    if (isAlarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
                )
            channel.setSound(
                uri,
                AudioAttributes.Builder()
                    .setUsage(if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        return id
    }

    /** Tidak melakukan apa-apa jika notifikasi dimatikan pengguna. */
    @SuppressLint("MissingPermission")
    fun show(context: Context, reminder: Reminder) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val localized = LanguageStore.wrap(context)
        val isAlarm = reminder.kind == ReminderKind.ALARM
        val channelId = ensureChannel(context, reminder, localized)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.label.ifBlank { localized.getString(R.string.app_name) })
            .setContentText(
                localized.getString(
                    if (isAlarm) R.string.notif_alarm_text else R.string.notif_reminder_text
                )
            )
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(
                if (isAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER
            )
            .setPriority(
                if (isAlarm) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )

        if (isAlarm) {
            builder
                .setTimeoutAfter(ALARM_TIMEOUT_MS)
                .addAction(0, localized.getString(R.string.action_dismiss), actionIntent(context, reminder.id, ReminderActionReceiver.ACTION_DISMISS))
                .addAction(
                    0,
                    localized.getString(R.string.action_snooze, ReminderRepository.SNOOZE_MINUTES),
                    actionIntent(context, reminder.id, ReminderActionReceiver.ACTION_SNOOZE)
                )
        }

        val notification = builder.build()
        // Alarm: bunyi dan getar berulang sampai notifikasi dimatikan, dibuka, atau waktu habis.
        if (isAlarm) notification.flags = notification.flags or Notification.FLAG_INSISTENT

        manager.notify(reminder.id.toInt(), notification)
    }

    private fun actionIntent(context: Context, id: Long, action: String): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(action)
            .putExtra(ReminderActionReceiver.EXTRA_ID, id)
        val requestCode = if (action == ReminderActionReceiver.ACTION_SNOOZE) id.toInt() * 2 + 1 else id.toInt() * 2
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
