package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.metro.CairoMetroNetwork
import com.example.model.MetroLine
import com.example.model.MetroStation
import com.example.model.NearestStationResult
import com.example.model.TransitNodeCategory
import com.example.model.UnifiedStationOption
import com.example.utils.ArabicTextUtils
import com.example.utils.TimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedStationPickerSheet(
    isSelectingStart: Boolean,
    isArabic: Boolean,
    unifiedStations: List<UnifiedStationOption>,
    nearestStation: NearestStationResult?,
    onSelectStation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var modalQuery by remember { mutableStateOf("") }
    // 0=All, 1=Rail, 2=L1, 3=L2, 4=L3
    var categoryFilter by remember { mutableIntStateOf(0) }

    val filteredOptions = remember(modalQuery, categoryFilter, unifiedStations) {
        unifiedStations.filter { opt ->
            val matchesCat = when (categoryFilter) {
                1 -> opt.category == TransitNodeCategory.RAIL_STATION
                2 -> MetroLine.LINE_1 in opt.metroLines
                3 -> MetroLine.LINE_2 in opt.metroLines
                4 -> MetroLine.LINE_3 in opt.metroLines
                else -> true
            }
            val matchesQuery = modalQuery.isBlank() ||
                ArabicTextUtils.fuzzyMatchStation(modalQuery, opt.nameAr, opt.nameEn)
            matchesCat && matchesQuery
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isSelectingStart) {
                    if (isArabic) "اختر محطة القيام (قطار أو مترو)" else "Select Departure (Train or Metro)"
                } else {
                    if (isArabic) "اختر محطة الوصول (قطار أو مترو)" else "Select Destination (Train or Metro)"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = modalQuery,
                onValueChange = { modalQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text(if (isArabic) "ابحث عن أي محطة قطار أو مترو..." else "Search train or metro station...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_picker_search")
            )

            // Network filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    0 to (if (isArabic) "الكل" else "All"),
                    1 to (if (isArabic) "القطار" else "Train"),
                    2 to (if (isArabic) "مترو خط 1" else "Metro L1"),
                    3 to (if (isArabic) "مترو خط 2" else "Metro L2"),
                    4 to (if (isArabic) "مترو خط 3" else "Metro L3")
                )
                tabs.forEach { (idx, label) ->
                    FilterChip(
                        selected = categoryFilter == idx,
                        onClick = { categoryFilter = idx },
                        label = { Text(label) }
                    )
                }
            }

            // Quick-Pick Chips for popular rail + metro hubs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (nearestStation != null) {
                    AssistChip(
                        onClick = {
                            onSelectStation(nearestStation.station.id)
                            onDismiss()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("📍 ${nearestStation.station.localizedName(isArabic)}") }
                    )
                }
                val popularHubIds = listOf(
                    "abu_zaabal_balad",
                    "july_23",
                    "shebeen_qanater",
                    "m_dokki",
                    "m_sadat",
                    "m_shohadaa",
                    "m_attaba",
                    "m_cairo_univ",
                    "m_adly_mansour",
                    "m_helwan"
                )
                popularHubIds.forEach { id ->
                    val opt = unifiedStations.firstOrNull { it.id == id }
                    if (opt != null && opt.id != nearestStation?.station?.id) {
                        AssistChip(
                            onClick = {
                                onSelectStation(opt.id)
                                onDismiss()
                            },
                            label = { Text(opt.localizedName(isArabic)) }
                        )
                    }
                }
            }

            LazyColumn(modifier = Modifier.height(320.dp)) {
                items(filteredOptions, key = { it.id }) { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectStation(opt.id)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val iconTint = if (opt.category == TransitNodeCategory.RAIL_STATION) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                opt.metroLines.firstOrNull()?.composeColor ?: MaterialTheme.colorScheme.secondary
                            }
                            Icon(
                                imageVector = if (opt.category == TransitNodeCategory.RAIL_STATION) {
                                    Icons.Filled.Train
                                } else {
                                    Icons.Filled.DirectionsSubway
                                },
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            Column {
                                Text(
                                    text = opt.localizedName(isArabic),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = if (isArabic) opt.subtitleAr else opt.subtitleEn
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (opt.metroLines.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                opt.metroLines.forEach { line ->
                                    Surface(
                                        color = line.composeColor,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) line.shortNameAr else line.shortNameEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "قطار" else "Rail",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetroLinesDirectorySection(
    isArabic: Boolean,
    searchQuery: String,
    selectedLine: MetroLine,
    onSelectLine: (MetroLine) -> Unit,
    onPickAsStart: (String) -> Unit,
    onPickAsEnd: (String) -> Unit,
    onOpenOfficialMetroMap: () -> Unit
) {
    val lineStations = remember(selectedLine, searchQuery) {
        CairoMetroNetwork.getStationsForLine(selectedLine).filter { st ->
            searchQuery.isBlank() || ArabicTextUtils.fuzzyMatchStation(searchQuery, st.nameAr, st.nameEn)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Line Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetroLine.entries.forEach { line ->
                val count = CairoMetroNetwork.getStationsForLine(line).size
                FilterChip(
                    selected = selectedLine == line,
                    onClick = { onSelectLine(line) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(line.composeColor, CircleShape)
                        )
                    },
                    label = {
                        Text(
                            if (isArabic) "${line.shortNameAr} ($count)" else "${line.shortNameEn} ($count)"
                        )
                    }
                )
            }
        }

        // Line Overview + Fares + Offline Map CTA Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, selectedLine.composeColor.copy(alpha = 0.45f)),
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
                            text = if (isArabic) selectedLine.nameAr else selectedLine.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = selectedLine.composeColor
                        )
                        Text(
                            text = if (isArabic) selectedLine.terminalDescAr else selectedLine.terminalDescEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenOfficialMetroMap,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "الخريطة الرسمية" else "HD Map")
                    }
                }

                Text(
                    text = if (isArabic) {
                        "مواعيد التشغيل: 5:15 ص – 12:00 ص • الأسعار الرسمية: 8 ج.م (حتى 9 محطات) • 10 ج.م (16 محطة) • 15 ج.م (23 محطة) • 20 ج.م (أكثر من 23)"
                    } else {
                        "Hours: 5:15 AM – 12:00 AM • Fares: 8 EGP (≤9) • 10 EGP (≤16) • 15 EGP (≤23) • 20 EGP (>23 stops)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Stations List
        lineStations.forEachIndexed { idx, st ->
            MetroDirectoryStationRow(
                index = idx + 1,
                station = st,
                lineColor = selectedLine.composeColor,
                isArabic = isArabic,
                onPickAsStart = { onPickAsStart(st.id) },
                onPickAsEnd = { onPickAsEnd(st.id) }
            )
        }
    }
}

@Composable
private fun MetroDirectoryStationRow(
    index: Int,
    station: MetroStation,
    lineColor: Color,
    isArabic: Boolean,
    onPickAsStart: () -> Unit,
    onPickAsEnd: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = lineColor.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = index.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = lineColor
                        )
                    }
                }
                Column {
                    Text(
                        text = station.localizedName(isArabic),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val note = if (isArabic) station.transferNoteAr else station.transferNoteEn
                    if (!note.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPickAsStart)
                ) {
                    Text(
                        text = if (isArabic) "من" else "From",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPickAsEnd)
                ) {
                    Text(
                        text = if (isArabic) "إلى" else "To",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartureTimePickerDialog(
    isArabic: Boolean,
    initialMinutes: Int,
    onConfirmMinutes: (Int) -> Unit,
    onResetNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isArabic) "اختيار وقت التحرك" else "Select Departure Time")
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmMinutes(state.hour * 60 + state.minute)
                }
            ) {
                Text(if (isArabic) "احسب الوقت" else "Calculate")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onResetNow) {
                    Text(if (isArabic) "الآن (${TimeUtils.formatTo12Hour(TimeUtils.currentTime24String(), isArabic)})" else "Now")
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        }
    )
}
