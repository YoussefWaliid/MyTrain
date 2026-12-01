package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.data.local.ScheduledAlarmEntity

object TrainAlarmScheduler {

    const val ACTION_TRIGGER_ALARM = "com.example.ACTION_TRAIN_ALARM"
    const val EXTRA_TRAIN_ID = "extra_train_id"
    const val EXTRA_STATION_ID = "extra_station_id"
    const val EXTRA_STATION_NAME = "extra_station_name"
    const val EXTRA_DEP_TIME = "extra_dep_time"
    const val EXTRA_LEAD_MIN = "extra_lead_min"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun buildExactAlarmSettingsIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    fun scheduleAlarm(
        context: Context,
        alarm: ScheduledAlarmEntity,
        stationName: String
    ): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TrainAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_TRAIN_ID, alarm.trainId)
            putExtra(EXTRA_STATION_ID, alarm.stationId)
            putExtra(EXTRA_STATION_NAME, stationName)
            putExtra(EXTRA_DEP_TIME, alarm.departureTime24)
            putExtra(EXTRA_LEAD_MIN, alarm.leadMinutes)
        }
        val requestCode = buildRequestCode(alarm.trainId, alarm.stationId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val exactGranted = canScheduleExactAlarms(context)
        return try {
            if (exactGranted) {
                am.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarm.triggerEpochMs,
                    pendingIntent
                )
            } else {
                // Graceful Doze-aware fallback if exact alarm permission is not yet granted
                am.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarm.triggerEpochMs,
                    pendingIntent
                )
            }
            exactGranted
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                alarm.triggerEpochMs,
                pendingIntent
            )
            false
        }
    }

    fun cancelAlarm(context: Context, trainId: String, stationId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TrainAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            buildRequestCode(trainId, stationId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            am.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildRequestCode(trainId: String, stationId: String): Int =
        "${trainId}_$stationId".hashCode()
}
