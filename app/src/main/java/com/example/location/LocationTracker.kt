package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.LocationUiState
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocationTracker(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    private val _locationState = MutableStateFlow<LocationUiState>(LocationUiState.Idle)
    val locationState: StateFlow<LocationUiState> = _locationState.asStateFlow()

    private var activeCallback: LocationCallback? = null
    private var lastGoodFixTimeMs: Long = 0L
    private var lastGoodFixAccuracyM: Float = Float.MAX_VALUE

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasForegroundLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return hasFineLocationPermission() || coarse
    }

    fun hasBackgroundLocationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isGpsEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    fun refreshOnce() {
        if (!hasForegroundLocationPermission()) {
            _locationState.value = LocationUiState.PermissionDenied
            return
        }
        if (!isGpsEnabled()) {
            _locationState.value = LocationUiState.GpsDisabled
            return
        }

        if (_locationState.value !is LocationUiState.Available) {
            _locationState.value = LocationUiState.Loading
        }

        val hasFine = hasFineLocationPermission()
        val request = CurrentLocationRequest.Builder()
            .setPriority(
                if (hasFine) Priority.PRIORITY_HIGH_ACCURACY
                else Priority.PRIORITY_BALANCED_POWER_ACCURACY
            )
            .setGranularity(
                if (hasFine) Granularity.GRANULARITY_FINE
                else Granularity.GRANULARITY_PERMISSION_LEVEL
            )
            .setMaxUpdateAgeMillis(15_000L)
            .setDurationMillis(10_000L)
            .build()

        fusedClient.getCurrentLocation(request, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    emitLocation(location, forceAccept = true)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            val ageMs = if (last != null) System.currentTimeMillis() - last.time else Long.MAX_VALUE
                            if (last != null && ageMs <= 120_000L) {
                                emitLocation(last, forceAccept = false)
                            } else if (_locationState.value !is LocationUiState.Available) {
                                _locationState.value = LocationUiState.Error(
                                    messageAr = "تعذر تحديد موقعك بدقة حالياً، تأكد من فتح GPS أو اختر المحطة يدوياً.",
                                    messageEn = "Unable to get a fresh GPS fix. Check signal or pick a station manually."
                                )
                            }
                        }
                }
            }
            .addOnFailureListener {
                if (_locationState.value !is LocationUiState.Available) {
                    _locationState.value = LocationUiState.Error(
                        messageAr = "حدث خطأ أثناء قراءة الموقع. يمكنك اختيار المحطة يدوياً.",
                        messageEn = "Location read failed. You can pick a station manually."
                    )
                }
            }
    }

    @SuppressLint("MissingPermission")
    fun startContinuousUpdates(intervalMs: Long = 10_000L) {
        if (!hasForegroundLocationPermission()) {
            _locationState.value = LocationUiState.PermissionDenied
            return
        }
        if (!isGpsEnabled()) {
            _locationState.value = LocationUiState.GpsDisabled
            return
        }
        stopContinuousUpdates()

        val hasFine = hasFineLocationPermission()
        val request = LocationRequest.Builder(
            if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            intervalMs
        )
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setGranularity(
                if (hasFine) Granularity.GRANULARITY_FINE else Granularity.GRANULARITY_PERMISSION_LEVEL
            )
            .setWaitForAccurateLocation(hasFine)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { emitLocation(it, forceAccept = false) }
            }
        }
        activeCallback = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    fun stopContinuousUpdates() {
        activeCallback?.let { fusedClient.removeLocationUpdates(it) }
        activeCallback = null
    }

    fun markPermissionDenied() {
        _locationState.value = LocationUiState.PermissionDenied
    }

    private fun emitLocation(location: Location, forceAccept: Boolean) {
        val nowMs = System.currentTimeMillis()
        val accuracy = location.accuracy
        val hasFine = hasFineLocationPermission()

        // Guard against overwriting an accurate recent GPS fix with a noisy/coarse cell-tower fix
        val currentIsAvailable = _locationState.value is LocationUiState.Available
        val hasRecentAccurateFix = currentIsAvailable &&
            lastGoodFixAccuracyM <= 100f &&
            (nowMs - lastGoodFixTimeMs) <= 45_000L
        if (!forceAccept && hasRecentAccurateFix && accuracy > 200f) {
            return
        }

        if (accuracy <= 100f) {
            lastGoodFixAccuracyM = accuracy
            lastGoodFixTimeMs = nowMs
        }

        _locationState.value = LocationUiState.Available(
            lat = location.latitude,
            lng = location.longitude,
            accuracyMeters = accuracy,
            isPoorAccuracy = accuracy > 150f,
            isApproximateOnly = !hasFine
        )
    }
}
