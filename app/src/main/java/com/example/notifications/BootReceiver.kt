package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PinotebookDatabase
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val db = PinotebookDatabase.getInstance(context)
                    val prefs = runCatching {
                        PreferencesRepository(context).settingsFlow.first()
                    }.getOrNull()
                    val upcoming = db.taskDao().getUpcomingReminders(System.currentTimeMillis())
                    upcoming.forEach { task ->
                        ReminderScheduler.schedule(
                            context,
                            task,
                            soundEnabled = prefs?.notificationSound ?: true,
                            vibrateEnabled = prefs?.notificationVibrate ?: true
                        )
                    }
                }
            } catch (_: Exception) {
                // Never crash boot broadcast receiver
            } finally {
                pendingResult.finish()
            }
        }
    }
}
