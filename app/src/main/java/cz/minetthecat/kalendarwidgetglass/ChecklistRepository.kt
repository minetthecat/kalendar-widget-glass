package cz.minetthecat.kalendarwidgetglass

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ChecklistTask(
    val id: String,
    val title: String,
    val completed: Boolean,
)

object ChecklistRepository {

    fun all(context: Context): List<ChecklistTask> = synchronized(lock) {
        val saved = preferences(context).getString(KEY_TASKS, "[]") ?: "[]"
        val tasks = JSONArray(saved)
        List(tasks.length()) { index ->
            val task = tasks.getJSONObject(index)
            ChecklistTask(
                id = task.getString(FIELD_ID),
                title = task.getString(FIELD_TITLE),
                completed = task.getBoolean(FIELD_COMPLETED),
            )
        }
    }

    fun forWidget(context: Context, limit: Int): List<ChecklistTask> {
        val tasks = all(context)
        return (tasks.filterNot { it.completed } + tasks.filter { it.completed }).take(limit)
    }

    fun add(context: Context, title: String) = synchronized(lock) {
        save(context, all(context) + ChecklistTask(UUID.randomUUID().toString(), title, false))
    }

    fun setCompleted(context: Context, taskId: String, completed: Boolean) = synchronized(lock) {
        val tasks = all(context)
        if (tasks.none { it.id == taskId }) return@synchronized
        save(context, tasks.map { if (it.id == taskId) it.copy(completed = completed) else it })
    }

    fun toggle(context: Context, taskId: String) = synchronized(lock) {
        val tasks = all(context)
        if (tasks.none { it.id == taskId }) return@synchronized
        save(context, tasks.map {
            if (it.id == taskId) it.copy(completed = !it.completed) else it
        })
    }

    fun remove(context: Context, taskId: String) {
        synchronized(lock) {
            val tasks = all(context)
            if (tasks.any { it.id == taskId }) save(context, tasks.filterNot { it.id == taskId })
        }
    }

    private fun save(context: Context, tasks: List<ChecklistTask>) {
        val json = JSONArray()
        tasks.forEach { task ->
            json.put(
                JSONObject()
                    .put(FIELD_ID, task.id)
                    .put(FIELD_TITLE, task.title)
                    .put(FIELD_COMPLETED, task.completed),
            )
        }
        preferences(context).edit().putString(KEY_TASKS, json.toString()).apply()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    private val lock = Any()

    private const val PREFERENCES = "checklist_preferences"
    private const val KEY_TASKS = "tasks"
    private const val FIELD_ID = "id"
    private const val FIELD_TITLE = "title"
    private const val FIELD_COMPLETED = "completed"
}
