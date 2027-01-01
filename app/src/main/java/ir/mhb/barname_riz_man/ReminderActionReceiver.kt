package ir.mhb.barname_riz_man

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("id", -1L)
        if (taskId < 0) return

        val store = TaskStore(context)
        val task = store.all().firstOrNull { it.id == taskId } ?: return

        val notifications =
            context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager

        when (intent.action) {

            "TASK_DONE" -> {
                store.save(
                    store.all().map {
                        if (it.id == taskId) it.copy(done = true)
                        else it
                    }
                )

                AlarmScheduler.cancel(context, taskId)
                notifications.cancel(taskId.toInt())
            }

            "TASK_SNOOZE" -> {
                val alarmIntent = Intent(
                    context,
                    AlarmReceiver::class.java
                ).apply {
                    putExtra("id", taskId)
                    putExtra("title", task.title)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    taskId.hashCode(),
                    alarmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_IMMUTABLE
                )

                val alarmManager =
                    context.getSystemService(Context.ALARM_SERVICE)
                            as AlarmManager

                val snoozeTime =
                    System.currentTimeMillis() + 5 * 60 * 1000L

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            snoozeTime,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            snoozeTime,
                            pendingIntent
                        )
                    }
                } catch (_: SecurityException) {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        snoozeTime,
                        pendingIntent
                    )
                }

                notifications.cancel(taskId.toInt())
            }
        }
    }
}
