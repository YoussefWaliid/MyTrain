package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LocationUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationRationaleBottomSheet(
    isArabic: Boolean,
    isBackgroundPrompt: Boolean,
    onAllowClick: () -> Unit,
    onManualFallbackClick: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onManualFallbackClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_location_rationale),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    isBackgroundPrompt && isArabic -> "تنبيه الوصول والشاشة مغلقة"
                    isBackgroundPrompt -> "Screen-off Arrival Alerts"
                    isArabic -> "تحديد أقرب محطة إليك"
                    else -> "Find Your Nearest Station"
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    isBackgroundPrompt && isArabic ->
                        "عند تفعيل تنبيه الاقتراب من محطة الوصول أثناء القطار، يحتاج التطبيق إلى إذن الموقع في الخلفية ليرن ويهتز فور دخولك نطاق المحطة حتى لو كانت الشاشة مغلقة."
                    isBackgroundPrompt ->
                        "Background location allows Qitari to alert you with sound and vibration when entering your destination station's geofence even with the screen off."
                    isArabic ->
                        "يستخدم قطاري موقعك أثناء فتح التطبيق فقط لاكتشاف أقرب محطة على خط 23 يوليو – شبين القناطر، وحساب وقت المشي، وعرض موقعك على الخريطة. يمكنك دائماً اختيار المحطة يدوياً."
                    else ->
                        "Qitari uses foreground location to find your closest station, walking time, and live map position. You can always select stations manually."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onAllowClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("allow_location_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (isArabic) "السماح بالموقع" else "Allow Location"
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onManualFallbackClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("manual_fallback_btn")
            ) {
                Text(
                    text = if (isArabic) "اختيار المحطة يدوياً" else "Choose Station Manually"
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun LocationStatusFallbackBanner(
    locationState: LocationUiState,
    isOffline: Boolean,
    isArabic: Boolean,
    onRequestPermission: () -> Unit,
    onOpenGpsSettings: () -> Unit,
    onPickManually: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isOffline) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SignalWifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic)
                            "الوضع بدون إنترنت نشط: جميع الجداول والمحطات والتنبيهات تعمل بالكامل أوفلاين."
                        else
                            "Offline mode: all schedules, stations, and alarms work fully offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        when (locationState) {
            is LocationUiState.PermissionDenied -> {
                FallbackActionCard(
                    icon = Icons.Filled.LocationOff,
                    title = if (isArabic) "إذن الموقع غير مفعل" else "Location permission denied",
                    subtitle = if (isArabic)
                        "يمكنك اختيار محطة القيام يدوياً أو تفعيل الموقع لعرض أقرب محطة."
                    else
                        "Select your station manually or grant location access.",
                    primaryBtn = if (isArabic) "تفعيل" else "Enable",
                    onPrimary = onRequestPermission,
                    secondaryBtn = if (isArabic) "يدوياً" else "Manual",
                    onSecondary = onPickManually
                )
            }

            is LocationUiState.GpsDisabled -> {
                FallbackActionCard(
                    icon = Icons.Filled.LocationOff,
                    title = if (isArabic) "خدمة GPS مغلقة" else "GPS is turned off",
                    subtitle = if (isArabic)
                        "شغّل GPS لاكتشاف أقرب محطة تلقائياً أو اختر المحطة يدوياً."
                    else
                        "Turn on GPS for automatic nearest station or pick manually.",
                    primaryBtn = if (isArabic) "إعدادات الموقع" else "GPS Settings",
                    onPrimary = onOpenGpsSettings,
                    secondaryBtn = if (isArabic) "يدوياً" else "Manual",
                    onSecondary = onPickManually
                )
            }

            is LocationUiState.Available -> {
                if (locationState.isApproximateOnly) {
                    FallbackActionCard(
                        icon = Icons.Filled.WarningAmber,
                        title = if (isArabic) "الموقع التقريبي مفعل فقط" else "Approximate location only",
                        subtitle = if (isArabic)
                            "فعّل \"الموقع الدقيق\" (Precise) من أذونات التطبيق لتحديد محطتك بدقة دون انحراف لمحطات مجاورة."
                        else
                            "Enable Precise location in app permissions so your exact station is detected accurately.",
                        primaryBtn = if (isArabic) "تفعيل الدقة" else "Enable Precise",
                        onPrimary = onRequestPermission,
                        secondaryBtn = if (isArabic) "اختيار يدوياً" else "Pick Manually",
                        onSecondary = onPickManually
                    )
                } else if (locationState.isPoorAccuracy) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = if (isArabic)
                                    "إشارة GPS ضعيفة الآن (±${locationState.accuracyMeters.toInt()} م). جرّب التحديث في مكان مفتوح أو اختر المحطة يدوياً."
                                else
                                    "Weak GPS signal (±${locationState.accuracyMeters.toInt()}m). Refresh outdoors or select manually.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            is LocationUiState.Error -> {
                FallbackActionCard(
                    icon = Icons.Filled.WarningAmber,
                    title = if (isArabic) "تعذر قراءة الموقع" else "Location unavailable",
                    subtitle = if (isArabic) locationState.messageAr else locationState.messageEn,
                    primaryBtn = if (isArabic) "إعادة المحاولة" else "Retry",
                    onPrimary = onRequestPermission,
                    secondaryBtn = if (isArabic) "يدوياً" else "Manual",
                    onSecondary = onPickManually
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun FallbackActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    primaryBtn: String,
    onPrimary: () -> Unit,
    secondaryBtn: String,
    onSecondary: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(primaryBtn)
                }
                OutlinedButton(
                    onClick = onSecondary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(secondaryBtn)
                }
            }
        }
    }
}
