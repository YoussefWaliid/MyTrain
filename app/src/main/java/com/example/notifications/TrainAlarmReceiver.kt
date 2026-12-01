package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.QitariApplication
import com.example.utils.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TrainAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? QitariApplication ?: return
        NotificationHelper.createChannels(context)

        when (intent.action) {
            TrainAlarmScheduler.ACTION_TRIGGER_ALARM -> {
                val trainId = intent.getStringExtra(TrainAlarmScheduler.EXTRA_TRAIN_ID) ?: return
                val stationId = intent.getStringExtra(TrainAlarmScheduler.EXTRA_STATION_ID) ?: ""
                val stationName = intent.getStringExtra(TrainAlarmScheduler.EXTRA_STATION_NAME) ?: ""
                val depTime = intent.getStringExtra(TrainAlarmScheduler.EXTRA_DEP_TIME) ?: ""
                val leadMin = intent.getIntExtra(TrainAlarmScheduler.EXTRA_LEAD_MIN, 15)

                val formattedTime = TimeUtils.formatTo12Hour(depTime, isArabic = true)
                NotificationHelper.showDepartureAlarmNotification(
                    context = context,
                    trainId = trainId,
                    stationName = stationName,
                    departureTimeFormatted = formattedTime,
                    leadMinutes = leadMin
                )

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.userDataRepository.removeAlarm(trainId, stationId)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val stations = app.timetableRepository.timetable.value.stations
                        val active = app.userDataRepository.getActiveAlarmsSync()
                        val now = System.currentTimeMillis()
                        for (alarm in active) {
                            if (alarm.triggerEpochMs > now) {
                                val stName = stations.firstOrNull { it.id == alarm.stationId }?.name ?: alarm.stationId
                                TrainAlarmScheduler.scheduleAlarm(context, alarm, stName)
                            } else {
                                app.userDataRepository.removeAlarmById(alarm.id)
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
