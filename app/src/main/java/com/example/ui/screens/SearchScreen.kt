package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.TripHistoryEntity
import com.example.model.MetroLine
import com.example.model.MultimodalJourneyOption
import com.example.model.NearestStationResult
import com.example.model.SpeedFilter
import com.example.model.Station
import com.example.model.StationBoardItem
import com.example.model.TimePeriodFilter
import com.example.model.TripSearchResult
import com.example.model.UnifiedStationOption
import com.example.ui.components.DepartureTimePickerDialog
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.MetroLinesDirectorySection
import com.example.ui.components.MultimodalJourneyCard
import com.example.ui.components.TrainCard
import com.example.ui.components.UnifiedStationPickerSheet
import com.example.ui.state.SearchCriteriaState
import com.example.utils.TimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    isArabic: Boolean,
    stations: List<Station>,
    unifiedStations: List<UnifiedStationOption>,
    filteredStations: List<Station>,
    criteria: SearchCriteriaState,
    isMultimodalRoute: Boolean,
    searchResults: List<TripSearchResult>,
    multimodalJourneys: List<MultimodalJourneyOption>,
    showPastFallbackBanner: Boolean,
    stationBoardItems: List<StationBoardItem>,
    frequentTrips: List<TripHistoryEntity>,
    activeAlarms: List<ScheduledAlarmEntity>,
    isFavoriteRoute: Boolean,
    trackedTrainId: String?,
    nowMinutes: Int,
    nearestStation: NearestStationResult? = null,
    onSelectStart: (String) -> Unit,
    onSelectEnd: (String) -> Unit,
    onSwapStations: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUpcomingOnlyChange: (Boolean) -> Unit,
    onPeriodFilterChange: (TimePeriodFilter) -> Unit,
    onSpeedFilterChange: (SpeedFilter) -> Unit,
    onCustomDepartureMinutesChange: (Int?) -> Unit,
    onStationQueryChange: (String) -> Unit,
    onSelectStationBoard: (String) -> Unit,
    onApplyQuickRoute: (String, String) -> Unit,
    onOpenTimeline: (TripSearchResult) -> Unit,
    onOpenAlarmDialog: (TripSearchResult) -> Unit,
    onShareTrip: (TripSearchResult) -> Unit,
    onShareMultimodalJourney: (MultimodalJourneyOption) -> Unit,
    onOpenDelayDialog: (TripSearchResult) -> Unit,
    onTrackTrip: (TripSearchResult) -> Unit,
    onOpenOfficialMetroMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Trip Search, 1 = Stations & Metro
    var boardNetworkTab by remember { mutableIntStateOf(0) } // 0 = Rail Stations, 1 = Metro Lines
    var selectedMetroLine by remember { mutableStateOf(MetroLine.LINE_1) }
    var pickerForStart by remember { mutableStateOf<Boolean?>(null) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val startOption = unifiedStations.firstOrNull { it.id == criteria.startStationId }
    val endOption = unifiedStations.firstOrNull { it.id == criteria.endStationId }
    val activeBoardStation = stations.firstOrNull { it.id == criteria.selectedStationBoardId }

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-mode switcher: Trip Search vs Stations & Metro Lines
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = modeTab == 0,
                onClick = { modeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("tab_trip_planner")
            ) {
                Text(if (isArabic) "بحث الرحلات" else "Trip Search")
            }
            SegmentedButton(
                selected = modeTab == 1,
                onClick = { modeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("tab_station_board")
            ) {
                Text(if (isArabic) "المحطات والمترو" else "Stations & Metro")
            }
        }

        if (modeTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Unified Route Planner Card (Train + Metro)
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "احسب رحلتك (قطار + مترو)" else "Plan Trip (Train + Metro)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (nearestStation != null && criteria.startStationId != nearestStation.station.id) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable { onSelectStart(nearestStation.station.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (isArabic) "موقعي: ${nearestStation.station.localizedName(true)}"
                                                    else nearestStation.station.nameEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("toggle_favorite_route_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isFavoriteRoute) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = if (isArabic) "حفظ المسار" else "Save route",
                                        tint = if (isFavoriteRoute) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StationSelectorBox(
                                        label = if (isArabic) "من (قطار أو مترو)" else "From",
                                        value = startOption?.localizedName(isArabic) ?: "—",
                                        metroLines = startOption?.metroLines.orEmpty(),
                                        dotColor = MaterialTheme.colorScheme.secondary,
                                        onClick = { pickerForStart = true },
                                        modifier = Modifier.testTag("start_station_selector")
                                    )
                                    StationSelectorBox(
                                        label = if (isArabic) "إلى (قطار أو مترو)" else "To",
                                        value = endOption?.localizedName(isArabic) ?: "—",
                                        metroLines = endOption?.metroLines.orEmpty(),
                                        dotColor = MaterialTheme.colorScheme.error,
                                        onClick = { pickerForStart = false },
                                        modifier = Modifier.testTag("end_station_selector")
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onSwapStations)
                                        .testTag("swap_stations_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapVert,
                                        contentDescription = if (isArabic) "تبديل المحطات" else "Swap stations",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick route presets & Frequent Trips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!(criteria.startStationId == "abu_zaabal_balad" && criteria.endStationId == "m_dokki")) {
                            AssistChip(
                                onClick = { onApplyQuickRoute("abu_zaabal_balad", "m_dokki") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.DirectionsSubway,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                label = {
                                    Text(if (isArabic) "أبو زعبل ← الدقي (قطار+مترو)" else "Abu Zaabal → Dokki")
                                }
                            )
                        }
                        AssistChip(
                            onClick = onOpenOfficialMetroMap,
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            label = {
                                Text(if (isArabic) "خريطة المترو (أوفلاين)" else "Offline Metro Map")
                            }
                        )
                        frequentTrips.forEach { freq ->
                            val sName = unifiedStations.firstOrNull { it.id == freq.startStationId }?.localizedName(isArabic)
                            val eName = unifiedStations.firstOrNull { it.id == freq.endStationId }?.localizedName(isArabic)
                            if (sName != null && eName != null) {
                                AssistChip(
                                    onClick = { onApplyQuickRoute(freq.startStationId, freq.endStationId) },
                                    label = { Text("$sName ⇆ $eName") }
                                )
                            }
                        }
                    }
                }

                // Filter Strip (Time picker + mode-specific filters)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val customMin = criteria.customDepartureMinutes
                        FilterChip(
                            selected = customMin != null,
                            onClick = { showTimePickerDialog = true },
                            leadingIcon = {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                val timeText = if (customMin != null) {
                                    TimeUtils.formatTo12Hour(
                                        String.format("%02d:%02d", customMin / 60, customMin % 60),
                                        isArabic
                                    )
                                } else {
                                    if (isArabic) "الآن" else "Now"
                                }
                                Text(if (isArabic) "وقت التحرك: $timeText" else "Depart: $timeText")
                            },
                            modifier = Modifier.testTag("custom_time_chip")
                        )

                        FilterChip(
                            selected = criteria.upcomingOnly,
                            onClick = { onUpcomingOnlyChange(!criteria.upcomingOnly) },
                            label = { Text(if (isArabic) "القادمة فقط" else "Upcoming") },
                            modifier = Modifier.testTag("upcoming_only_switch")
                        )

                        if (!isMultimodalRoute) {
                            FilterChip(
                                selected = criteria.speedFilter == SpeedFilter.EXPRESS,
                                onClick = {
                                    onSpeedFilterChange(
                                        if (criteria.speedFilter == SpeedFilter.EXPRESS) SpeedFilter.ALL
                                        else SpeedFilter.EXPRESS
                                    )
                                },
                                label = { Text(if (isArabic) "سريع فقط" else "Express") }
                            )

                            TimePeriodFilter.entries.forEach { period ->
                                val label = when (period) {
                                    TimePeriodFilter.ALL -> if (isArabic) "كل الأوقات" else "All"
                                    TimePeriodFilter.MORNING -> if (isArabic) "الصباح" else "Morning"
                                    TimePeriodFilter.AFTERNOON -> if (isArabic) "الظهيرة" else "Afternoon"
                                    TimePeriodFilter.EVENING -> if (isArabic) "المساء" else "Evening"
                                }
                                FilterChip(
                                    selected = criteria.periodFilter == period,
                                    onClick = { onPeriodFilterChange(period) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                if (isMultimodalRoute) {
                    if (multimodalJourneys.isEmpty()) {
                        item {
                            IllustratedEmptyState(
                                title = if (isArabic) "لا توجد رحلات متاحة" else "No matching route",
                                subtitle = if (isArabic)
                                    "جرّب تغيير وقت التحرك أو إلغاء خيار المواعيد القادمة فقط."
                                else
                                    "Try changing departure time or disabling upcoming-only filter."
                            )
                        }
                    } else {
                        items(multimodalJourneys.size, key = { multimodalJourneys[it].id }) { idx ->
                            val journey = multimodalJourneys[idx]
                            MultimodalJourneyCard(
                                journey = journey,
                                isArabic = isArabic,
                                isRecommended = idx == 0,
                                onShareClick = { onShareMultimodalJourney(journey) },
                                onOpenMetroMapClick = onOpenOfficialMetroMap
                            )
                        }
                    }
                } else {
                    if (showPastFallbackBanner) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = if (isArabic)
                                            "انتهت رحلات اليوم المتبقية — نعرض لك الجدول الكامل لتصفح المواعيد."
                                        else
                                            "No remaining departures today. Showing the full daily schedule.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (searchResults.isEmpty()) {
                        item {
                            IllustratedEmptyState(
                                title = if (isArabic) "لا توجد قطارات مطابقة" else "No matching trains",
                                subtitle = if (isArabic)
                                    "جرّب تغيير فلتر الفترة الزمنية أو إيقاف خيار المواعيد القادمة فقط."
                                else
                                    "Try changing time filters or disabling upcoming-only filter."
                            )
                        }
                    } else {
                        val firstUpcomingIdx = searchResults.indexOfFirst { !it.isPastToday }
                        items(searchResults.size, key = { idx ->
                            val t = searchResults[idx]
                            "${t.trainId}_${t.depTime}"
                        }) { idx ->
                            val trip = searchResults[idx]
                            val hasAlarm = activeAlarms.any {
                                it.trainId == trip.trainId && it.stationId == trip.startStation.id
                            }
                            TrainCard(
                                trip = trip,
                                isArabic = isArabic,
                                hasActiveAlarm = hasAlarm,
                                isTracked = trackedTrainId == trip.trainId,
                                isNextUpcoming = idx == firstUpcomingIdx,
                                onCardClick = { onOpenTimeline(trip) },
                                onAlarmClick = { onOpenAlarmDialog(trip) },
                                onShareClick = { onShareTrip(trip) },
                                onReportDelayClick = { onOpenDelayDialog(trip) },
                                onTrackTripClick = { onTrackTrip(trip) }
                            )
                        }
                    }
                }
            }
        } else {
            // Mode 1: Rail Stations Board + Cairo Metro Lines Directory
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = boardNetworkTab == 0,
                            onClick = { boardNetworkTab = 0 },
                            label = { Text(if (isArabic) "محطات القطار" else "Rail Stations") }
                        )
                        FilterChip(
                            selected = boardNetworkTab == 1,
                            onClick = { boardNetworkTab = 1 },
                            label = { Text(if (isArabic) "خطوط المترو (1–3)" else "Metro Lines (1–3)") }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = criteria.stationSearchQuery,
                        onValueChange = onStationQueryChange,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = {
                            Text(
                                if (isArabic) "ابحث عن محطة (بحث ذكي يتجاهل الهمزات والتشكيل)"
                                else "Fuzzy search station..."
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("station_fuzzy_search_input")
                    )
                }

                if (boardNetworkTab == 1) {
                    item {
                        MetroLinesDirectorySection(
                            isArabic = isArabic,
                            searchQuery = criteria.stationSearchQuery,
                            selectedLine = selectedMetroLine,
                            onSelectLine = { selectedMetroLine = it },
                            onPickAsStart = { id ->
                                onSelectStart(id)
                                modeTab = 0
                            },
                            onPickAsEnd = { id ->
                                onSelectEnd(id)
                                modeTab = 0
                            },
                            onOpenOfficialMetroMap = onOpenOfficialMetroMap
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredStations.forEach { st ->
                                FilterChip(
                                    selected = st.id == criteria.selectedStationBoardId,
                                    onClick = { onSelectStationBoard(st.id) },
                                    label = { Text(st.localizedName(isArabic)) }
                                )
                            }
                        }
                    }

                    if (activeBoardStation != null) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isArabic) "محطة ${activeBoardStation.name}" else activeBoardStation.nameEn,
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                            Text(
                                                text = activeBoardStation.localizedType(isArabic),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val uri = Uri.parse(
                                                    "geo:${activeBoardStation.coords.lat},${activeBoardStation.coords.lng}?q=${activeBoardStation.coords.lat},${activeBoardStation.coords.lng}(${activeBoardStation.name})"
                                                )
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isArabic) "خرائط" else "Maps")
                                        }
                                    }

                                    val desc = activeBoardStation.localizedDesc(isArabic)
                                    if (desc.isNotBlank()) {
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        activeBoardStation.localizedFacilities(isArabic).forEach { fac ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = fac,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(stationBoardItems, key = { "${it.trainId}_${it.stopTime}" }) { item ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isArabic) "قطار ${item.trainId} • إلى ${item.destination.name}"
                                            else "Train ${item.trainId} • To ${item.destination.nameEn}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (item.isLastStop) {
                                                if (isArabic) "نهاية الخط" else "Terminal"
                                            } else {
                                                if (isArabic) "يمر بالمحطة" else "Passes through"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = TimeUtils.formatTo12Hour(item.stopTime, isArabic),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = TimeUtils.formatCountdown(
                                                minutesUntilDeparture = item.minutesUntil,
                                                isLiveNow = false,
                                                isPastToday = item.isPastToday,
                                                isArabic = isArabic
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isPastToday) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickerForStart != null) {
        UnifiedStationPickerSheet(
            isSelectingStart = pickerForStart == true,
            isArabic = isArabic,
            unifiedStations = unifiedStations,
            nearestStation = nearestStation,
            onSelectStation = { id ->
                if (pickerForStart == true) onSelectStart(id) else onSelectEnd(id)
            },
            onDismiss = { pickerForStart = null }
        )
    }

    if (showTimePickerDialog) {
        DepartureTimePickerDialog(
            isArabic = isArabic,
            initialMinutes = criteria.customDepartureMinutes ?: nowMinutes,
            onConfirmMinutes = { mins ->
                onCustomDepartureMinutesChange(mins)
                showTimePickerDialog = false
            },
            onResetNow = {
                onCustomDepartureMinutesChange(null)
                showTimePickerDialog = false
            },
            onDismiss = { showTimePickerDialog = false }
        )
    }
}

@Composable
private fun StationSelectorBox(
    label: String,
    value: String,
    metroLines: List<MetroLine>,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = dotColor,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.size(10.dp)
                ) {}
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (metroLines.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    metroLines.forEach { line ->
                        Surface(
                            color = line.composeColor,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = line.shortNameAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
