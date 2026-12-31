package ir.mhb.barname_riz_man

data class Task(
    val id: Long,
    val title: String,
    val period: String,
    val urgent: Boolean,
    val dueAt: Long,
    val done: Boolean = false
)
