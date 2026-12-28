package com.shafin.gymfolio.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.shafin.gymfolio.GymFolioApplication
import com.shafin.gymfolio.MainActivity
import com.shafin.gymfolio.R
import com.shafin.gymfolio.domain.RotationQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight zero-dependency Material You Home Screen Widget (GM-603).
 * Uses system dynamic colors on Android 12+ via res/values-v31/colors.xml.
 */
class GymFolioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as GymFolioApplication
                val routines = app.repository.observeRoutinesWithDays().first()
                val def = routines.firstOrNull { it.routine.isDefault }
                val next = def?.let {
                    RotationQueue.computeNextDay(it.days, it.routine.lastCompletedDayId) { d -> d.day.id }.day
                }

                val subtitle = if (def != null && next != null) {
                    "Up next · ${def.routine.name}"
                } else {
                    "GymFolio"
                }
                val title = next?.day?.name ?: if (routines.isEmpty()) "Create a plan" else "Pick a workout"
                val meta = next?.let { "${it.exercises.size} exercises · ${it.totalSets} sets" } ?: "Tap to open app"

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pi = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_gymfolio).apply {
                        setTextViewText(R.id.widget_subtitle, subtitle)
                        setTextViewText(R.id.widget_title, title)
                        setTextViewText(R.id.widget_meta, meta)
                        setOnClickPendingIntent(R.id.widget_root, pi)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
