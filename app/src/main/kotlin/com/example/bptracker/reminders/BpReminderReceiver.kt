package com.example.bptracker.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.bptracker.MainActivity
import com.example.bptracker.data.repository.BpRepository

class BpReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val period = intent.getStringExtra(EXTRA_PERIOD) ?: "Daily"
        showReminderNotification(context, period)

        // Re-schedule next day's alarm automatically
        val settings = BpRepository.getInstance(context).settings.value
        BpReminderScheduler.syncReminders(context, settings)
    }

    companion object {
        const val CHANNEL_ID = "bp_measurement_reminders"
        const val EXTRA_PERIOD = "extra_period"

        fun showReminderNotification(context: Context, periodLabel: String) {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Blood Pressure Measurement Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily morning and evening reminders to log your blood pressure."
            }
            manager.createNotificationChannel(channel)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
                .setContentTitle("$periodLabel Blood Pressure Check")
                .setContentText("Time to rest for 5 minutes and log your systolic, diastolic, pulse, and weight.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val notificationId = if (periodLabel.contains("Morning", ignoreCase = true)) 1001 else 1002
            manager.notify(notificationId, notification)
        }
    }
}
