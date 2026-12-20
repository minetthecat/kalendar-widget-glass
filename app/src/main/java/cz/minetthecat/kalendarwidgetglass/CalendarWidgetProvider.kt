package cz.minetthecat.kalendarwidgetglass

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.view.View
import android.widget.RemoteViews

class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        update(context, manager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_PROVIDER_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> refreshAll(context)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(refreshIntent(context, REQ_ALARM))
    }

    companion object {
        const val ACTION_REFRESH = "cz.minetthecat.kalendarwidgetglass.ACTION_REFRESH"

        private const val REQ_CLICK_REFRESH = 0
        private const val REQ_OPEN_APP = 1
        private const val REQ_OPEN_EVENT = 2
        private const val REQ_OPEN_CALENDAR = 3
        private const val REQ_ALARM = 10

        /** Překreslí všechny umístěné widgety (volá se i z MainActivity). */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))
            if (ids.isNotEmpty()) update(context, manager, ids)
        }

        private fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val hasPermission =
                context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
            val events = if (hasPermission) CalendarRepository.nextEvents(context, 2) else emptyList()
            manager.updateAppWidget(ids, buildViews(context, hasPermission, events))
            scheduleRefresh(context, events)
        }

        private fun buildViews(context: Context, hasPermission: Boolean, events: List<CalEvent>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)
            val style = WidgetAppearance.current(context)
            views.setInt(R.id.widget_root, "setBackgroundResource", style.background)
            views.setTextColor(R.id.widget_title, context.getColor(style.accent))
            views.setTextColor(R.id.refresh_button, context.getColor(style.secondaryText))
            views.setTextColor(R.id.event1_when, context.getColor(style.secondaryText))
            views.setTextColor(R.id.event2_when, context.getColor(style.secondaryText))
            views.setTextColor(R.id.event1_title, context.getColor(style.primaryText))
            views.setTextColor(R.id.event2_title, context.getColor(style.primaryText))
            views.setTextColor(R.id.empty_text, context.getColor(style.secondaryText))
            views.setOnClickPendingIntent(R.id.refresh_button, refreshIntent(context, REQ_CLICK_REFRESH))

            views.setViewVisibility(R.id.event1, View.GONE)
            views.setViewVisibility(R.id.event2, View.GONE)
            views.setViewVisibility(R.id.empty_text, View.GONE)

            if (!hasPermission) {
                views.setTextViewText(R.id.empty_text, context.getString(R.string.widget_need_permission))
                views.setViewVisibility(R.id.empty_text, View.VISIBLE)
                views.setOnClickPendingIntent(R.id.empty_text, openAppIntent(context))
                return views
            }

            if (events.isEmpty()) {
                views.setTextViewText(R.id.empty_text, context.getString(R.string.widget_no_events))
                views.setViewVisibility(R.id.empty_text, View.VISIBLE)
                views.setOnClickPendingIntent(R.id.empty_text, openCalendarIntent(context))
                return views
            }

            val rows = listOf(
                Triple(R.id.event1, R.id.event1_when, R.id.event1_title),
                Triple(R.id.event2, R.id.event2_when, R.id.event2_title),
            )
            events.take(rows.size).forEachIndexed { i, ev ->
                val (row, whenId, titleId) = rows[i]
                views.setViewVisibility(row, View.VISIBLE)
                views.setTextViewText(whenId, EventFormatter.whenText(ev))
                views.setTextViewText(titleId, ev.title)
                views.setOnClickPendingIntent(row, openEventIntent(context, ev))
            }
            return views
        }

        /**
         * Naplánuje překreslení ve chvíli, kdy se změní stav první události
         * (začne nebo skončí), aby widget nezůstal zastaralý až do dalšího pravidelného updatu.
         */
        private fun scheduleRefresh(context: Context, events: List<CalEvent>) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = refreshIntent(context, REQ_ALARM)
            alarm.cancel(pi)
            val now = System.currentTimeMillis()
            val trigger = events
                .map { if (it.begin > now) it.begin else it.end }
                .filter { it > now }
                .minOrNull() ?: return
            alarm.set(AlarmManager.RTC, trigger + 1_000L, pi) // nepřesný alarm, nevyžaduje zvláštní oprávnění
        }

        private fun refreshIntent(context: Context, requestCode: Int): PendingIntent {
            val intent = Intent(context, CalendarWidgetProvider::class.java).setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun openAppIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context, REQ_OPEN_APP, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun openEventIntent(context: Context, ev: CalEvent): PendingIntent {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, ev.id)
            val intent = Intent(Intent.ACTION_VIEW)
                .setData(uri)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, ev.begin)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, ev.end)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context, REQ_OPEN_EVENT, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun openCalendarIntent(context: Context): PendingIntent {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context, REQ_OPEN_CALENDAR, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
