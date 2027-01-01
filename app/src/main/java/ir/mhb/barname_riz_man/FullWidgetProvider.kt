
package ir.mhb.barname_riz_man

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class FullWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    companion object {

        fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val views = RemoteViews(
                context.packageName,
                R.layout.widget_full
            )

            val tasks = TaskStore(context).all().filter { !it.done }
            val today = Calendar.getInstance()

            val todayTasks = tasks.filter {
                val date = Calendar.getInstance().apply {
                    timeInMillis = it.dueAt
                }
                date.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                date.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
            }

            val urgentTasks = tasks.filter { it.urgent }

            views.setTextViewText(
                R.id.widget_today_count,
                "امروز: ${todayTasks.size}"
            )

            views.setTextViewText(
                R.id.widget_today_tasks,
                if (todayTasks.isEmpty()) "هنوز کاری ثبت نشده"
                else todayTasks.take(5).joinToString("\n") { "• ${it.title}" }
            )

            views.setTextViewText(
                R.id.widget_urgent_tasks,
                if (urgentTasks.isEmpty()) "مورد فوری وجود ندارد"
                else urgentTasks.take(5).joinToString("\n") { "🔴 ${it.title}" }
            )

            val addIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("quick_add", true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val addPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(
                R.id.widget_add_button,
                addPendingIntent
            )

            manager.updateAppWidget(widgetId, views)
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, FullWidgetProvider::class.java)
            )
            ids.forEach { updateWidget(context, manager, it) }
        }
    }
}
