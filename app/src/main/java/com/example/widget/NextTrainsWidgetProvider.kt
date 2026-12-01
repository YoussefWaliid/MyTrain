package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.QitariApplication
import com.example.R
import com.example.utils.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NextTrainsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.ACTION_WIDGET_REFRESH"

        fun requestUpdateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextTrainsWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, NextTrainsWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextTrainsWidgetProvider::class.java))
            updateAllWidgets(context, manager, ids)
        }
    }

    private fun updateAllWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? QitariApplication
                val bundle = app?.timetableRepository?.timetable?.value
                val fav = app?.userDataRepository?.getLatestFavoriteSync()
                val nearestId = app?.preferencesRepository?.getLastNearestStationIdSync()

                val targetStationId = fav?.startStationId
                    ?: nearestId
                    ?: "abu_zaabal_balad"

                val station = bundle?.stations?.firstOrNull { it.id == targetStationId }
                    ?: bundle?.stations?.firstOrNull()

                val nextThree = if (station != null && app != null) {
                    app.timetableRepository.getStationBoard(station.id)
                        .filter { !it.isPastToday }
                        .take(3)
                } else {
                    emptyList()
                }

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_next_trains)
                    val title = if (station != null) "قطارات ${station.name}" else context.getString(R.string.widget_title)
                    views.setTextViewText(R.id.widget_station_title, title)

                    val openAppPending = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

                    val refreshPending = PendingIntent.getBroadcast(
                        context,
                        1,
                        Intent(context, NextTrainsWidgetProvider::class.java).apply {
                            action = ACTION_WIDGET_REFRESH
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

                    val rowIds = listOf(
                        Triple(R.id.widget_row_1, R.id.widget_train_1_info, R.id.widget_train_1_time),
                        Triple(R.id.widget_row_2, R.id.widget_train_2_info, R.id.widget_train_2_time),
                        Triple(R.id.widget_row_3, R.id.widget_train_3_info, R.id.widget_train_3_time)
                    )

                    if (nextThree.isEmpty()) {
                        views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
                        rowIds.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
                    } else {
                        views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                        rowIds.forEachIndexed { idx, (rowId, infoId, timeId) ->
                            val item = nextThree.getOrNull(idx)
                            if (item != null) {
                                views.setViewVisibility(rowId, View.VISIBLE)
                                views.setTextViewText(infoId, "قطار ${item.trainId} • إلى ${item.destination.name}")
                                val time12 = TimeUtils.formatTo12Hour(item.stopTime, true)
                                val minText = if (item.minutesUntil <= 0) "الآن" else "بعد ${item.minutesUntil} د"
                                views.setTextViewText(timeId, "$time12 ($minText)")
                            } else {
                                views.setViewVisibility(rowId, View.GONE)
                            }
                        }
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
