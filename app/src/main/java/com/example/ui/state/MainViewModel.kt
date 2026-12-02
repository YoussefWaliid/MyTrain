package com.example.ui.state

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.QitariApplication
import com.example.data.local.DelayReportEntity
import com.example.data.local.FavoriteRouteEntity
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.TripHistoryEntity
import com.example.data.metro.CairoMetroNetwork
import com.example.data.metro.MultimodalRoutePlanner
import com.example.data.repository.AppUpdateInfo
import com.example.data.repository.AppUpdateUiState
import com.example.location.ActiveServiceTripSnapshot
import com.example.location.TripTrackingService
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.DelayStatusTag
import com.example.model.EstimatedTrainPosition
import com.example.model.LiveTripState
import com.example.model.LocationUiState
import com.example.model.MultimodalJourneyOption
import com.example.model.NearestStationResult
import com.example.model.SpeedFilter
import com.example.model.Station
import com.example.model.StationBoardItem
import com.example.model.TextSizeScale
import com.example.model.TimePeriodFilter
import com.example.model.TimetableBundle
import com.example.model.TrainServiceSpeed
import com.example.model.TransitNodeCategory
import com.example.model.TripSearchResult
import com.example.model.UnifiedStationOption
import com.example.model.UserPreferences
import com.example.notifications.TrainAlarmScheduler
import com.example.utils.ArabicTextUtils
import com.example.utils.GeoUtils
import com.example.utils.TimeUtils
import com.example.widget.NextTrainsWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SearchCriteriaState(
    val startStationId: String = "abu_zaabal_balad",
    val endStationId: String = "shebeen_qanater",
    val upcomingOnly: Boolean = true,
    val periodFilter: TimePeriodFilter = TimePeriodFilter.ALL,
    val speedFilter: SpeedFilter = SpeedFilter.ALL,
    val stationSearchQuery: String = "",
    val selectedStationBoardId: String = "shebeen_qanater",
    val isRefreshing: Boolean = false,
    val customDepartureMinutes: Int? = null
)

data class TimetableUpdateUiState(
    val isUpdating: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as QitariApplication
    private val timetableRepo = app.timetableRepository
    private val prefsRepo = app.preferencesRepository
    private val userRepo = app.userDataRepository
    private val locationTracker = app.locationTracker
    private val appUpdateRepo = app.appUpdateRepository

    val appUpdateState: StateFlow<AppUpdateUiState> = appUpdateRepo.updateState

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val timetable: StateFlow<TimetableBundle> = timetableRepo.timetable
    val locationState: StateFlow<LocationUiState> = locationTracker.locationState
    val favorites: StateFlow<List<FavoriteRouteEntity>> = userRepo.favorites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val recentHistory: StateFlow<List<TripHistoryEntity>> = userRepo.recentHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val frequentTrips: StateFlow<List<TripHistoryEntity>> = userRepo.frequentTrips.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val activeAlarms: StateFlow<List<ScheduledAlarmEntity>> = userRepo.activeAlarms.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val recentDelayReports: StateFlow<List<DelayReportEntity>> =
        userRepo.observeRecentDelayReports().stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    val serviceTripSnapshot: StateFlow<ActiveServiceTripSnapshot?> = TripTrackingService.serviceSnapshot

    private val _nowMinutes = MutableStateFlow(TimeUtils.currentMinutesOfDay())
    val nowMinutes: StateFlow<Int> = _nowMinutes

    private val _searchCriteria = MutableStateFlow(SearchCriteriaState())
    val searchCriteria: StateFlow<SearchCriteriaState> = _searchCriteria

    private val _selectedTripForTimeline = MutableStateFlow<TripSearchResult?>(null)
    val selectedTripForTimeline: StateFlow<TripSearchResult?> = _selectedTripForTimeline

    private val _trackedTrip = MutableStateFlow<TripSearchResult?>(null)

    private val _timetableUpdateState = MutableStateFlow(TimetableUpdateUiState())
    val timetableUpdateState: StateFlow<TimetableUpdateUiState> = _timetableUpdateState

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage

    private val _requestedMapTab = MutableStateFlow<Int?>(null)
    val requestedMapTab: StateFlow<Int?> = _requestedMapTab

    private var userManuallySelectedStart = false
    private var autoSelectedWithReliableFix = false

    val unifiedStations: StateFlow<List<UnifiedStationOption>> = timetable.map { bundle ->
        val railOptions = bundle.stations.map { st ->
            UnifiedStationOption(
                id = st.id,
                nameAr = st.name,
                nameEn = st.nameEn,
                category = TransitNodeCategory.RAIL_STATION,
                subtitleAr = st.localizedType(true),
                subtitleEn = st.localizedType(false)
            )
        }
        val metroOptions = CairoMetroNetwork.allStations.map { m ->
            UnifiedStationOption(
                id = m.id,
                nameAr = m.nameAr,
                nameEn = m.nameEn,
                category = TransitNodeCategory.METRO_STATION,
                metroLines = m.lines,
                subtitleAr = m.transferNoteAr ?: m.lines.joinToString(" • ") { it.shortNameAr },
                subtitleEn = m.transferNoteEn ?: m.lines.joinToString(" • ") { it.shortNameEn }
            )
        }
        railOptions + metroOptions
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isMultimodalRoute: StateFlow<Boolean> = searchCriteria.map { criteria ->
        criteria.startStationId.startsWith("m_") || criteria.endStationId.startsWith("m_")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val nearestStation: StateFlow<NearestStationResult?> = combine(
        locationState,
        timetable
    ) { loc, bundle ->
        if (loc is LocationUiState.Available) {
            GeoUtils.findNearestStation(loc.lat, loc.lng, bundle.stations)
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val multimodalJourneys: StateFlow<List<MultimodalJourneyOption>> = combine(
        timetable,
        searchCriteria,
        recentDelayReports,
        nowMinutes
    ) { _, criteria, delays, now ->
        if (!criteria.startStationId.startsWith("m_") && !criteria.endStationId.startsWith("m_")) {
            emptyList()
        } else {
            val effectiveNow = criteria.customDepartureMinutes ?: now
            val effectiveUpcoming = if (criteria.customDepartureMinutes != null) true else criteria.upcomingOnly
            MultimodalRoutePlanner.planJourney(
                originId = criteria.startStationId,
                destinationId = criteria.endStationId,
                timetableRepo = timetableRepo,
                delayReports = delays,
                nowMinutes = effectiveNow,
                upcomingOnly = effectiveUpcoming
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<Pair<List<TripSearchResult>, Boolean>> = combine(
        timetable,
        searchCriteria,
        recentDelayReports,
        nowMinutes
    ) { _, criteria, delays, now ->
        if (criteria.startStationId.startsWith("m_") || criteria.endStationId.startsWith("m_")) {
            return@combine emptyList<TripSearchResult>() to false
        }
        val effectiveNow = criteria.customDepartureMinutes ?: now
        val effectiveUpcoming = if (criteria.customDepartureMinutes != null) true else criteria.upcomingOnly
        var fallbackShown = false
        var trips = timetableRepo.searchTrips(
            startStationId = criteria.startStationId,
            endStationId = criteria.endStationId,
            upcomingOnly = effectiveUpcoming,
            delayReports = delays,
            nowMinutes = effectiveNow
        )
        if (trips.isEmpty() && criteria.upcomingOnly) {
            val allDay = timetableRepo.searchTrips(
                startStationId = criteria.startStationId,
                endStationId = criteria.endStationId,
                upcomingOnly = false,
                delayReports = delays,
                nowMinutes = now
            )
            if (allDay.isNotEmpty()) {
                trips = allDay
                fallbackShown = true
            }
        }
        val filtered = trips.filter { trip ->
            val hour = trip.depTime.substringBefore(":").toIntOrNull() ?: 0
            val matchesPeriod = when (criteria.periodFilter) {
                TimePeriodFilter.ALL -> true
                TimePeriodFilter.MORNING -> hour < 12
                TimePeriodFilter.AFTERNOON -> hour in 12..16
                TimePeriodFilter.EVENING -> hour >= 17
            }
            val matchesSpeed = when (criteria.speedFilter) {
                SpeedFilter.ALL -> true
                SpeedFilter.EXPRESS -> trip.serviceSpeed == TrainServiceSpeed.EXPRESS
                SpeedFilter.LOCAL -> trip.serviceSpeed == TrainServiceSpeed.LOCAL
            }
            matchesPeriod && matchesSpeed
        }
        filtered to fallbackShown
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<TripSearchResult>() to false)

    val filteredStations: StateFlow<List<Station>> = combine(
        timetable,
        searchCriteria
    ) { bundle, criteria ->
        if (criteria.stationSearchQuery.isBlank()) {
            bundle.stations
        } else {
            bundle.stations.filter { st ->
                ArabicTextUtils.fuzzyMatchStation(criteria.stationSearchQuery, st.name, st.nameEn)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedStationBoard: StateFlow<List<StationBoardItem>> = combine(
        timetable,
        searchCriteria,
        recentDelayReports,
        nowMinutes
    ) { _, criteria, delays, now ->
        timetableRepo.getStationBoard(
            stationId = criteria.selectedStationBoardId,
            delayReports = delays,
            nowMinutes = now
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeNextTrains: StateFlow<List<StationBoardItem>> = combine(
        timetable,
        nearestStation,
        searchCriteria,
        recentDelayReports,
        nowMinutes
    ) { _, nearest, criteria, delays, now ->
        val homeStationId = nearest?.station?.id
            ?: criteria.startStationId.takeUnless { it.startsWith("m_") }
            ?: "abu_zaabal_balad"
        val board = timetableRepo.getStationBoard(homeStationId, delays, now)
        val upcoming = board.filter { !it.isPastToday }
        if (upcoming.isNotEmpty()) upcoming.take(6) else board.take(4)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val estimatedMapTrains: StateFlow<List<EstimatedTrainPosition>> = combine(
        timetable,
        nowMinutes
    ) { _, now ->
        timetableRepo.getEstimatedActiveTrainPositions(now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveTripState: StateFlow<LiveTripState?> = combine(
        _trackedTrip,
        locationState,
        serviceTripSnapshot,
        nowMinutes
    ) { trip, loc, svc, now ->
        if (trip == null) return@combine null
        val ordered = trip.stationOrder
        val locAvail = loc as? LocationUiState.Available
        val currentIdx = if (locAvail != null) {
            val near = GeoUtils.findNearestStation(locAvail.lat, locAvail.lng, ordered)
            ordered.indexOfFirst { it.id == near?.station?.id }.coerceIn(trip.startIndex, trip.endIndex)
        } else {
            // Estimate current station index from timetable when GPS is unavailable
            var est = trip.startIndex
            for (i in trip.startIndex..trip.endIndex) {
                val stMin = TimeUtils.parseMinutesOfDay(trip.fullTimes[i]) ?: continue
                if (now >= stMin) est = i
            }
            est
        }
        val currentStation = ordered[currentIdx]
        val nextStation = ordered.getOrNull((currentIdx + 1).coerceAtMost(trip.endIndex))
        val span = (trip.endIndex - trip.startIndex).coerceAtLeast(1)
        val progress = ((currentIdx - trip.startIndex).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val arrMin = TimeUtils.parseMinutesOfDay(trip.arrTime) ?: now
        val eta = svc?.etaMinutes ?: (arrMin - now).coerceAtLeast(0)
        val distToDest = svc?.distanceToDestinationMeters ?: locAvail?.let {
            GeoUtils.haversineMeters(
                it.lat,
                it.lng,
                trip.endStation.coords.lat,
                trip.endStation.coords.lng
            )
        }
        LiveTripState(
            trip = trip,
            currentStation = currentStation,
            nextStation = nextStation,
            destinationStation = trip.endStation,
            progressFraction = progress,
            etaMinutes = eta,
            distanceToDestinationMeters = distToDest,
            arrivalAlertEnabled = svc != null,
            arrivalAlertTriggered = svc?.arrivalAlertTriggered == true,
            isTrackingWithGps = locAvail != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        startMinuteAlignedTicker()
        observeNearestForAutoSelect()
        checkAppUpdatesOnLaunch()
    }

    private var hasAutoCheckedUpdates = false

    private fun checkAppUpdatesOnLaunch() {
        viewModelScope.launch {
            preferences.collect { prefs ->
                if (!hasAutoCheckedUpdates && appUpdateRepo.isRepoConfigured(prefs.githubRepoSlug)) {
                    hasAutoCheckedUpdates = true
                    appUpdateRepo.checkForUpdates(prefs.githubRepoSlug, silentIfUnconfigured = true)
                }
            }
        }
    }

    fun checkAppUpdates(repoSlug: String = preferences.value.githubRepoSlug, silent: Boolean = false) {
        viewModelScope.launch {
            if (repoSlug.isNotBlank()) {
                prefsRepo.setGithubRepoSlug(repoSlug)
            }
            appUpdateRepo.checkForUpdates(repoSlug, silentIfUnconfigured = silent)
        }
    }

    fun downloadAppUpdate(info: AppUpdateInfo) {
        viewModelScope.launch {
            appUpdateRepo.downloadUpdate(info)
        }
    }

    fun dismissUpdateBanner() {
        appUpdateRepo.dismissBanner()
    }

    fun canRequestPackageInstalls(): Boolean = appUpdateRepo.canRequestPackageInstalls()
    fun buildUnknownSourcesSettingsIntent() = appUpdateRepo.buildUnknownSourcesSettingsIntent()
    fun buildInstallApkIntent(file: java.io.File) = appUpdateRepo.buildInstallApkIntent(file)

    private fun startMinuteAlignedTicker() {
        viewModelScope.launch {
            while (isActive) {
                _nowMinutes.value = TimeUtils.currentMinutesOfDay()
                val msIntoMinute = System.currentTimeMillis() % 60_000L
                delay((60_000L - msIntoMinute).coerceAtLeast(1_000L))
            }
        }
    }

    private fun observeNearestForAutoSelect() {
        viewModelScope.launch {
            combine(nearestStation, locationState, preferences) { nearest, loc, prefs ->
                Triple(nearest, loc, prefs)
            }.collect { (nearest, loc, prefs) ->
                if (nearest != null) {
                    prefsRepo.setLastNearestStationId(nearest.station.id)
                    NextTrainsWidgetProvider.requestUpdateAll(app)

                    val locAvail = loc as? LocationUiState.Available
                    val isReliable = locAvail != null && !locAvail.isPoorAccuracy && !locAvail.isApproximateOnly
                    if (!userManuallySelectedStart && prefs.autoSelectNearestOnLaunch) {
                        if (!autoSelectedWithReliableFix || isReliable) {
                            if (isReliable) {
                                autoSelectedWithReliableFix = true
                            }
                            setStartStation(nearest.station.id, userInitiated = false)
                        }
                    }
                }
            }
        }
    }

    fun refreshLocation() {
        locationTracker.refreshOnce()
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            locationTracker.refreshOnce()
            locationTracker.startContinuousUpdates(15_000L)
        } else {
            locationTracker.markPermissionDenied()
        }
    }

    fun hasFineLocationPermission(): Boolean = locationTracker.hasFineLocationPermission()
    fun hasForegroundLocationPermission(): Boolean = locationTracker.hasForegroundLocationPermission()
    fun hasBackgroundLocationPermission(): Boolean = locationTracker.hasBackgroundLocationPermission()

    fun dismissLocationRationale() {
        viewModelScope.launch { prefsRepo.setLocationRationaleDismissed(true) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _searchCriteria.update { it.copy(isRefreshing = true) }
            _nowMinutes.value = TimeUtils.currentMinutesOfDay()
            if (locationTracker.hasForegroundLocationPermission()) {
                locationTracker.refreshOnce()
            }
            delay(450)
            _searchCriteria.update { it.copy(isRefreshing = false) }
        }
    }

    fun setStartStation(stationId: String, userInitiated: Boolean = true) {
        if (userInitiated) {
            userManuallySelectedStart = true
        }
        _searchCriteria.update { current ->
            val adjustedEnd = if (current.endStationId == stationId) {
                if (stationId.startsWith("m_")) {
                    "abu_zaabal_balad"
                } else {
                    val stations = timetable.value.stations
                    if (stationId == stations.lastOrNull()?.id) stations.first().id else stations.last().id
                }
            } else {
                current.endStationId
            }
            current.copy(startStationId = stationId, endStationId = adjustedEnd)
        }
        if (userInitiated) {
            recordCurrentRouteSearch()
        }
    }

    fun setEndStation(stationId: String) {
        val currentStart = _searchCriteria.value.startStationId
        if (stationId == currentStart) {
            showMessage(if (isArabic()) "لا يمكن اختيار نفس المحطة للقيام والوصول" else "Departure and arrival cannot be the same")
            return
        }
        _searchCriteria.update { it.copy(endStationId = stationId) }
        recordCurrentRouteSearch()
    }

    fun swapStations() {
        userManuallySelectedStart = true
        _searchCriteria.update {
            it.copy(startStationId = it.endStationId, endStationId = it.startStationId)
        }
        recordCurrentRouteSearch()
    }

    fun applyQuickRoute(startId: String, endId: String) {
        userManuallySelectedStart = true
        _searchCriteria.update {
            it.copy(startStationId = startId, endStationId = endId)
        }
        recordCurrentRouteSearch()
    }

    private fun recordCurrentRouteSearch() {
        val c = _searchCriteria.value
        if (c.startStationId != c.endStationId) {
            viewModelScope.launch {
                userRepo.recordTripSearch(c.startStationId, c.endStationId)
            }
        }
    }

    fun setUpcomingOnly(enabled: Boolean) {
        _searchCriteria.update { it.copy(upcomingOnly = enabled) }
    }

    fun setPeriodFilter(period: TimePeriodFilter) {
        _searchCriteria.update { it.copy(periodFilter = period) }
    }

    fun setSpeedFilter(speed: SpeedFilter) {
        _searchCriteria.update { it.copy(speedFilter = speed) }
    }

    fun setCustomDepartureMinutes(minutes: Int?) {
        _searchCriteria.update { it.copy(customDepartureMinutes = minutes) }
    }

    fun setStationSearchQuery(query: String) {
        _searchCriteria.update { it.copy(stationSearchQuery = query) }
    }

    fun selectStationBoard(stationId: String) {
        _searchCriteria.update { it.copy(selectedStationBoardId = stationId) }
    }

    fun requestOpenMetroMap() {
        _requestedMapTab.value = 0
    }

    fun consumeRequestedMapTab() {
        _requestedMapTab.value = null
    }

    fun openTimelineForTrip(trip: TripSearchResult) {
        _selectedTripForTimeline.value = trip
    }

    fun closeTimelineSheet() {
        _selectedTripForTimeline.value = null
    }

    fun startLiveTripTracking(context: Context, trip: TripSearchResult, withArrivalAlert: Boolean) {
        _trackedTrip.value = trip
        if (withArrivalAlert) {
            val leadMin = preferences.value.arrivalAlertMinutesBefore
            TripTrackingService.start(
                context = context,
                trainId = trip.trainId,
                direction = trip.direction,
                startStationId = trip.startStation.id,
                destStationId = trip.endStation.id,
                alertMinutesBefore = leadMin
            )
            showMessage(
                if (isArabic())
                    "تم تفعيل تتبع الرحلة وتنبيه الوصول قبل ${trip.endStation.name}"
                else
                    "Live tracking & arrival alert active for ${trip.endStation.nameEn}"
            )
        }
    }

    fun stopLiveTripTracking(context: Context) {
        TripTrackingService.stop(context)
        _trackedTrip.value = null
    }

    fun toggleFavoriteRoute(startId: String, endId: String) {
        viewModelScope.launch {
            val saved = favorites.value.any { it.startStationId == startId && it.endStationId == endId }
            val added = userRepo.toggleFavorite(startId, endId, saved)
            NextTrainsWidgetProvider.requestUpdateAll(app)
            showMessage(
                when {
                    saved -> if (isArabic()) "تمت الإزالة من المفضلة" else "Removed from favorites"
                    added -> if (isArabic()) "تم حفظ المسار في المفضلة" else "Saved to favorites"
                    else -> if (isArabic()) "الحد الأقصى 10 مسارات مفضلة" else "Maximum 10 favorite routes"
                }
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            userRepo.clearHistory()
            showMessage(if (isArabic()) "تم مسح سجل الرحلات" else "Trip history cleared")
        }
    }

    fun scheduleTrainAlarm(
        trainId: String,
        stationId: String,
        stationName: String,
        destinationId: String,
        departureTime24: String,
        leadMinutes: Int
    ) {
        viewModelScope.launch {
            val triggerMs = TimeUtils.computeNextTriggerEpochMillis(departureTime24, leadMinutes)
            val entity = ScheduledAlarmEntity(
                trainId = trainId,
                stationId = stationId,
                destinationId = destinationId,
                departureTime24 = departureTime24,
                leadMinutes = leadMinutes,
                triggerEpochMs = triggerMs
            )
            userRepo.saveAlarm(entity)
            val exactUsed = TrainAlarmScheduler.scheduleAlarm(app, entity, stationName)
            val msg = if (isArabic()) {
                if (exactUsed) "🔔 تم ضبط المنبه قبل المغادرة بـ $leadMinutes دقيقة"
                else "🔔 تم ضبط التنبيه (فعّل إذن المنبه الدقيق من الإعدادات لدقة أعلى في وضع السكون)"
            } else {
                if (exactUsed) "🔔 Alarm set for $leadMinutes min before departure"
                else "🔔 Reminder set (enable Exact Alarms in Settings for Doze precision)"
            }
            showMessage(msg)
        }
    }

    fun cancelTrainAlarm(trainId: String, stationId: String) {
        viewModelScope.launch {
            TrainAlarmScheduler.cancelAlarm(app, trainId, stationId)
            userRepo.removeAlarm(trainId, stationId)
            showMessage(if (isArabic()) "تم إلغاء المنبه" else "Alarm cancelled")
        }
    }

    fun submitDelayReport(
        trainId: String,
        stationId: String,
        statusTag: DelayStatusTag,
        delayMinutes: Int,
        note: String
    ) {
        viewModelScope.launch {
            userRepo.submitDelayReport(trainId, stationId, statusTag, delayMinutes, note)
            showMessage(if (isArabic()) "شكراً! تم تسجيل البلاغ محلياً" else "Thanks! Status report saved locally")
        }
    }

    // Settings actions
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(lang) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setTextSizeScale(scale: TextSizeScale) = viewModelScope.launch { prefsRepo.setTextSizeScale(scale) }
    fun setAutoSelectNearest(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoSelectNearest(enabled) }
    fun setDefaultLeadMinutes(min: Int) = viewModelScope.launch { prefsRepo.setDefaultLeadMinutes(min) }
    fun setArrivalMinutesBefore(min: Int) = viewModelScope.launch { prefsRepo.setArrivalMinutesBefore(min) }
    fun setBackgroundArrivalAlert(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setBackgroundArrivalAlert(enabled)
    }

    fun importTimetableJson(rawJson: String) {
        viewModelScope.launch {
            _timetableUpdateState.value = TimetableUpdateUiState(isUpdating = true)
            val result = timetableRepo.importVersionedJson(rawJson)
            result.onSuccess { bundle ->
                NextTrainsWidgetProvider.requestUpdateAll(app)
                _timetableUpdateState.value = TimetableUpdateUiState(
                    statusMessage = if (isArabic()) "تم تحديث الجداول إلى الإصدار ${bundle.version}" else "Updated to timetable v${bundle.version}"
                )
            }.onFailure { err ->
                _timetableUpdateState.value = TimetableUpdateUiState(
                    isError = true,
                    statusMessage = if (isArabic()) "صيغة JSON غير صالحة: ${err.message}" else "Invalid JSON: ${err.message}"
                )
            }
        }
    }

    fun fetchTimetableFromUrl(url: String) {
        viewModelScope.launch {
            prefsRepo.setCustomTimetableUrl(url)
            _timetableUpdateState.value = TimetableUpdateUiState(isUpdating = true)
            val result = timetableRepo.fetchUpdateFromUrl(url)
            result.onSuccess { bundle ->
                NextTrainsWidgetProvider.requestUpdateAll(app)
                _timetableUpdateState.value = TimetableUpdateUiState(
                    statusMessage = if (isArabic()) "تم تنزيل وتحديث الإصدار ${bundle.version}" else "Downloaded v${bundle.version}"
                )
            }.onFailure { err ->
                _timetableUpdateState.value = TimetableUpdateUiState(
                    isError = true,
                    statusMessage = if (isArabic()) "تعذر التحديث (وضع أوفلاين متاح): ${err.message}" else "Update failed (offline mode active): ${err.message}"
                )
            }
        }
    }

    fun resetTimetableToBundled() {
        viewModelScope.launch {
            val bundle = timetableRepo.resetToBundledTimetable()
            NextTrainsWidgetProvider.requestUpdateAll(app)
            _timetableUpdateState.value = TimetableUpdateUiState(
                statusMessage = if (isArabic()) "تمت استعادة الجدول المدمج ${bundle.version}" else "Restored bundled v${bundle.version}"
            )
        }
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun showMessage(msg: String) {
        _uiMessage.value = msg
    }

    private fun isArabic(): Boolean = preferences.value.language == AppLanguage.AR

    override fun onCleared() {
        locationTracker.stopContinuousUpdates()
        super.onCleared()
    }
}
