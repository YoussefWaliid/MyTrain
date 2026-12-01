package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.TrainServiceSpeed
import com.example.model.TripSearchResult
import com.example.utils.TimeUtils

@Composable
fun TrainCard(
    trip: TripSearchResult,
    isArabic: Boolean,
    hasActiveAlarm: Boolean,
    isTracked: Boolean,
    onCardClick: () -> Unit,
    onAlarmClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportDelayClick: () -> Unit,
    onTrackTripClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val depFormatted = TimeUtils.formatTo12Hour(trip.depTime, isArabic)
    val arrFormatted = TimeUtils.formatTo12Hour(trip.arrTime, isArabic)
    val durationFormatted = TimeUtils.formatDuration(trip.durationMinutes, isArabic)
    val countdownText = TimeUtils.formatCountdown(
        minutesUntilDeparture = trip.minutesUntilDeparture,
        isLiveNow = trip.isLiveNow,
        isPastToday = trip.isPastToday,
        isArabic = isArabic
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isTracked -> MaterialTheme.colorScheme.secondary
            trip.isLiveNow -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outline
        },
        label = "card_border"
    )

    val cardAlpha = if (trip.isPastToday && !trip.isLiveNow) 0.65f else 1f
    val isImminent = !trip.isPastToday && !trip.isLiveNow && trip.minutesUntilDeparture in 0..5

    val a11ySummary = if (isArabic) {
        "قطار رقم ${trip.trainId} من ${trip.startStation.name} الساعة $depFormatted إلى ${trip.endStation.name} الساعة $arrFormatted، $countdownText"
    } else {
        "Train ${trip.trainId} from ${trip.startStation.nameEn} at $depFormatted to ${trip.endStation.nameEn} at $arrFormatted, $countdownText"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .semantics { contentDescription = a11ySummary }
            .testTag("train_card_${trip.trainId}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isTracked) 1.5.dp else 1.dp,
            color = if (isTracked) borderColor else borderColor.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isTracked) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top badges row: Train number + Express/Local + Live indicator + Delay badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isArabic) "قطار ${trip.trainId}" else "Train ${trip.trainId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    val isExpress = trip.serviceSpeed == TrainServiceSpeed.EXPRESS
                    Surface(
                        color = if (isExpress) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isExpress) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = when {
                                    isArabic && isExpress -> "سريع"
                                    isArabic -> "عادي"
                                    isExpress -> "Express"
                                    else -> "Local"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isExpress) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (trip.activeDelayMinutes != null && trip.activeDelayMinutes > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تأخير ~${trip.activeDelayMinutes} د" else "+${trip.activeDelayMinutes}m delay",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (trip.isLiveNow) {
                    LivePulsingBadge(isArabic = isArabic)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Route time visual block
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text(
                            text = depFormatted,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = trip.startStation.localizedName(isArabic),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = durationFormatted,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = arrFormatted,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = trip.endStation.localizedName(isArabic),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Fare + Stops + Countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "${trip.fareEgp} ج.م" else "${trip.fareEgp} EGP",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (isArabic) "${trip.stopCount} محطات" else "${trip.stopCount} stops",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = when {
                            trip.isLiveNow -> MaterialTheme.colorScheme.secondary
                            isImminent -> MaterialTheme.colorScheme.error
                            trip.isPastToday -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.tertiary
                        }
                    )
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelLarge,
                        color = when {
                            trip.isLiveNow -> MaterialTheme.colorScheme.secondary
                            isImminent -> MaterialTheme.colorScheme.error
                            trip.isPastToday -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.tertiary
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(4.dp))

            // Action bar with >=48dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!trip.isPastToday || trip.isLiveNow) {
                    IconButton(
                        onClick = onTrackTripClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("track_btn_${trip.trainId}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = if (isArabic) "تتبع رحلتي على هذا القطار" else "Track this train",
                            tint = if (isTracked) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                if (!trip.isPastToday) {
                    IconButton(
                        onClick = onAlarmClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("alarm_btn_${trip.trainId}")
                    ) {
                        Icon(
                            imageVector = if (hasActiveAlarm) Icons.Filled.AlarmOn else Icons.Outlined.Alarm,
                            contentDescription = if (isArabic) "ضبط منبه القطار" else "Set train alarm",
                            tint = if (hasActiveAlarm) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onReportDelayClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delay_btn_${trip.trainId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReportProblem,
                        contentDescription = if (isArabic) "الإبلاغ عن حالة القطار" else "Report train delay",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("share_btn_${trip.trainId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = if (isArabic) "مشاركة الرحلة" else "Share trip",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun LivePulsingBadge(isArabic: Boolean) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
            )
            Text(
                text = if (isArabic) "يتحرك الآن" else "Live",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
