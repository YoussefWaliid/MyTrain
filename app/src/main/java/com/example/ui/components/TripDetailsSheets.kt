package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DelayStatusTag
import com.example.model.TripSearchResult
import com.example.utils.TimeUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainTimelineBottomSheet(
    trip: TripSearchResult,
    isArabic: Boolean,
    nowMinutes: Int,
    onDismiss: () -> Unit,
    onStartLiveTracking: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onSetAlarm: () -> Unit,
    onReportDelay: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isArabic) "مسار قطار رقم ${trip.trainId}" else "Train #${trip.trainId} Route",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${trip.stationOrder.first().localizedName(isArabic)} ⇆ ${trip.stationOrder.last().localizedName(isArabic)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (isArabic) "${trip.stationOrder.size} محطة" else "${trip.stationOrder.size} stations",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartLiveTracking,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "أنا على القطار (تتبع)" else "I'm On Board")
                }
                OutlinedButton(
                    onClick = onShareWhatsApp,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "مشاركة" else "Share")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSetAlarm,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "ضبط منبه" else "Set Alarm")
                }
                OutlinedButton(
                    onClick = onReportDelay,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "حالة القطار" else "Report Delay")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                itemsIndexed(trip.stationOrder) { idx, station ->
                    val time24 = trip.fullTimes.getOrNull(idx) ?: ""
                    val stMin = TimeUtils.parseMinutesOfDay(time24) ?: 0
                    val nextMin = trip.fullTimes.getOrNull(idx + 1)?.let { TimeUtils.parseMinutesOfDay(it) }
                    val isCurrent = trip.isLiveNow && nowMinutes >= stMin && (nextMin == null || nowMinutes < nextMin)
                    val isPassed = stMin < nowMinutes && !isCurrent
                    val isBoarding = station.id == trip.startStation.id
                    val isDestination = station.id == trip.endStation.id

                    val bgColor = when {
                        isBoarding -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        isDestination -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.surface
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bgColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 14.dp else 10.dp)
                                    .background(
                                        color = when {
                                            isCurrent -> MaterialTheme.colorScheme.secondary
                                            isPassed -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape
                                    )
                            )
                            Column {
                                Text(
                                    text = station.localizedName(isArabic),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isBoarding || isDestination || isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isPassed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                                if (isBoarding || isDestination) {
                                    Text(
                                        text = when {
                                            isBoarding && isArabic -> "محطة الركوب"
                                            isBoarding -> "Boarding"
                                            isArabic -> "محطة الوصول"
                                            else -> "Destination"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isBoarding) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        Text(
                            text = TimeUtils.formatTo12Hour(time24, isArabic),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmLeadTimeDialog(
    trainId: String,
    departureTime24: String,
    defaultLeadMinutes: Int,
    isArabic: Boolean,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(1, 5, 10, 15, 30)
    var selected by remember { mutableIntStateOf(if (defaultLeadMinutes in options) defaultLeadMinutes else 15) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "ضبط منبه قطار $trainId" else "Train $trainId Alarm"
            )
        },
        text = {
            Column {
                Text(
                    text = if (isArabic)
                        "الموعد: ${TimeUtils.formatTo12Hour(departureTime24, true)} — متى نبهك قبل التحرك؟"
                    else
                        "Departure: ${TimeUtils.formatTo12Hour(departureTime24, false)} — notify how early?",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                options.forEach { min ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == min, onClick = { selected = min })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "قبل المغادرة بـ $min دقيقة" else "$min minutes before",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selected) }) {
                Text(if (isArabic) "تفعيل المنبه" else "Set Alarm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DelayReportDialog(
    trainId: String,
    isArabic: Boolean,
    onSubmit: (DelayStatusTag, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTag by remember { mutableStateOf(DelayStatusTag.SLIGHT_DELAY) }
    var delayMinutes by remember { mutableIntStateOf(10) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isArabic) "الإبلاغ عن حالة قطار $trainId" else "Report Train $trainId Status")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DelayStatusTag.entries.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = {
                                selectedTag = tag
                                if (tag == DelayStatusTag.ON_TIME) delayMinutes = 0
                            },
                            label = { Text(if (isArabic) tag.labelAr else tag.labelEn) }
                        )
                    }
                }

                if (selectedTag == DelayStatusTag.SLIGHT_DELAY || selectedTag == DelayStatusTag.MAJOR_DELAY) {
                    Text(
                        text = if (isArabic) "التأخير التقديري: $delayMinutes دقيقة" else "Estimated delay: $delayMinutes min",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = delayMinutes.toFloat(),
                        onValueChange = { delayMinutes = it.roundToInt() },
                        valueRange = 5f..60f,
                        steps = 10
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedTag, delayMinutes, note) }) {
                Text(if (isArabic) "إرسال البلاغ" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
