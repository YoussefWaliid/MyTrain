package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Coords(
    val lat: Double,
    val lng: Double
)

@JsonClass(generateAdapter = true)
data class Station(
    val id: String,
    val name: String,
    val nameEn: String,
    val coords: Coords,
    val geofenceRadiusM: Int,
    val type: String = "فرعية",
    val typeEn: String = "Local",
    val descAr: String = "",
    val descEn: String = "",
    val facilitiesAr: List<String> = emptyList(),
    val facilitiesEn: List<String> = emptyList()
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) name else nameEn
    fun localizedType(isArabic: Boolean): String = if (isArabic) type else typeEn
    fun localizedDesc(isArabic: Boolean): String = if (isArabic) descAr else descEn
    fun localizedFacilities(isArabic: Boolean): List<String> = if (isArabic) facilitiesAr else facilitiesEn
}

@JsonClass(generateAdapter = true)
data class TrainSchedule(
    val id: String,
    val direction: String,
    val times: List<String>,
    val serviceType: String? = null
)

@JsonClass(generateAdapter = true)
data class TimetableBundle(
    val version: String,
    val updatedAt: String,
    val lineNameAr: String = "خط 23 يوليو - شبين القناطر",
    val lineNameEn: String = "23 July - Shebeen El-Qanater Line",
    val stations: List<Station>,
    val trains: List<TrainSchedule>
)

enum class TrainDirection(val id: String) {
    TO_SHEBEEN("to_shebeen"),
    TO_JULY("to_july");

    companion object {
        fun fromId(id: String): TrainDirection =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TO_SHEBEEN
    }
}

enum class TrainServiceSpeed {
    EXPRESS,
    LOCAL
}

enum class TimePeriodFilter {
    ALL,
    MORNING,
    AFTERNOON,
    EVENING
}

enum class SpeedFilter {
    ALL,
    EXPRESS,
    LOCAL
}

data class TripSearchResult(
    val trainId: String,
    val direction: TrainDirection,
    val startStation: Station,
    val endStation: Station,
    val depTime: String,
    val arrTime: String,
    val durationMinutes: Int,
    val stopCount: Int,
    val fareEgp: Int,
    val serviceSpeed: TrainServiceSpeed,
    val isLiveNow: Boolean,
    val isPastToday: Boolean,
    val minutesUntilDeparture: Int,
    val stationOrder: List<Station>,
    val fullTimes: List<String>,
    val startIndex: Int,
    val endIndex: Int,
    val activeDelayMinutes: Int? = null
)

data class StationBoardItem(
    val trainId: String,
    val direction: TrainDirection,
    val stopTime: String,
    val destination: Station,
    val isLastStop: Boolean,
    val isPastToday: Boolean,
    val minutesUntil: Int,
    val fullTimes: List<String>,
    val stationOrder: List<Station>,
    val stopIndex: Int,
    val serviceSpeed: TrainServiceSpeed,
    val activeDelayMinutes: Int? = null
)

data class EstimatedTrainPosition(
    val trainId: String,
    val direction: TrainDirection,
    val coords: Coords,
    val currentStation: Station,
    val nextStation: Station?,
    val progressFraction: Float,
    val isRunning: Boolean,
    val minutesToNextStation: Int
)

data class NearestStationResult(
    val station: Station,
    val distanceMeters: Double,
    val walkingMinutes: Int
)

data class LiveTripState(
    val trip: TripSearchResult,
    val currentStation: Station,
    val nextStation: Station?,
    val destinationStation: Station,
    val progressFraction: Float,
    val etaMinutes: Int,
    val distanceToDestinationMeters: Double?,
    val arrivalAlertEnabled: Boolean,
    val arrivalAlertTriggered: Boolean,
    val isTrackingWithGps: Boolean
)

enum class DelayStatusTag(val labelAr: String, val labelEn: String) {
    ON_TIME("في موعده", "On Time"),
    SLIGHT_DELAY("تأخير بسيط", "Slight Delay"),
    MAJOR_DELAY("تأخير ملحوظ", "Major Delay"),
    CROWDED("مزدحم", "Crowded"),
    CANCELLED("ملغى", "Cancelled")
}
