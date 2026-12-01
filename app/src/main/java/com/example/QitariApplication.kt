package com.example

import android.app.Application
import com.example.data.local.QitariDatabase
import com.example.data.repository.AppUpdateRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.TimetableRepository
import com.example.data.repository.UserDataRepository
import com.example.location.LocationTracker
import com.example.notifications.NotificationHelper
import org.osmdroid.config.Configuration
import java.io.File

class QitariApplication : Application() {

    lateinit var database: QitariDatabase
        private set
    lateinit var timetableRepository: TimetableRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var userDataRepository: UserDataRepository
        private set
    lateinit var locationTracker: LocationTracker
        private set
    lateinit var appUpdateRepository: AppUpdateRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)

        // Configure osmdroid cache strictly in app internal cache dir (no storage permission needed)
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
        }

        database = QitariDatabase.getInstance(this)
        timetableRepository = TimetableRepository(this)
        preferencesRepository = PreferencesRepository(this)
        userDataRepository = UserDataRepository(
            favoriteDao = database.favoriteRouteDao(),
            historyDao = database.tripHistoryDao(),
            delayReportDao = database.delayReportDao(),
            alarmDao = database.scheduledAlarmDao()
        )
        locationTracker = LocationTracker(this)
        appUpdateRepository = AppUpdateRepository(this)
    }
}
