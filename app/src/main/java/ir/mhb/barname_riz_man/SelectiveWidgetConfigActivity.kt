
package ir.mhb.barname_riz_man

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView

class SelectiveWidgetConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setResult(RESULT_CANCELED)

        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )

        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefs = getSharedPreferences(
            "selective_widget_$widgetId",
            Context.MODE_PRIVATE
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.WHITE)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "تنظیم نمایش ویجت"
            textSize = 22f
            setTextColor(Color.rgb(15, 76, 61))
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        root.addView(title)

        val today = CheckBox(this).apply {
            text = "کارهای امروز"
            textSize = 17f
            isChecked = prefs.getBoolean("today", true)
        }

        val urgent = CheckBox(this).apply {
            text = "فوری‌ها"
            textSize = 17f
            isChecked = prefs.getBoolean("urgent", true)
        }

        val longTerm = CheckBox(this).apply {
            text = "کارهای بلندمدت"
            textSize = 17f
            isChecked = prefs.getBoolean("longterm", false)
        }

        root.addView(today)
        root.addView(urgent)
        root.addView(longTerm)

        val save = Button(this).apply {
            text = "ذخیره تنظیمات"
            setTextColor(Color.rgb(23, 76, 61))
            setBackgroundColor(Color.rgb(255, 234, 0))

            setOnClickListener {
                prefs.edit()
                    .putBoolean("today", today.isChecked)
                    .putBoolean("urgent", urgent.isChecked)
                    .putBoolean("longterm", longTerm.isChecked)
                    .apply()

                SelectiveWidgetProvider.updateWidget(
                    this@SelectiveWidgetConfigActivity,
                    AppWidgetManager.getInstance(this@SelectiveWidgetConfigActivity),
                    widgetId
                )

                val result = Intent().putExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    widgetId
                )

                setResult(RESULT_OK, result)
                finish()
            }
        }

        root.addView(save)

        setContentView(root)
    }
}
