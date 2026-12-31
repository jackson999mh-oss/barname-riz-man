package ir.mhb.barname_riz_man

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            TaskStore(context).all().filter { !it.done }.forEach { AlarmScheduler.schedule(context, it) }
        }
    }
}
