package ru.gymnasium5.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            WidgetRenderer.update(context, appWidgetManager, id)
        }
        scheduleMidnight(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            updateAll(context)
            scheduleMidnight(context)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        WidgetRenderer.update(context, appWidgetManager, appWidgetId)
    }

    override fun onDisabled(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        am?.cancel(midnightIntent(context))
    }

    companion object {
        const val ACTION_REFRESH = "ru.gymnasium5.schedule.REFRESH"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ScheduleWidget::class.java)
            )
            for (id in ids) {
                WidgetRenderer.update(context, manager, id)
            }
        }

        fun scheduleMidnight(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 5)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            try {
                am.setInexactRepeating(
                    AlarmManager.RTC,
                    cal.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    midnightIntent(context)
                )
            } catch (ignored: Exception) {
            }
        }

        private fun midnightIntent(context: Context): PendingIntent {
            val intent = Intent(context, ScheduleWidget::class.java).apply {
                action = ACTION_REFRESH
            }
            return PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

object WidgetRenderer {

    fun update(context: Context, manager: AppWidgetManager, widgetId: Int) {
        try {
            manager.updateAppWidget(widgetId, build(context))
        } catch (ignored: Exception) {
            // Launcher may reject a stale widget id while it is being removed.
        }
    }

    /** Builds the remote layout for the current theme and day. */
    fun build(context: Context): RemoteViews {
        val store = ScheduleStore(context)
        val theme = Themes.byId(store.themeId)
        val accent = store.accent ?: theme.accent

        val today = Calendar.getInstance()
        var day = today.dayIndex()
        val weekend = day < 0
        val dateCal: Calendar
        if (weekend) {
            day = 0
            dateCal = nextMonday()
        } else {
            dateCal = today
        }
        val lessons = store.lessons(day)

        val views = RemoteViews(context.packageName, theme.widgetLayout)

        views.setTextViewText(
            R.id.widget_label,
            if (weekend) "ПЛАН" else "СЕГОДНЯ"
        )
        views.setTextViewText(R.id.widget_day, Days.full[day])
        views.setTextViewText(R.id.widget_date, dateLabel(dateCal))

        views.setTextColor(R.id.widget_label, accent)
        views.setTextColor(R.id.widget_day, theme.text)
        views.setTextColor(R.id.widget_date, theme.muted)
        views.setTextColor(R.id.widget_footer, theme.muted)
        views.setInt(R.id.widget_accent, "setBackgroundColor", accent)

        views.removeAllViews(R.id.widget_list)
        if (lessons.isEmpty()) {
            views.setViewVisibility(R.id.widget_list, View.GONE)
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            views.setTextColor(R.id.widget_empty, theme.muted)
        } else {
            views.setViewVisibility(R.id.widget_list, View.VISIBLE)
            views.setViewVisibility(R.id.widget_empty, View.GONE)
            for (lesson in lessons) {
                val row = RemoteViews(context.packageName, theme.rowLayout)
                row.setTextViewText(R.id.row_num, lesson.num.toString())
                row.setTextViewText(R.id.row_subject, lesson.subject)
                val detail = if (lesson.room.isBlank()) {
                    "${lesson.start}–${lesson.end}"
                } else {
                    "каб. ${lesson.room}"
                }
                row.setTextViewText(R.id.row_room, detail)
                row.setTextViewText(
                    R.id.row_time,
                    if (lesson.room.isBlank()) "" else "${lesson.start}–${lesson.end}"
                )
                row.setTextColor(R.id.row_num, accent)
                row.setTextColor(R.id.row_subject, theme.text)
                row.setTextColor(R.id.row_room, theme.muted)
                row.setTextColor(R.id.row_time, theme.muted)
                views.addView(R.id.widget_list, row)
            }
        }

        val open = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("widget_day", day)
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pending)
        return views
    }
}
