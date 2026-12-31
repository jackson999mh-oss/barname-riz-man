package ir.mhb.barname_riz_man

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = "planner_reminders"
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel(channel, "یادآوری کارها", NotificationManager.IMPORTANCE_HIGH))
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(context, channel) else Notification.Builder(context)
        notification.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("برنامه‌ریز من").setContentText(intent.getStringExtra("title") ?: "زمان انجام کار")
            .setAutoCancel(true)
        manager.notify((intent.getLongExtra("id", 1L)).toInt(), notification.build())
    }
}
