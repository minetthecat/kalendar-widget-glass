package cz.minetthecat.kalendarwidgetglass

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews

class ChecklistWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        update(context, manager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TASK) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
            ChecklistRepository.toggle(context, taskId)
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "cz.minetthecat.kalendarwidgetglass.ACTION_TOGGLE_TASK"

        private const val EXTRA_TASK_ID = "task_id"
        private const val MAX_VISIBLE_TASKS = 5

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ChecklistWidgetProvider::class.java))
            if (ids.isNotEmpty()) update(context, manager, ids)
        }

        private fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            manager.updateAppWidget(ids, buildViews(context))
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_checklist)
            val style = WidgetAppearance.current(context)
            views.setInt(R.id.checklist_root, "setBackgroundResource", style.background)
            views.setTextColor(R.id.checklist_title, context.getColor(style.accent))
            views.setTextColor(R.id.checklist_add_button, context.getColor(style.secondaryText))
            views.setTextColor(R.id.checklist_empty, context.getColor(style.secondaryText))
            views.setOnClickPendingIntent(R.id.checklist_add_button, openAppIntent(context))

            val tasks = ChecklistRepository.forWidget(context, MAX_VISIBLE_TASKS)
            views.removeAllViews(R.id.checklist_tasks)
            views.setViewVisibility(
                R.id.checklist_empty,
                if (tasks.isEmpty()) View.VISIBLE else View.GONE,
            )
            if (tasks.isEmpty()) {
                views.setOnClickPendingIntent(R.id.checklist_empty, openAppIntent(context))
                return views
            }

            tasks.forEach { task ->
                val row = RemoteViews(context.packageName, R.layout.widget_checklist_task)
                row.setTextViewText(
                    R.id.checklist_task_mark,
                    context.getString(
                        if (task.completed) R.string.checklist_task_mark_done
                        else R.string.checklist_task_mark_open,
                    ),
                )
                row.setTextViewText(R.id.checklist_task_title, task.title)
                row.setTextColor(
                    R.id.checklist_task_mark,
                    context.getColor(style.accent),
                )
                row.setTextColor(
                    R.id.checklist_task_title,
                    context.getColor(style.primaryText),
                )
                row.setOnClickPendingIntent(
                    R.id.checklist_task_row,
                    toggleIntent(context, task.id),
                )
                views.addView(R.id.checklist_tasks, row)
            }
            return views
        }

        private fun toggleIntent(context: Context, taskId: String): PendingIntent {
            val intent = Intent(context, ChecklistWidgetProvider::class.java)
                .setAction(ACTION_TOGGLE_TASK)
                .setData(Uri.parse("kalendarwidgetglass://task/$taskId"))
                .putExtra(EXTRA_TASK_ID, taskId)
            return PendingIntent.getBroadcast(
                context,
                taskId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun openAppIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                20,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
