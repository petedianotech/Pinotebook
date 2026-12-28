package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.TaskEntity

object ReminderScheduler {
    const val CHANNEL_ID_DEFAULT = "pinotebook_reminders"
    const val CHANNEL_ID_QUIET = "pinotebook_reminders_quiet"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_CATEGORY = "extra_task_category"
    const val EXTRA_TASK_DETAILS = "extra_task_details"
    const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
    const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
    const val ACTION_TRIGGER_REMINDER = "com.example.action.TASK_REMINDER"
    const val ACTION_COMPLETE_TASK = "com.example.action.COMPLETE_TASK"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID_DEFAULT) == null) {
                val mainChannel = NotificationChannel(
                    CHANNEL_ID_DEFAULT,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(mainChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_QUIET) == null) {
                val quietChannel = NotificationChannel(
                    CHANNEL_ID_QUIET,
                    "Quiet Task Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Task reminders without sound alerts."
                    setSound(null, null)
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(quietChannel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun schedule(
        context: Context,
        task: TaskEntity,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ) {
        val triggerAt = task.dueAtMillis ?: return
        if (!task.reminderEnabled || task.isCompleted || triggerAt <= System.currentTimeMillis()) {
            cancel(context, task.id)
            return
        }

        ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context, task, soundEnabled, vibrateEnabled)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (_: Exception) {
            // Never crash on vendor-specific AlarmManager edge cases
        }
    }

    fun cancel(context: Context, taskId: Long) {
        runCatching {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, TaskReminderReceiver::class.java).apply {
                action = ACTION_TRIGGER_REMINDER
            }
            val pi = PendingIntent.getBroadcast(
                context,
                taskId.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildPendingIntent(
        context: Context,
        task: TaskEntity,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_TITLE, task.title)
            putExtra(EXTRA_TASK_CATEGORY, task.category)
            putExtra(EXTRA_TASK_DETAILS, task.details)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(EXTRA_VIBRATE_ENABLED, vibrateEnabled)
        }
        return PendingIntent.getBroadcast(
            context,
            task.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
