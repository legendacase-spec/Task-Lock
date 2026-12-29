package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.DateUtils

class TaskLockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = readSnapshot(context)
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId, snapshot)
        }
    }

    data class WidgetSnapshot(
        val isUnlocked: Boolean = false,
        val remainingSeconds: Int = 45 * 60,
        val streakDays: Int = 0,
        val completedTasks: Int = 0,
        val requiredTasks: Int = 5,
    )

    companion object {
        private const val PREFS_NAME = "tasklock_widget_snapshot"
        private const val KEY_UNLOCKED = "is_unlocked"
        private const val KEY_REMAINING_SEC = "remaining_sec"
        private const val KEY_STREAK = "streak_days"
        private const val KEY_COMPLETED = "completed_tasks"
        private const val KEY_REQUIRED = "required_tasks"

        fun saveAndRefresh(context: Context, snapshot: WidgetSnapshot) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_UNLOCKED, snapshot.isUnlocked)
                .putInt(KEY_REMAINING_SEC, snapshot.remainingSeconds)
                .putInt(KEY_STREAK, snapshot.streakDays)
                .putInt(KEY_COMPLETED, snapshot.completedTasks)
                .putInt(KEY_REQUIRED, snapshot.requiredTasks)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TaskLockWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                ids.forEach { id -> updateWidget(context, manager, id, snapshot) }
            }
        }

        private fun readSnapshot(context: Context): WidgetSnapshot {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return WidgetSnapshot(
                isUnlocked = sp.getBoolean(KEY_UNLOCKED, false),
                remainingSeconds = sp.getInt(KEY_REMAINING_SEC, 45 * 60),
                streakDays = sp.getInt(KEY_STREAK, 0),
                completedTasks = sp.getInt(KEY_COMPLETED, 0),
                requiredTasks = sp.getInt(KEY_REQUIRED, 5),
            )
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_task_lock)
            views.setTextViewText(
                R.id.widget_status_badge,
                context.getString(
                    if (snapshot.isUnlocked) R.string.widget_status_unlocked else R.string.widget_status_locked
                ),
            )
            views.setTextViewText(
                R.id.widget_time_value,
                DateUtils.formatCountdown(snapshot.remainingSeconds),
            )
            val dayLabel = if (snapshot.streakDays == 1) "day" else "days"
            views.setTextViewText(
                R.id.widget_streak_value,
                "${snapshot.streakDays} $dayLabel streak",
            )
            views.setTextViewText(
                R.id.widget_tasks_value,
                "${snapshot.completedTasks} / ${snapshot.requiredTasks} tasks",
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
