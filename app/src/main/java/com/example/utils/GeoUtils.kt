package com.example.utils

import com.example.model.Coords
import com.example.model.NearestStationResult
import com.example.model.Station
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val WALKING_SPEED_METERS_PER_MIN = 78.0 // ~4.7 km/h

    /**
     * Haversine great-circle distance in meters between two WGS84 coordinates.
     */
    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun findNearestStation(lat: Double, lng: Double, stations: List<Station>): NearestStationResult? {
        if (stations.isEmpty()) return null
        var best: Station? = null
        var bestDist = Double.MAX_VALUE
        for (station in stations) {
            val d = haversineMeters(lat, lng, station.coords.lat, station.coords.lng)
            if (d < bestDist) {
                bestDist = d
                best = station
            }
        }
        val found = best ?: return null
        val walkMin = (bestDist / WALKING_SPEED_METERS_PER_MIN).roundToInt().coerceAtLeast(1)
        return NearestStationResult(
            station = found,
            distanceMeters = bestDist,
            walkingMinutes = walkMin
        )
    }

    fun isInsideGeofence(lat: Double, lng: Double, station: Station): Boolean {
        val dist = haversineMeters(lat, lng, station.coords.lat, station.coords.lng)
        return dist <= station.geofenceRadiusM
    }

    fun interpolateCoords(from: Coords, to: Coords, fraction: Float): Coords {
        val t = fraction.coerceIn(0f, 1f)
        return Coords(
            lat = from.lat + (to.lat - from.lat) * t,
            lng = from.lng + (to.lng - from.lng) * t
        )
    }

    fun formatDistance(meters: Double, isArabic: Boolean): String {
        return if (meters < 1000) {
            val m = meters.roundToInt()
            if (isArabic) "$m متر" else "$m m"
        } else {
            val km = String.format("%.1f", meters / 1000.0)
            if (isArabic) "$km كم" else "$km km"
        }
    }
}
