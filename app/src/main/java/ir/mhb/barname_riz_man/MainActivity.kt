
package ir.mhb.barname_riz_man

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {

    private lateinit var store: TaskStore
    private lateinit var list: LinearLayout

    private val green = Color.rgb(15, 76, 61)
    private val yellow = Color.rgb(255, 234, 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TaskStore(this)

        requestNotifications()
        requestExactAlarmPermission()
        buildScreen()

        if (intent.getBooleanExtra("quick_add", false)) {
            intent.removeExtra("quick_add")
            addTask()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        if (intent.getBooleanExtra("quick_add", false)) {
            intent.removeExtra("quick_add")
            addTask()
        }

        refresh()
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                10
            )
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(AlarmManager::class.java)

            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    val intent = Intent(
                        android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                    )
                    startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(
                        this,
                        "لطفاً مجوز یادآوری دقیق را از تنظیمات فعال کن.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.WHITE)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val header = TextView(this).apply {
            text = "MHB Planner"
            textSize = 25f
            setTextColor(green)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setBackgroundColor(yellow)
        }

        root.addView(header, LinearLayout.LayoutParams(-1, 64))

        val add = Button(this).apply {
            text = "+ کار جدید"
            textSize = 17f
            setOnClickListener { addTask() }
        }

        root.addView(add, LinearLayout.LayoutParams(-1, 52))

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        refresh()
    }

    private fun addTask(existing: Task? = null) {
        val title = EditText(this).apply {
            hint = "عنوان کار"
            setText(existing?.title ?: "")
        }

        val categories = listOf("روزانه", "به‌زودی", "بلندمدت")

        val period = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                categories
            )
            setSelection(
                categories.indexOf(existing?.period ?: "روزانه").coerceAtLeast(0)
            )
        }

        val urgent = CheckBox(this).apply {
            text = "🔴 فوری"
            isChecked = existing?.urgent ?: false
        }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val date = EditText(this).apply {
            hint = "تاریخ و ساعت: 2027-01-01 18:30"
            setText(
                existing?.let { dateFormat.format(Date(it.dueAt)) }
                    ?: dateFormat.format(Date())
            )
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 10, 20, 10)
            addView(title)
            addView(period)
            addView(urgent)
            addView(date)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "کار جدید" else "ویرایش کار")
            .setView(box)
            .setNegativeButton("انصراف", null)
            .setPositiveButton("ذخیره", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = title.text.toString().trim()

                if (name.isEmpty()) {
                    title.error = "عنوان کار را وارد کن"
                    return@setOnClickListener
                }

                val parsed = try {
                    dateFormat.isLenient = false
                    dateFormat.parse(date.text.toString().trim())?.time
                } catch (_: Exception) {
                    null
                }

                if (parsed == null) {
                    date.error = "تاریخ و ساعت معتبر نیست"
                    return@setOnClickListener
                }

                val tasks = store.all()
                val task = Task(
                    existing?.id ?: System.currentTimeMillis(),
                    name,
                    period.selectedItem.toString(),
                    urgent.isChecked,
                    parsed,
                    existing?.done ?: false
                )

                if (existing == null) {
                    tasks.add(task)
                } else {
                    val index = tasks.indexOfFirst { it.id == existing.id }
                    if (index >= 0) tasks[index] = task
                }

                store.save(tasks)
                AlarmScheduler.schedule(this@MainActivity, task)
                refresh()
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun refresh() {
        list.removeAllViews()

        val tasks = store.all().sortedWith(
            compareBy<Task> { it.done }
                .thenByDescending { it.urgent }
                .thenBy { it.dueAt }
        )

        val groups = listOf(
            "روزانه" to "روزانه",
            "به‌زودی" to "به‌زودی",
            "بلندمدت" to "بلندمدت",
            "انجام‌شده‌ها" to "انجام‌شده‌ها"
        )

        groups.forEach { (heading, category) ->

            val sectionTasks = tasks.filter {
                if (category == "انجام‌شده‌ها") it.done
                else !it.done && it.period == category
            }

            val header = TextView(this).apply {
                text = "$heading  (${sectionTasks.size})"
                textSize = 19f
                setTextColor(green)
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(6, 20, 6, 10)
            }

            list.addView(header)

            sectionTasks.forEach { task ->

                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(8, 8, 8, 8)
                    setBackgroundColor(
                        if (task.urgent) 0xFFFFE6E6.toInt()
                        else 0xFFF5F7F5.toInt()
                    )
                }

                val done = CheckBox(this).apply {
                    isChecked = task.done

                    setOnCheckedChangeListener { _, checked ->
                        val updatedTask = task.copy(done = checked)

                        val all = store.all().map {
                            if (it.id == task.id) updatedTask else it
                        }

                        store.save(all)

                        if (checked) {
                            AlarmScheduler.cancel(this@MainActivity, task.id)
                        } else {
                            AlarmScheduler.schedule(this@MainActivity, updatedTask)
                        }

                        refresh()
                    }
                }

                val label = TextView(this).apply {
                    text = task.title +
                        if (task.urgent) "\n🔴 فوری" else ""

                    textSize = 15f
                    setTextColor(if (task.urgent) Color.RED else Color.DKGRAY)

                    if (task.urgent) {
                        setTypeface(null, android.graphics.Typeface.BOLD)
                    }
                }

                row.addView(done)
                row.addView(label, LinearLayout.LayoutParams(0, -2, 1f))

                row.addView(Button(this).apply {
                    text = "ویرایش"
                    setOnClickListener { addTask(task) }
                })

                row.addView(Button(this).apply {
                    text = "حذف"

                    setOnClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setMessage("این کار حذف شود؟")
                            .setNegativeButton("انصراف", null)
                            .setPositiveButton("حذف") { _, _ ->
                                AlarmScheduler.cancel(this@MainActivity, task.id)

                                store.save(
                                    store.all().filterNot { it.id == task.id }
                                )

                                refresh()
                            }
                            .show()
                    }
                })

                list.addView(
                    row,
                    LinearLayout.LayoutParams(-1, -2).apply {
                        bottomMargin = 8
                    }
                )
            }
        }
    }
}
