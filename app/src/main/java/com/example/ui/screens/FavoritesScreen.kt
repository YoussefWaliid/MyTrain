package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.local.FavoriteRouteEntity
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.TripHistoryEntity
import com.example.data.metro.CairoMetroNetwork
import com.example.model.Station
import com.example.ui.components.IllustratedEmptyState
import com.example.utils.TimeUtils

private fun resolveAnyStationName(id: String, railStations: List<Station>, isArabic: Boolean): String {
    return railStations.firstOrNull { it.id == id }?.localizedName(isArabic)
        ?: CairoMetroNetwork.stationsMap[id]?.localizedName(isArabic)
        ?: id
}

@Composable
fun FavoritesScreen(
    isArabic: Boolean,
    stations: List<Station>,
    favorites: List<FavoriteRouteEntity>,
    frequentTrips: List<TripHistoryEntity>,
    recentHistory: List<TripHistoryEntity>,
    activeAlarms: List<ScheduledAlarmEntity>,
    onOpenRoute: (String, String) -> Unit,
    onRemoveFavorite: (String, String) -> Unit,
    onCancelAlarm: (String, String) -> Unit,
    onClearHistory: () -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Saved Favorite Routes
        item {
            SectionTitle(
                icon = Icons.Filled.Bookmark,
                title = if (isArabic) "المسارات المفضلة" else "Favorite Routes"
            )
        }

        if (favorites.isEmpty()) {
            item {
                IllustratedEmptyState(
                    title = if (isArabic) "لا توجد مسارات مفضلة بعد" else "No favorite routes yet",
                    subtitle = if (isArabic)
                        "احفظ مسارك اليومي من صفحة البحث للوصول السريع له ولعرضه في الودجت."
                    else
                        "Save your daily route from Search for quick access and home widget updates.",
                    actionLabel = if (isArabic) "ابحث عن رحلة" else "Search Trips",
                    onAction = onGoToSearch
                )
            }
        } else {
            items(favorites, key = { "fav_${it.startStationId}_${it.endStationId}" }) { fav ->
                val startName = resolveAnyStationName(fav.startStationId, stations, isArabic)
                val endName = resolveAnyStationName(fav.endStationId, stations, isArabic)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenRoute(fav.startStationId, fav.endStationId) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$startName ⇆ $endName",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isArabic) "اضغط لعرض المواعيد" else "Tap to view departures",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onRemoveFavorite(fav.startStationId, fav.endStationId) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = if (isArabic) "حذف من المفضلة" else "Remove favorite",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // 2. Active Train Alarms
        if (activeAlarms.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(
                    icon = Icons.Filled.Alarm,
                    title = if (isArabic) "المنبهات المفعلة" else "Active Alarms"
                )
            }
            items(activeAlarms, key = { "alarm_${it.id}" }) { alarm ->
                val stName = stations.firstOrNull { it.id == alarm.stationId }?.localizedName(isArabic) ?: alarm.stationId
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "قطار ${alarm.trainId} من $stName" else "Train ${alarm.trainId} from $stName",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isArabic)
                                    "القيام ${TimeUtils.formatTo12Hour(alarm.departureTime24, true)} • تنبيه قبل ${alarm.leadMinutes} د"
                                else
                                    "Departs ${TimeUtils.formatTo12Hour(alarm.departureTime24, false)} • ${alarm.leadMinutes}m lead",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onCancelAlarm(alarm.trainId, alarm.stationId) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = if (isArabic) "إلغاء المنبه" else "Cancel alarm",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // 3. Frequent Trips
        if (frequentTrips.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(
                    icon = Icons.Filled.Star,
                    title = if (isArabic) "الرحلات المتكررة" else "Frequent Trips"
                )
            }
            items(frequentTrips, key = { "freq_${it.id}" }) { item ->
                val sName = resolveAnyStationName(item.startStationId, stations, isArabic)
                val eName = resolveAnyStationName(item.endStationId, stations, isArabic)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenRoute(item.startStationId, item.endStationId) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$sName ⇆ $eName", style = MaterialTheme.typography.bodyLarge)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) "${item.searchCount} مرة" else "${item.searchCount}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Recent History
        if (recentHistory.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(
                        icon = Icons.Filled.History,
                        title = if (isArabic) "سجل البحث الأخير" else "Recent History"
                    )
                    TextButton(onClick = onClearHistory) {
                        Text(if (isArabic) "مسح الكل" else "Clear")
                    }
                }
            }
            items(recentHistory, key = { "hist_${it.id}" }) { item ->
                val sName = resolveAnyStationName(item.startStationId, stations, isArabic)
                val eName = resolveAnyStationName(item.endStationId, stations, isArabic)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenRoute(item.startStationId, item.endStationId) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$sName → $eName", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (isArabic) "فتح" else "Open",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text = title, style = MaterialTheme.typography.titleMedium)
    }
}
