package ir.mhb.barname_riz_man

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object AlarmScheduler {
    fun schedule(context: Context, task: Task) {
        if (task.done || task.dueAt <= System.currentTimeMillis()) return
        val intent = Intent(context, AlarmReceiver::class.java).putExtra("title", task.title).putExtra("id", task.id)
        val pi = PendingIntent.getBroadcast(context, task.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= 23) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.dueAt, pi)
            else manager.setExact(AlarmManager.RTC_WAKEUP, task.dueAt, pi)
        } catch (_: SecurityException) { manager.set(AlarmManager.RTC_WAKEUP, task.dueAt, pi) }
    }
}
