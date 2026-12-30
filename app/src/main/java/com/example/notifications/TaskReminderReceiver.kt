package com.example.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PinotebookDatabase
import com.example.data.PreferencesRepository
import com.example.data.TaskRepeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        val isTest = intent.action == ReminderScheduler.ACTION_TEST_REMINDER ||
            intent.action == "TEST_REMINDER"
        if (taskId <= 0L && !isTest) return

        when (intent.action) {
            ReminderScheduler.ACTION_COMPLETE_TASK -> {
                val pendingResult = goAsync()
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                scope.launch {
                    try {
                        withTimeoutOrNull(4_500L) {
                            val db = PinotebookDatabase.getInstance(context)
                            val task = db.taskDao().getTaskById(taskId)
                            val now = System.currentTimeMillis()
                            if (task != null && TaskRepeat.fromName(task.repeatRule) != TaskRepeat.NONE) {
                                val nextDue = ReminderScheduler.nextRecurringDueMillis(
                                    task.dueAtMillis ?: now,
                                    task.repeatRule
                                )
                                val nextTask = task.copy(
                                    dueAtMillis = nextDue,
                                    reminderEnabled = nextDue != null,
                                    isCompleted = false,
                                    completedAtMillis = null,
                                    updatedAtMillis = now
                                )
                                db.taskDao().updateTask(nextTask)
                                val prefs = runCatching {
                                    PreferencesRepository(context).settingsFlow.first()
                                }.getOrNull()
                                ReminderScheduler.schedule(
                                    context,
                                    nextTask,
                                    soundEnabled = prefs?.notificationSound ?: true,
                                    vibrateEnabled = prefs?.notificationVibrate ?: true
                                )
                            } else {
                                db.taskDao().setCompleted(taskId, true, now, now)
                                ReminderScheduler.cancel(context, taskId)
                            }
                            context.getSystemService(NotificationManager::class.java)
                                ?.cancel(ReminderScheduler.safeNotificationId(taskId))
                        }
                    } catch (_: Exception) {
                        // Never crash broadcast receiver
                    } finally {
                        pendingResult.finish()
                    }
                }
                return
            }

            ReminderScheduler.ACTION_SNOOZE_TASK -> {
                val pendingResult = goAsync()
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                scope.launch {
                    try {
                        withTimeoutOrNull(4_500L) {
                            val db = PinotebookDatabase.getInstance(context)
                            val task = db.taskDao().getTaskById(taskId)
                            if (task != null && !task.isCompleted) {
                                val newDue = System.currentTimeMillis() + (15 * 60_000L)
                                val snoozed = task.copy(
                                    dueAtMillis = newDue,
                                    reminderEnabled = true,
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                                db.taskDao().updateTask(snoozed)
                                val prefs = runCatching {
                                    PreferencesRepository(context).settingsFlow.first()
                                }.getOrNull()
                                ReminderScheduler.schedule(
                                    context,
                                    snoozed,
                                    soundEnabled = prefs?.notificationSound ?: true,
                                    vibrateEnabled = prefs?.notificationVibrate ?: true
                                )
                            }
                            context.getSystemService(NotificationManager::class.java)
                                ?.cancel(ReminderScheduler.safeNotificationId(taskId))
                        }
                    } catch (_: Exception) {
                        // Never crash broadcast receiver
                    } finally {
                        pendingResult.finish()
                    }
                }
                return
            }
        }

        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Task reminder"
        val category = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_CATEGORY) ?: "Personal"
        val details = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_DETAILS).orEmpty()
        val soundEnabled = intent.getBooleanExtra(ReminderScheduler.EXTRA_SOUND_ENABLED, true)
        val vibrateEnabled = intent.getBooleanExtra(ReminderScheduler.EXTRA_VIBRATE_ENABLED, true)

        showNotification(
            context = context,
            notificationId = ReminderScheduler.safeNotificationId(taskId),
            taskId = taskId,
            title = title,
            category = category,
            details = details,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled
        )
    }

    companion object {
        fun showNotification(
            context: Context,
            notificationId: Int,
            taskId: Long,
            title: String,
            category: String,
            details: String,
            soundEnabled: Boolean = true,
            vibrateEnabled: Boolean = true
        ) {
            runCatching {
                ReminderScheduler.ensureChannels(context)
                if (!ReminderScheduler.hasNotificationPermission(context)) return

                val channelId = if (soundEnabled) {
                    ReminderScheduler.CHANNEL_ID_DEFAULT
                } else {
                    ReminderScheduler.CHANNEL_ID_QUIET
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("open_tab", "tasks")
                }
                val openPending = PendingIntent.getActivity(
                    context,
                    notificationId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val bodyText = if (details.isNotBlank()) details else "Scheduled reminder in $category"

                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_pinotebook)
                    .setContentTitle(title)
                    .setContentText(bodyText)
                    .setSubText(category)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                    .setPriority(
                        if (soundEnabled) NotificationCompat.PRIORITY_HIGH
                        else NotificationCompat.PRIORITY_DEFAULT
                    )
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(false)
                    .setContentIntent(openPending)

                if (!vibrateEnabled) {
                    builder.setVibrate(longArrayOf(0L))
                }

                if (taskId > 0L) {
                    val doneIntent = Intent(context, TaskReminderReceiver::class.java).apply {
                        action = ReminderScheduler.ACTION_COMPLETE_TASK
                        putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    }
                    val donePending = PendingIntent.getBroadcast(
                        context,
                        notificationId + 100_000,
                        doneIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(
                        R.drawable.ic_stat_pinotebook,
                        context.getString(R.string.action_mark_done),
                        donePending
                    )

                    val snoozeIntent = Intent(context, TaskReminderReceiver::class.java).apply {
                        action = ReminderScheduler.ACTION_SNOOZE_TASK
                        putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    }
                    val snoozePending = PendingIntent.getBroadcast(
                        context,
                        notificationId + 200_000,
                        snoozeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(
                        R.drawable.ic_stat_pinotebook,
                        "Snooze 15m",
                        snoozePending
                    )
                }

                val manager = context.getSystemService(NotificationManager::class.java)
                manager?.notify(notificationId, builder.build())
            }
        }
    }
}
