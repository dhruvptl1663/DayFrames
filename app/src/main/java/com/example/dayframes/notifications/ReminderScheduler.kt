package com.example.dayframes.notifications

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
import com.example.dayframes.MainActivity
import com.example.dayframes.R
import com.example.dayframes.ui.onboarding.OnboardingPreferences
import java.time.ZonedDateTime

internal object ReminderScheduler {
    private const val RequestCode = 4091
    const val ChannelId = "daily_memory_reminder"
    private const val NotificationId = 4092

    fun nextReminderDateTime(
        hour: Int,
        minute: Int,
        now: ZonedDateTime = ZonedDateTime.now(),
        startTomorrow: Boolean = false,
    ): ZonedDateTime {
        val candidateToday = now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).atZone(now.zone)
        return if (startTomorrow || !candidateToday.isAfter(now)) {
            candidateToday.plusDays(1)
        } else {
            candidateToday
        }
    }

    fun schedule(
        context: Context,
        hour: Int,
        minute: Int,
        startTomorrow: Boolean = false,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = nextReminderDateTime(hour, minute, startTomorrow = startTomorrow)
            .toInstant()
            .toEpochMilli()
        val intent = reminderPendingIntent(context)
        alarmManager.cancel(intent)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(reminderPendingIntent(context))
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(ChannelId)
        if (existing != null) return
        val channel = NotificationChannel(
            ChannelId,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.reminder_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun postReminderNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NotificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_camera_filled)
            .setContentTitle(context.getString(R.string.reminder_notif_title))
            .setContentText(context.getString(R.string.reminder_notif_body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NotificationId, notification)
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = DailyReminderReceiver.ActionRemind
        }
        return PendingIntent.getBroadcast(
            context,
            RequestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val record = OnboardingPreferences.load(context)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                if (record.reminderEnabled) {
                    ReminderScheduler.schedule(context, record.reminderHour, record.reminderMinute, startTomorrow = false)
                }
            }
            ActionRemind -> {
                if (record.reminderEnabled) {
                    ReminderScheduler.postReminderNotification(context)
                    ReminderScheduler.schedule(context, record.reminderHour, record.reminderMinute, startTomorrow = true)
                }
            }
        }
    }

    companion object {
        const val ActionRemind = "com.example.dayframes.ACTION_DAILY_REMINDER"
    }
}
