package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LiveTripState
import com.example.model.LocationUiState
import com.example.model.NearestStationResult
import com.example.model.Station
import com.example.model.StationBoardItem
import com.example.model.TrainServiceSpeed
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.LocationStatusFallbackBanner
import com.example.ui.components.TrainCardSkeletonList
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.EmeraldAccent
import com.example.utils.GeoUtils
import com.example.utils.TimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isArabic: Boolean,
    isOffline: Boolean,
    isRefreshing: Boolean,
    locationState: LocationUiState,
    nearestStation: NearestStationResult?,
    fallbackStation: Station?,
    nextTrains: List<StationBoardItem>,
    liveTrip: LiveTripState?,
    onRefresh: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenGpsSettings: () -> Unit,
    onSetAsDeparture: (String) -> Unit,
    onNextTrainFromMyLocation: () -> Unit,
    onPickStationManually: () -> Unit,
    onStopLiveTrip: () -> Unit,
    onSelectBoardTrain: (StationBoardItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeHomeStation = nearestStation?.station ?: fallbackStation

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Active Live Trip Card
            if (liveTrip != null) {
                item {
                    LiveTripTrackingCard(
                        liveTrip = liveTrip,
                        isArabic = isArabic,
                        onStop = onStopLiveTrip
                    )
                }
            }

            // 2. Nearest Station Hero Card
            item {
                NearestStationHeroCard(
                    isArabic = isArabic,
                    locationState = locationState,
                    nearest = nearestStation,
                    fallbackStation = fallbackStation,
                    onRefreshLocation = onRequestLocationPermission,
                    onSetAsDeparture = {
                        activeHomeStation?.let { onSetAsDeparture(it.id) }
                    },
                    onNextTrainFromLocation = onNextTrainFromMyLocation
                )
            }

            // 3. Location/Offline friendly fallback banners
            item {
                LocationStatusFallbackBanner(
                    locationState = locationState,
                    isOffline = isOffline,
                    isArabic = isArabic,
                    onRequestPermission = onRequestLocationPermission,
                    onOpenGpsSettings = onOpenGpsSettings,
                    onPickManually = onPickStationManually
                )
            }

            // 4. Section Header: Next Trains from Nearest/Current Station
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isArabic) {
                                "القطارات القادمة من ${activeHomeStation?.name ?: "محطتك"}"
                            } else {
                                "Next Trains from ${activeHomeStation?.nameEn ?: "Station"}"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (isArabic) "تحديث تلقائي كل دقيقة" else "Auto-updated every minute",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (isArabic) "تحديث" else "Refresh"
                        )
                    }
                }
            }

            if (locationState is LocationUiState.Loading && nextTrains.isEmpty()) {
                item { TrainCardSkeletonList(count = 3) }
            } else if (nextTrains.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        title = if (isArabic) "لا توجد قطارات متبقية الآن" else "No trains available right now",
                        subtitle = if (isArabic)
                            "انتهت رحلات اليوم أو لم يتم تحديد محطة. يمكنك استعراض جدول اليوم الكامل من صفحة البحث."
                        else
                            "Today's remaining trips have ended. Check the Search tab for full timetables.",
                        actionLabel = if (isArabic) "فتح البحث" else "Open Search",
                        onAction = onPickStationManually
                    )
                }
            } else {
                items(nextTrains, key = { "${it.trainId}_${it.stopTime}" }) { item ->
                    HomeStationTrainCard(
                        item = item,
                        isArabic = isArabic,
                        onClick = { onSelectBoardTrain(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NearestStationHeroCard(
    isArabic: Boolean,
    locationState: LocationUiState,
    nearest: NearestStationResult?,
    fallbackStation: Station?,
    onRefreshLocation: () -> Unit,
    onSetAsDeparture: () -> Unit,
    onNextTrainFromLocation: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(BrandBlue, BrandBlueLight)
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nearest_station_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NearMe,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Text(
                            text = when {
                                nearest != null && isArabic -> "أقرب محطة إليك"
                                nearest != null -> "Nearest Station"
                                isArabic -> "المحطة المختارة"
                                else -> "Selected Station"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    IconButton(
                        onClick = onRefreshLocation,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = if (isArabic) "تحديث موقعي" else "Refresh my location",
                            tint = Color.White
                        )
                    }
                }

                val stationName = nearest?.station?.localizedName(isArabic)
                    ?: fallbackStation?.localizedName(isArabic)
                    ?: if (isArabic) "أبو زعبل البلد" else "Abu Zaabal El-Balad"

                Text(
                    text = stationName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )

                AnimatedVisibility(visible = nearest != null) {
                    if (nearest != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = EmeraldAccent,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = GeoUtils.formatDistance(nearest.distanceMeters, isArabic),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsWalk,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isArabic) "مشي ~${nearest.walkingMinutes} دقيقة" else "~${nearest.walkingMinutes} min walk",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                if (locationState is LocationUiState.Loading) {
                    Text(
                        text = if (isArabic) "جاري تحديث موقعك عبر GPS..." else "Updating GPS fix...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                } else if (locationState is LocationUiState.Available && locationState.isApproximateOnly) {
                    Text(
                        text = if (isArabic) "تنبيه: الموقع التقريبي مفعل فقط — فعّل الموقع الدقيق لأفضل نتيجة" else "Approximate location only — enable Precise for best accuracy",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNextTrainFromLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = BrandBlue
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("next_train_location_btn")
                    ) {
                        Icon(Icons.Filled.Train, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "القطار القادم" else "Next Train",
                            maxLines = 1
                        )
                    }

                    FilledTonalButton(
                        onClick = onSetAsDeparture,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.2f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("set_departure_btn")
                    ) {
                        Text(
                            text = if (isArabic) "تعيين كقيام" else "Set Departure",
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTripTrackingCard(
    liveTrip: LiveTripState,
    isArabic: Boolean,
    onStop: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_trip_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Train,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (isArabic)
                            "رحلتك النشطة • قطار ${liveTrip.trip.trainId}"
                        else
                            "Active Trip • Train ${liveTrip.trip.trainId}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.StopCircle,
                        contentDescription = if (isArabic) "إيقاف التتبع" else "Stop tracking",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            LinearProgressIndicator(
                progress = { liveTrip.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isArabic) "المحطة الحالية" else "Current",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = liveTrip.currentStation.localizedName(isArabic),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isArabic) "التالية" else "Next",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = liveTrip.nextStation?.localizedName(isArabic) ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isArabic) "الوصول لـ ${liveTrip.destinationStation.name}" else "ETA ${liveTrip.destinationStation.nameEn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = if (isArabic) "${liveTrip.etaMinutes} دقيقة" else "${liveTrip.etaMinutes} min",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                val distLabel = liveTrip.distanceToDestinationMeters?.let {
                    GeoUtils.formatDistance(it, isArabic)
                }
                Text(
                    text = when {
                        liveTrip.arrivalAlertTriggered && isArabic -> "وصلت لنطاق محطة الوصول!"
                        liveTrip.arrivalAlertTriggered -> "Arriving at destination geofence!"
                        isArabic && distLabel != null -> "تنبيه الوصول مفعل (تبعد $distLabel عن المحطة)"
                        isArabic -> "تنبيه الوصول مفعل في الخلفية"
                        distLabel != null -> "Arrival alert active ($distLabel away)"
                        else -> "Arrival alert active"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun HomeStationTrainCard(
    item: StationBoardItem,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isArabic) "قطار ${item.trainId}" else "Train ${item.trainId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (item.serviceSpeed == TrainServiceSpeed.EXPRESS) {
                            if (isArabic) "سريع" else "Express"
                        } else {
                            if (isArabic) "عادي" else "Local"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (isArabic) "إلى ${item.destination.name}" else "To ${item.destination.nameEn}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = TimeUtils.formatTo12Hour(item.stopTime, isArabic),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = TimeUtils.formatCountdown(
                        minutesUntilDeparture = item.minutesUntil,
                        isLiveNow = false,
                        isPastToday = item.isPastToday,
                        isArabic = isArabic
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.minutesUntil in 0..5) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
