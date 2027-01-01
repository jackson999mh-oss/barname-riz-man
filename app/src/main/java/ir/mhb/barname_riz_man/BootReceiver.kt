package ir.mhb.barname_riz_man

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val tasks = TaskStore(context).all()

        tasks.forEach { task ->
            if (!task.done && task.dueAt > System.currentTimeMillis()) {
                AlarmScheduler.schedule(context, task)
            } else {
                AlarmScheduler.cancel(context, task.id)
            }
        }

        FullWidgetProvider.refreshAll(context)
    }
}
