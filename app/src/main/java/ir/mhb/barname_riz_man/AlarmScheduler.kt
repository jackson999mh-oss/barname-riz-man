
package ir.mhb.barname_riz_man

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object AlarmScheduler {

    private fun pendingIntent(
        context: Context,
        taskId: Long,
        title: String
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("id", taskId)
            putExtra("title", title)
        }

        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancel(context: Context, taskId: Long) {
        val pi = pendingIntent(context, taskId, "")
        val manager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        manager.cancel(pi)
        pi.cancel()
    }

    fun schedule(context: Context, task: Task) {
        cancel(context, task.id)

        if (task.done || task.dueAt <= System.currentTimeMillis()) {
            return
        }

        val pi = pendingIntent(context, task.id, task.title)

        val manager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    task.dueAt,
                    pi
                )
            } else {
                manager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    task.dueAt,
                    pi
                )
            }
        } catch (_: SecurityException) {
            manager.set(
                AlarmManager.RTC_WAKEUP,
                task.dueAt,
                pi
            )
        }
    }
}
