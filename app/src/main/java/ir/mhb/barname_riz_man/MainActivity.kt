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
    private val green = Color.rgb(15, 107, 87)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TaskStore(this)
        requestNotifications()
        buildScreen()
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 22, 18, 12)
            setBackgroundColor(Color.rgb(238, 244, 242))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val header = TextView(this).apply {
            text = "برنامه‌ریز من"
            textSize = 25f; setTextColor(green); gravity = Gravity.CENTER
        }
        root.addView(header, LinearLayout.LayoutParams(-1, 58))
        val add = Button(this).apply { text = "+ کار جدید"; setOnClickListener { addTask() } }
        root.addView(add, LinearLayout.LayoutParams(-1, 52))
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val backup = Button(this).apply { text = "پشتیبان‌گیری JSON"; setOnClickListener { backupInfo() } }
        root.addView(backup)
        setContentView(root)
        refresh()
    }

    private fun addTask(existing: Task? = null) {
        val title = EditText(this).apply { hint = "عنوان کار"; setText(existing?.title ?: "") }
        val period = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("روزانه", "به‌زودی", "بلندمدت"))
            setSelection(listOf("روزانه", "به‌زودی", "بلندمدت").indexOf(existing?.period ?: "به‌زودی").coerceAtLeast(0))
        }
        val urgent = CheckBox(this).apply { text = "فوری"; isChecked = existing?.urgent ?: false }
        val date = EditText(this).apply {
            hint = "تاریخ و ساعت (اختیاری؛ نمونه: 2026-12-29 18:30)"
            setText(existing?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(it.dueAt)) } ?: "")
        }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 10, 20, 10) }
        box.addView(title); box.addView(period); box.addView(urgent); box.addView(date)
        AlertDialog.Builder(this).setTitle(if (existing == null) "کار جدید" else "ویرایش کار")
            .setView(box).setNegativeButton("انصراف", null)
            .setPositiveButton("ذخیره") { _, _ ->
                val name = title.text.toString().trim()
                if (name.isNotEmpty()) {
                    val parsed = try { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(date.text.toString())?.time }
                        catch (_: Exception) { null }
                    val due = parsed ?: System.currentTimeMillis()
                    val tasks = store.all()
                    val task = Task(existing?.id ?: System.currentTimeMillis(), name,
                        period.selectedItem.toString(), urgent.isChecked, due, false)
                    if (existing == null) tasks.add(task) else {
                        val index = tasks.indexOfFirst { it.id == existing.id }
                        if (index >= 0) tasks[index] = task
                    }
                    store.save(tasks)
                    AlarmScheduler.schedule(this, task)
                    refresh()
                }
            }.show()
    }

    private fun refresh() {
        list.removeAllViews()
        val now = System.currentTimeMillis()
        val tasks = store.all().sortedWith(compareBy<Task> { it.done }.thenByDescending { it.urgent }.thenBy { it.dueAt })
        val groups = listOf("کارهای امروز", "عقب‌افتاده", "به‌زودی", "بلندمدت", "انجام‌شده‌ها")
        groups.forEach { group ->
            val h = TextView(this).apply { text = group; textSize = 18f; setTextColor(green); setPadding(4, 18, 4, 8) }
            list.addView(h)
            tasks.filter { t ->
                when (group) {
                    "انجام‌شده‌ها" -> t.done
                    "بلندمدت" -> !t.done && t.period == "بلندمدت"
                    "به‌زودی" -> !t.done && t.period == "به‌زودی" && t.dueAt >= now
                    "عقب‌افتاده" -> !t.done && t.dueAt < now
                    else -> !t.done && t.period == "روزانه" && Calendar.getInstance().run {
                        timeInMillis = t.dueAt
                        get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR) &&
                        get(Calendar.DAY_OF_YEAR) == Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                    }
                }
            }.forEach { t ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(10, 8, 10, 8); setBackgroundColor(if (t.urgent) 0xFFFFE6E6.toInt() else Color.WHITE)
                }
                val done = CheckBox(this).apply {
                    isChecked = t.done
                    setOnCheckedChangeListener { _, checked ->
                        val all = store.all().map { if (it.id == t.id) it.copy(done = checked) else it }
                        store.save(all); refresh()
                    }
                }
                val label = TextView(this).apply {
                    text = t.title + if (t.urgent) "\n🔴 فوری" else ""
                    textSize = 16f; setTextColor(if (t.urgent) Color.RED else Color.DKGRAY)
                }
                row.addView(done)
                row.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(Button(this).apply { text = "ویرایش"; setOnClickListener { addTask(t) } })
                row.addView(Button(this).apply { text = "حذف"; setOnClickListener {
                    AlertDialog.Builder(this@MainActivity).setMessage("این کار حذف شود؟")
                        .setNegativeButton("نه", null).setPositiveButton("حذف") { _, _ ->
                            store.save(store.all().filterNot { it.id == t.id }); refresh()
                        }.show()
                } })
                list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
            }
        }
    }

    private fun backupInfo() {
        Toast.makeText(this, "بخش خروجی و بازیابی فایل در مرحله بعد تکمیل می‌شود.", Toast.LENGTH_LONG).show()
    }
}
