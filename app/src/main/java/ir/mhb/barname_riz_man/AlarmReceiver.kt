package ir.mhb.barname_riz_man

import android.app.*
import android.content.*
import android.os.Build
import android.media.RingtoneManager

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("id", -1L)
        val title = intent.getStringExtra("title") ?: "زمان انجام کار"

        if (taskId < 0) return

        val channelId = "planner_reminders"

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "یادآوری کارها",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    null
                )
            }
            manager.createNotificationChannel(channel)
        }

        val doneIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "TASK_DONE"
            putExtra("id", taskId)
        }

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "TASK_SNOOZE"
            putExtra("id", taskId)
            putExtra("title", title)
        }

        val donePending = PendingIntent.getBroadcast(
            context, taskId.toInt() + 10,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePending = PendingIntent.getBroadcast(
            context, taskId.toInt() + 20,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = PendingIntent.getActivity(
            context, taskId.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(context, channelId)
        } else {
            Notification.Builder(context)
        }

        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("MHB Planner")
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .addAction(android.R.drawable.checkbox_on_background, "انجام شد", donePending)
            .addAction(android.R.drawable.ic_lock_idle_alarm, "۵ دقیقه دیگر", snoozePending)
            .build()

        manager.notify(taskId.toInt(), notification)
    }
}
