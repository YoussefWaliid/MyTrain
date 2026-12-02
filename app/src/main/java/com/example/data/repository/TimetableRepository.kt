package com.example.data.repository

import android.content.Context
import com.example.data.local.DelayReportEntity
import com.example.model.EstimatedTrainPosition
import com.example.model.Station
import com.example.model.StationBoardItem
import com.example.model.TimetableBundle
import com.example.model.TrainDirection
import com.example.model.TrainSchedule
import com.example.model.TrainServiceSpeed
import com.example.model.TripSearchResult
import com.example.utils.ArabicTextUtils
import com.example.utils.GeoUtils
import com.example.utils.TimeUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class TimetableRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(TimetableBundle::class.java)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val overrideFile: File
        get() = File(context.filesDir, "timetable_override.json")

    private val _timetable = MutableStateFlow(loadInitialTimetable())
    val timetable: StateFlow<TimetableBundle> = _timetable.asStateFlow()

    private fun loadInitialTimetable(): TimetableBundle {
        val bundledJson = context.assets.open("timetable_v1.json").bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val bundled = parseAndSanitize(bundledJson)

        if (overrideFile.exists()) {
            val overrideBundle = runCatching {
                val raw = overrideFile.readText(Charsets.UTF_8)
                parseAndSanitize(raw)
            }.getOrNull()

            if (overrideBundle != null &&
                AppUpdateRepository.compareVersions(overrideBundle.version, bundled.version) >= 0
            ) {
                return overrideBundle
            } else {
                // Bundled timetable is newer (e.g. fixed station coordinates) — clear stale override
                runCatching { overrideFile.delete() }
            }
        }
        return bundled
    }

    /**
     * Parses versioned timetable JSON, validates station/train integrity, and sanitizes text fields.
     */
    private fun parseAndSanitize(json: String): TimetableBundle {
        val parsed = adapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid timetable JSON structure")
        require(parsed.stations.size >= 2) { "Timetable must contain at least 2 stations" }
        require(parsed.trains.isNotEmpty()) { "Timetable must contain at least 1 train" }

        val cleanStations = parsed.stations.map { st ->
            st.copy(
                id = ArabicTextUtils.sanitizeExternalText(st.id),
                name = ArabicTextUtils.sanitizeExternalText(st.name),
                nameEn = ArabicTextUtils.sanitizeExternalText(st.nameEn),
                type = ArabicTextUtils.sanitizeExternalText(st.type),
                typeEn = ArabicTextUtils.sanitizeExternalText(st.typeEn),
                descAr = ArabicTextUtils.sanitizeExternalText(st.descAr),
                descEn = ArabicTextUtils.sanitizeExternalText(st.descEn),
                facilitiesAr = st.facilitiesAr.map { ArabicTextUtils.sanitizeExternalText(it) },
                facilitiesEn = st.facilitiesEn.map { ArabicTextUtils.sanitizeExternalText(it) }
            )
        }
        val cleanTrains = parsed.trains.filter { it.times.size == cleanStations.size }.map { tr ->
            tr.copy(
                id = ArabicTextUtils.sanitizeExternalText(tr.id),
                direction = ArabicTextUtils.sanitizeExternalText(tr.direction),
                times = tr.times.map { ArabicTextUtils.sanitizeExternalText(it) },
                serviceType = tr.serviceType?.let { ArabicTextUtils.sanitizeExternalText(it) }
            )
        }
        require(cleanTrains.isNotEmpty()) { "No valid trains matching station count" }

        return parsed.copy(
            version = ArabicTextUtils.sanitizeExternalText(parsed.version),
            updatedAt = ArabicTextUtils.sanitizeExternalText(parsed.updatedAt),
            lineNameAr = ArabicTextUtils.sanitizeExternalText(parsed.lineNameAr),
            lineNameEn = ArabicTextUtils.sanitizeExternalText(parsed.lineNameEn),
            stations = cleanStations,
            trains = cleanTrains
        )
    }

    suspend fun importVersionedJson(rawJson: String): Result<TimetableBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val validated = parseAndSanitize(rawJson)
            overrideFile.writeText(rawJson, Charsets.UTF_8)
            _timetable.value = validated
            validated
        }
    }

    suspend fun fetchUpdateFromUrl(url: String): Result<TimetableBundle> = withContext(Dispatchers.IO) {
        runCatching {
            require(url.startsWith("https://")) { "URL must use HTTPS" }
            val request = Request.Builder().url(url).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body?.string() ?: error("Empty response")
                val validated = parseAndSanitize(body)
                overrideFile.writeText(body, Charsets.UTF_8)
                _timetable.value = validated
                validated
            }
        }
    }

    suspend fun resetToBundledTimetable(): TimetableBundle = withContext(Dispatchers.IO) {
        if (overrideFile.exists()) overrideFile.delete()
        val bundled = loadInitialTimetable()
        _timetable.value = bundled
        bundled
    }

    fun getStationsOrder(direction: TrainDirection, stations: List<Station> = _timetable.value.stations): List<Station> {
        return when (direction) {
            TrainDirection.TO_SHEBEEN -> stations
            TrainDirection.TO_JULY -> stations.reversed()
        }
    }

    fun searchTrips(
        startStationId: String,
        endStationId: String,
        upcomingOnly: Boolean,
        delayReports: List<DelayReportEntity> = emptyList(),
        nowMinutes: Int = TimeUtils.currentMinutesOfDay()
    ): List<TripSearchResult> {
        val bundle = _timetable.value
        val startStation = bundle.stations.firstOrNull { it.id == startStationId } ?: return emptyList()
        val endStation = bundle.stations.firstOrNull { it.id == endStationId } ?: return emptyList()
        if (startStation.id == endStation.id) return emptyList()

        val delayMap = delayReports.groupBy { it.trainId }
            .mapValues { (_, list) -> list.maxByOrNull { it.reportedAt }?.delayMinutes }

        val results = mutableListOf<TripSearchResult>()
        for (train in bundle.trains) {
            val dir = TrainDirection.fromId(train.direction)
            val orderedStations = getStationsOrder(dir, bundle.stations)
            val startIdx = orderedStations.indexOfFirst { it.id == startStationId }
            val endIdx = orderedStations.indexOfFirst { it.id == endStationId }
            if (startIdx == -1 || endIdx == -1 || startIdx >= endIdx) continue

            val depTime = train.times.getOrNull(startIdx) ?: continue
            val arrTime = train.times.getOrNull(endIdx) ?: continue
            val depMin = TimeUtils.parseMinutesOfDay(depTime) ?: continue
            val arrMin = TimeUtils.parseMinutesOfDay(arrTime) ?: continue

            val isPast = depMin < nowMinutes
            val isLive = nowMinutes in depMin..arrMin
            if (upcomingOnly && isPast && !isLive) continue

            val stopCount = endIdx - startIdx
            val durationMin = TimeUtils.calculateDurationMinutes(depTime, arrTime)
            val fullLineDuration = TimeUtils.calculateDurationMinutes(
                train.times.first(),
                train.times.last()
            )
            val serviceSpeed = resolveServiceSpeed(train, fullLineDuration)

            results += TripSearchResult(
                trainId = train.id,
                direction = dir,
                startStation = startStation,
                endStation = endStation,
                depTime = depTime,
                arrTime = arrTime,
                durationMinutes = durationMin,
                stopCount = stopCount,
                fareEgp = calculateTicketFare(stopCount),
                serviceSpeed = serviceSpeed,
                isLiveNow = isLive,
                isPastToday = isPast,
                minutesUntilDeparture = depMin - nowMinutes,
                stationOrder = orderedStations,
                fullTimes = train.times,
                startIndex = startIdx,
                endIndex = endIdx,
                activeDelayMinutes = delayMap[train.id]
            )
        }
        return results.sortedBy { TimeUtils.parseMinutesOfDay(it.depTime) ?: Int.MAX_VALUE }
    }

    fun getStationBoard(
        stationId: String,
        delayReports: List<DelayReportEntity> = emptyList(),
        nowMinutes: Int = TimeUtils.currentMinutesOfDay()
    ): List<StationBoardItem> {
        val bundle = _timetable.value
        val delayMap = delayReports.groupBy { it.trainId }
            .mapValues { (_, list) -> list.maxByOrNull { it.reportedAt }?.delayMinutes }

        val items = mutableListOf<StationBoardItem>()
        for (train in bundle.trains) {
            val dir = TrainDirection.fromId(train.direction)
            val orderedStations = getStationsOrder(dir, bundle.stations)
            val idx = orderedStations.indexOfFirst { it.id == stationId }
            if (idx == -1) continue

            val stopTime = train.times.getOrNull(idx) ?: continue
            val stopMin = TimeUtils.parseMinutesOfDay(stopTime) ?: continue
            val fullLineDuration = TimeUtils.calculateDurationMinutes(
                train.times.first(),
                train.times.last()
            )
            items += StationBoardItem(
                trainId = train.id,
                direction = dir,
                stopTime = stopTime,
                destination = orderedStations.last(),
                isLastStop = idx == orderedStations.lastIndex,
                isPastToday = stopMin < nowMinutes,
                minutesUntil = stopMin - nowMinutes,
                fullTimes = train.times,
                stationOrder = orderedStations,
                stopIndex = idx,
                serviceSpeed = resolveServiceSpeed(train, fullLineDuration),
                activeDelayMinutes = delayMap[train.id]
            )
        }
        return items.sortedBy { TimeUtils.parseMinutesOfDay(it.stopTime) ?: Int.MAX_VALUE }
    }

    /**
     * Estimates positions for currently running trains (and the next upcoming train) along station coordinates.
     */
    fun getEstimatedActiveTrainPositions(
        nowMinutes: Int = TimeUtils.currentMinutesOfDay()
    ): List<EstimatedTrainPosition> {
        val bundle = _timetable.value
        val positions = mutableListOf<EstimatedTrainPosition>()

        for (train in bundle.trains) {
            val dir = TrainDirection.fromId(train.direction)
            val orderedStations = getStationsOrder(dir, bundle.stations)
            val firstMin = TimeUtils.parseMinutesOfDay(train.times.first()) ?: continue
            val lastMin = TimeUtils.parseMinutesOfDay(train.times.last()) ?: continue

            if (nowMinutes in firstMin..lastMin) {
                var currentIdx = 0
                for (i in 0 until train.times.lastIndex) {
                    val t1 = TimeUtils.parseMinutesOfDay(train.times[i]) ?: continue
                    val t2 = TimeUtils.parseMinutesOfDay(train.times[i + 1]) ?: continue
                    if (nowMinutes in t1..t2) {
                        currentIdx = i
                        val segSpan = (t2 - t1).coerceAtLeast(1)
                        val fraction = (nowMinutes - t1).toFloat() / segSpan.toFloat()
                        val fromSt = orderedStations[i]
                        val toSt = orderedStations[i + 1]
                        positions += EstimatedTrainPosition(
                            trainId = train.id,
                            direction = dir,
                            coords = GeoUtils.interpolateCoords(fromSt.coords, toSt.coords, fraction),
                            currentStation = fromSt,
                            nextStation = toSt,
                            progressFraction = (i + fraction) / (orderedStations.size - 1).toFloat(),
                            isRunning = true,
                            minutesToNextStation = (t2 - nowMinutes).coerceAtLeast(0)
                        )
                        break
                    }
                }
            }
        }

        // If no train is currently moving, show the next scheduled train at its origin station
        if (positions.isEmpty()) {
            val nextTrain = bundle.trains
                .mapNotNull { tr ->
                    val dep = TimeUtils.parseMinutesOfDay(tr.times.first()) ?: return@mapNotNull null
                    if (dep >= nowMinutes) tr to dep else null
                }
                .minByOrNull { it.second }?.first ?: bundle.trains.firstOrNull()

            if (nextTrain != null) {
                val dir = TrainDirection.fromId(nextTrain.direction)
                val ordered = getStationsOrder(dir, bundle.stations)
                val depMin = TimeUtils.parseMinutesOfDay(nextTrain.times.first()) ?: nowMinutes
                positions += EstimatedTrainPosition(
                    trainId = nextTrain.id,
                    direction = dir,
                    coords = ordered.first().coords,
                    currentStation = ordered.first(),
                    nextStation = ordered.getOrNull(1),
                    progressFraction = 0f,
                    isRunning = false,
                    minutesToNextStation = (depMin - nowMinutes).coerceAtLeast(0)
                )
            }
        }
        return positions
    }

    private fun resolveServiceSpeed(train: TrainSchedule, fullLineMinutes: Int): TrainServiceSpeed {
        return when (train.serviceType?.lowercase()) {
            "express" -> TrainServiceSpeed.EXPRESS
            "local", "slow" -> TrainServiceSpeed.LOCAL
            else -> if (fullLineMinutes <= 75) TrainServiceSpeed.EXPRESS else TrainServiceSpeed.LOCAL
        }
    }

    private fun calculateTicketFare(stopCount: Int): Int {
        return when {
            stopCount <= 5 -> 5
            stopCount <= 9 -> 7
            else -> 10
        }
    }
}
