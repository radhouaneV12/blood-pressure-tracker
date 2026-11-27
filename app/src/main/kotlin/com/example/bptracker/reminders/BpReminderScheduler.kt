package com.example.bptracker.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.bptracker.domain.model.UserSettings
import java.util.Calendar

object BpReminderScheduler {

    private const val REQ_MORNING = 2001
    private const val REQ_EVENING = 2002

    fun syncReminders(context: Context, settings: UserSettings) {
        if (settings.morningReminderEnabled) {
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_MORNING,
                hour = settings.morningReminderHour,
                minute = settings.morningReminderMinute,
                periodLabel = "Morning"
            )
        } else {
            cancelAlarm(context, REQ_MORNING)
        }

        if (settings.eveningReminderEnabled) {
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_EVENING,
                hour = settings.eveningReminderHour,
                minute = settings.eveningReminderMinute,
                periodLabel = "Evening"
            )
        } else {
            cancelAlarm(context, REQ_EVENING)
        }
    }

    private fun scheduleDailyAlarm(
        context: Context,
        requestCode: Int,
        hour: Int,
        minute: Int,
        periodLabel: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BpReminderReceiver::class.java).apply {
            putExtra(BpReminderReceiver.EXTRA_PERIOD, periodLabel)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }

    private fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BpReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
