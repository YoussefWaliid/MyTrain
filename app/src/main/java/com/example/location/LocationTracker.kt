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

    fun hasForegroundLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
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

        _locationState.value = LocationUiState.Loading
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    emitLocation(location)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            if (last != null) {
                                emitLocation(last)
                            } else {
                                _locationState.value = LocationUiState.Error(
                                    messageAr = "تعذر تحديد موقعك حالياً، تأكد من وضوح إشارة GPS أو اختر المحطة يدوياً.",
                                    messageEn = "Unable to get GPS fix. Check signal or pick a station manually."
                                )
                            }
                        }
                }
            }
            .addOnFailureListener {
                _locationState.value = LocationUiState.Error(
                    messageAr = "حدث خطأ أثناء قراءة الموقع. يمكنك اختيار المحطة يدوياً.",
                    messageEn = "Location read failed. You can pick a station manually."
                )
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

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { emitLocation(it) }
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

    private fun emitLocation(location: Location) {
        val accuracy = location.accuracy
        _locationState.value = LocationUiState.Available(
            lat = location.latitude,
            lng = location.longitude,
            accuracyMeters = accuracy,
            isPoorAccuracy = accuracy > 120f
        )
    }
}
