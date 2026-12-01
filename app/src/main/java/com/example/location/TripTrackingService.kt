package com.example.location

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.example.QitariApplication
import com.example.model.Station
import com.example.model.TrainDirection
import com.example.notifications.NotificationHelper
import com.example.utils.GeoUtils
import com.example.utils.TimeUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveServiceTripSnapshot(
    val trainId: String,
    val destinationId: String,
    val currentStationName: String,
    val nextStationName: String?,
    val etaMinutes: Int,
    val distanceToDestinationMeters: Double?,
    val arrivalAlertTriggered: Boolean
)

class TripTrackingService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.START_TRIP_TRACKING"
        const val ACTION_STOP = "com.example.action.STOP_TRIP_TRACKING"
        const val EXTRA_TRAIN_ID = "extra_train_id"
        const val EXTRA_DIRECTION = "extra_direction"
        const val EXTRA_START_STATION_ID = "extra_start_station_id"
        const val EXTRA_DEST_STATION_ID = "extra_dest_station_id"
        const val EXTRA_ALERT_MINUTES = "extra_alert_minutes"

        private val _serviceSnapshot = MutableStateFlow<ActiveServiceTripSnapshot?>(null)
        val serviceSnapshot: StateFlow<ActiveServiceTripSnapshot?> = _serviceSnapshot.asStateFlow()

        fun start(
            context: Context,
            trainId: String,
            direction: TrainDirection,
            startStationId: String,
            destStationId: String,
            alertMinutesBefore: Int
        ) {
            val intent = Intent(context, TripTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TRAIN_ID, trainId)
                putExtra(EXTRA_DIRECTION, direction.id)
                putExtra(EXTRA_START_STATION_ID, startStationId)
                putExtra(EXTRA_DEST_STATION_ID, destStationId)
                putExtra(EXTRA_ALERT_MINUTES, alertMinutesBefore)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, TripTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var fusedClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null

    private var trackedTrainId: String = ""
    private var orderedStations: List<Station> = emptyList()
    private var trainTimes: List<String> = emptyList()
    private var destinationStation: Station? = null
    private var alertMinutesThreshold: Int = 3
    private var hasFiredArrivalAlert: Boolean = false

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        NotificationHelper.createChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                trackedTrainId = intent.getStringExtra(EXTRA_TRAIN_ID) ?: ""
                val dirId = intent.getStringExtra(EXTRA_DIRECTION) ?: TrainDirection.TO_SHEBEEN.id
                val destId = intent.getStringExtra(EXTRA_DEST_STATION_ID) ?: ""
                alertMinutesThreshold = intent.getIntExtra(EXTRA_ALERT_MINUTES, 3)
                hasFiredArrivalAlert = false

                val app = applicationContext as? QitariApplication
                val bundle = app?.timetableRepository?.timetable?.value
                val train = bundle?.trains?.firstOrNull { it.id == trackedTrainId }
                if (bundle == null || train == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val dir = TrainDirection.fromId(dirId)
                orderedStations = app.timetableRepository.getStationsOrder(dir, bundle.stations)
                trainTimes = train.times
                destinationStation = orderedStations.firstOrNull { it.id == destId }
                    ?: orderedStations.last()

                promoteToForeground("متابعة رحلة قطار $trackedTrainId", "جاري تتبع الموقع والمحطات...")
                startLocationUpdates()
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground(title: String, content: String) {
        val stopPending = PendingIntent.getService(
            this,
            901,
            Intent(this, TripTrackingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationHelper.buildTrackingNotification(this, title, content, stopPending)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.TRACKING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NotificationHelper.TRACKING_NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val tracker = (applicationContext as? QitariApplication)?.locationTracker
        if (tracker == null || !tracker.hasForegroundLocationPermission()) {
            stopSelf()
            return
        }

        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 8_000L)
            .setMinUpdateIntervalMillis(4_000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                serviceScope.launch {
                    evaluateTripProgress(loc.latitude, loc.longitude)
                }
            }
        }
        locationCallback = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun evaluateTripProgress(lat: Double, lng: Double) {
        val dest = destinationStation ?: return
        val destIdx = orderedStations.indexOfFirst { it.id == dest.id }.takeIf { it >= 0 }
            ?: orderedStations.lastIndex

        val nearest = GeoUtils.findNearestStation(lat, lng, orderedStations) ?: return
        val currentIdx = orderedStations.indexOfFirst { it.id == nearest.station.id }.coerceAtLeast(0)
        val nextStation = orderedStations.getOrNull((currentIdx + 1).coerceAtMost(destIdx))

        val distToDest = GeoUtils.haversineMeters(lat, lng, dest.coords.lat, dest.coords.lng)
        val nowMin = TimeUtils.currentMinutesOfDay()
        val destTimeMin = TimeUtils.parseMinutesOfDay(trainTimes.getOrNull(destIdx) ?: "") ?: nowMin
        val etaMin = (destTimeMin - nowMin).coerceAtLeast(0)

        val insideGeofence = distToDest <= dest.geofenceRadiusM
        val withinEtaThreshold = currentIdx in (destIdx - 1)..destIdx && etaMin <= alertMinutesThreshold

        if (!hasFiredArrivalAlert && (insideGeofence || withinEtaThreshold)) {
            hasFiredArrivalAlert = true
            val reason = if (insideGeofence) {
                "دخلت نطاق محطة ${dest.name} (${dest.geofenceRadiusM} متر) — استعد للنزول!"
            } else {
                "يتبقى حوالي $etaMin دقائق على الوصول إلى محطة ${dest.name}."
            }
            NotificationHelper.showArrivalAlertNotification(this, dest.name, reason)
        }

        val statusText = buildString {
            append("المحطة الحالية: ${nearest.station.name}")
            if (nextStation != null && nextStation.id != nearest.station.id) {
                append(" • التالية: ${nextStation.name}")
            }
            append(" • الوصول خلال $etaMin د")
        }
        promoteToForeground("قطار $trackedTrainId إلى ${dest.name}", statusText)

        _serviceSnapshot.value = ActiveServiceTripSnapshot(
            trainId = trackedTrainId,
            destinationId = dest.id,
            currentStationName = nearest.station.name,
            nextStationName = nextStation?.name,
            etaMinutes = etaMin,
            distanceToDestinationMeters = distToDest,
            arrivalAlertTriggered = hasFiredArrivalAlert
        )
    }

    private fun stopTracking() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
        _serviceSnapshot.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
