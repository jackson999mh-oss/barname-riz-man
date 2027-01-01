package ir.mhb.barname_riz_man

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class TaskStore(private val context: Context) {

    private val prefs = context.getSharedPreferences(
        "planner_data",
        Context.MODE_PRIVATE
    )

    fun all(): MutableList<Task> {
        val arr = try {
            JSONArray(prefs.getString("tasks", "[]"))
        } catch (_: Exception) {
            JSONArray()
        }

        val out = mutableListOf<Task>()

        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue

            out.add(
                Task(
                    o.optLong("id"),
                    o.optString("title"),
                    o.optString("period", "به‌زودی"),
                    o.optBoolean("urgent"),
                    o.optLong("dueAt"),
                    o.optBoolean("done")
                )
            )
        }

        return out
    }

    fun save(tasks: List<Task>) {
        val arr = JSONArray()

        tasks.forEach { task ->
            arr.put(
                JSONObject()
                    .put("id", task.id)
                    .put("title", task.title)
                    .put("period", task.period)
                    .put("urgent", task.urgent)
                    .put("dueAt", task.dueAt)
                    .put("done", task.done)
            )
        }

        prefs.edit()
            .putString("tasks", arr.toString())
            .apply()

        FullWidgetProvider.refreshAll(context)
    }
}
