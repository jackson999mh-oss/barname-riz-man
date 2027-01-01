
package ir.mhb.barname_riz_man

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class SelectiveWidgetProvider : AppWidgetProvider() {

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
                R.layout.widget_selective
            )

            val prefs = context.getSharedPreferences(
                "selective_widget_$widgetId",
                Context.MODE_PRIVATE
            )

            val showToday = prefs.getBoolean("today", true)
            val showUrgent = prefs.getBoolean("urgent", true)
            val showLongTerm = prefs.getBoolean("longterm", false)

            val tasks = TaskStore(context).all().filter { !it.done }
            val today = Calendar.getInstance()

            val selectedTasks = tasks.filter { task ->
                val date = Calendar.getInstance().apply {
                    timeInMillis = task.dueAt
                }

                val isToday =
                    task.period == "روزانه" &&
                    date.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    date.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)

                (showToday && isToday) ||
                (showUrgent && task.urgent) ||
                (showLongTerm && task.period == "بلندمدت")
            }.distinctBy { it.id }
                .sortedWith(
                    compareByDescending<Task> { it.urgent }
                        .thenBy { it.dueAt }
                )

            val titleParts = mutableListOf<String>()
            if (showToday) titleParts.add("امروز")
            if (showUrgent) titleParts.add("فوری‌ها")
            if (showLongTerm) titleParts.add("بلندمدت")

            views.setTextViewText(
                R.id.selective_title,
                titleParts.joinToString(" + ").ifEmpty { "هیچ بخشی انتخاب نشده" }
            )

            views.setTextViewText(
                R.id.selective_tasks,
                if (selectedTasks.isEmpty()) {
                    "کاری برای نمایش وجود ندارد"
                } else {
                    selectedTasks.take(8).joinToString("\n") {
                        (if (it.urgent) "🔴 " else "• ") + it.title
                    }
                }
            )

            val configIntent = Intent(
                context,
                SelectiveWidgetConfigActivity::class.java
            ).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            val configPending = PendingIntent.getActivity(
                context,
                3000 + widgetId,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(
                R.id.selective_settings,
                configPending
            )

            manager.updateAppWidget(widgetId, views)
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, SelectiveWidgetProvider::class.java)
            )

            ids.forEach { updateWidget(context, manager, it) }
        }
    }
}
