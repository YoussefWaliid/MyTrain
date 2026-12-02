package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.TransferWithinAStation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.JourneyLeg
import com.example.model.MultimodalJourneyOption
import com.example.model.TrainServiceSpeed
import com.example.utils.TimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultimodalJourneyCard(
    journey: MultimodalJourneyOption,
    isArabic: Boolean,
    isRecommended: Boolean,
    onShareClick: () -> Unit,
    onOpenMetroMapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expandedMetroLegs = remember(journey.id) { mutableStateMapOf<Int, Boolean>() }
    val depFormatted = TimeUtils.formatTo12Hour(journey.depTime24, isArabic)
    val arrFormatted = TimeUtils.formatTo12Hour(journey.arrTime24, isArabic)
    val totalDurationFormatted = TimeUtils.formatDuration(journey.totalDurationMinutes, isArabic)

    val fareBreakdownText = when {
        journey.railFareEgp > 0 && journey.metroFareEgp > 0 -> {
            if (isArabic)
                "قطار ${journey.railFareEgp} + مترو ${journey.metroFareEgp} = ${journey.totalFareEgp} ج.م"
            else
                "Train ${journey.railFareEgp} + Metro ${journey.metroFareEgp} = ${journey.totalFareEgp} EGP"
        }
        journey.metroFareEgp > 0 -> {
            if (isArabic) "تذكرة المترو: ${journey.metroFareEgp} ج.م (${journey.totalMetroStops} محطة)"
            else "Metro Ticket: ${journey.metroFareEgp} EGP (${journey.totalMetroStops} stops)"
        }
        else -> {
            if (isArabic) "${journey.totalFareEgp} ج.م" else "${journey.totalFareEgp} EGP"
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("multimodal_card_${journey.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRecommended) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isRecommended) 1.5.dp else 1.dp,
            color = if (isRecommended) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Total Trip Time + Departure/Arrival + Best badge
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
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = totalDurationFormatted,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    if (isRecommended) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isArabic) "أنسب مسار" else "Best Route",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (journey.transferCount == 0) {
                        if (isArabic) "مباشر" else "Direct"
                    } else if (isArabic) {
                        "${journey.transferCount} تبديل"
                    } else {
                        "${journey.transferCount} transfer(s)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Clock time summary + Fare pill
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isArabic) "التحرك: $depFormatted" else "Departs: $depFormatted",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isArabic) "الوصول المتوقع: $arrFormatted" else "Est. Arrival: $arrFormatted",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = fareBreakdownText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Step-by-step Journey Legs
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                journey.legs.forEachIndexed { index, leg ->
                    when (leg) {
                        is JourneyLeg.RailLeg -> {
                            RailLegRow(leg = leg, isArabic = isArabic)
                        }
                        is JourneyLeg.TransferLeg -> {
                            TransferLegRow(leg = leg, isArabic = isArabic)
                        }
                        is JourneyLeg.MetroLeg -> {
                            val isExpanded = expandedMetroLegs[index] == true
                            MetroLegRow(
                                leg = leg,
                                isArabic = isArabic,
                                isExpanded = isExpanded,
                                onToggleExpand = { expandedMetroLegs[index] = !isExpanded }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Footer actions (>=48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenMetroMapClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "خريطة المترو الرسمية" else "Official Metro Map")
                }

                TextButton(
                    onClick = onShareClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "مشاركة" else "Share")
                }
            }
        }
    }
}

@Composable
private fun RailLegRow(
    leg: JourneyLeg.RailLeg,
    isArabic: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Icon(
                imageVector = Icons.Filled.Train,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val speedStr = if (leg.serviceSpeed == TrainServiceSpeed.EXPRESS) {
                        if (isArabic) "سريع" else "Express"
                    } else {
                        if (isArabic) "عادي" else "Local"
                    }
                    Text(
                        text = if (isArabic) "قطار ${leg.trainId} ($speedStr)" else "Train #${leg.trainId} ($speedStr)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = if (isArabic) {
                        "من ${leg.startStation.name} إلى ${leg.endStation.name}"
                    } else {
                        "${leg.startStation.nameEn} → ${leg.endStation.nameEn}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (isArabic) {
                        "${TimeUtils.formatTo12Hour(leg.depTime24, true)} ← ${TimeUtils.formatTo12Hour(leg.arrTime24, true)} • ${leg.durationMinutes} د (${leg.stopCount} محطات)"
                    } else {
                        "${TimeUtils.formatTo12Hour(leg.depTime24, false)} → ${TimeUtils.formatTo12Hour(leg.arrTime24, false)} • ${leg.durationMinutes}m (${leg.stopCount} stops)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TransferLegRow(
    leg: JourneyLeg.TransferLeg,
    isArabic: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.TransferWithinAStation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) leg.titleAr else leg.titleEn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = if (isArabic) leg.detailAr else leg.detailEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isArabic) "~${leg.durationMinutes} د" else "~${leg.durationMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetroLegRow(
    leg: JourneyLeg.MetroLeg,
    isArabic: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val lineColor = leg.line.composeColor

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = lineColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(lineColor)
                )
                Icon(
                    imageVector = Icons.Filled.DirectionsSubway,
                    contentDescription = null,
                    tint = lineColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = lineColor,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) leg.line.nameAr else leg.line.nameEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = if (isArabic) leg.directionLabelAr else leg.directionLabelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = if (isArabic) {
                            "من ${leg.startStation.nameAr} إلى ${leg.endStation.nameAr}"
                        } else {
                            "${leg.startStation.nameEn} → ${leg.endStation.nameEn}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    val timeInfo = if (leg.depTime24 != null && leg.arrTime24 != null) {
                        "${TimeUtils.formatTo12Hour(leg.depTime24, isArabic)} ← ${TimeUtils.formatTo12Hour(leg.arrTime24, isArabic)} • "
                    } else ""
                    Text(
                        text = if (isArabic) {
                            "${timeInfo}${leg.durationMinutes} د (${leg.stopCount} محطة)"
                        } else {
                            "${timeInfo}${leg.durationMinutes}m (${leg.stopCount} stops)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (leg.stops.size > 2) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleExpand)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = lineColor
                        )
                        Text(
                            text = if (isArabic) {
                                if (isExpanded) "إخفاء المحطات" else "عرض المحطات (${leg.stops.size})"
                            } else {
                                if (isExpanded) "Hide stops" else "Show stops (${leg.stops.size})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = lineColor
                        )
                    }
                }

                AnimatedVisibility(visible = isExpanded) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        leg.stops.forEachIndexed { i, st ->
                            val isEndpoint = i == 0 || i == leg.stops.lastIndex
                            Surface(
                                color = if (isEndpoint) lineColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isEndpoint) lineColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(lineColor, CircleShape)
                                    )
                                    Text(
                                        text = st.localizedName(isArabic),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isEndpoint) FontWeight.Bold else FontWeight.Normal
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
