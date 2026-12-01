package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.repository.AppUpdateInfo
import com.example.data.repository.AppUpdateUiState
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.TextSizeScale
import com.example.model.TimetableBundle
import com.example.model.UserPreferences
import com.example.notifications.TrainAlarmScheduler
import com.example.ui.state.TimetableUpdateUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    timetable: TimetableBundle,
    updateState: TimetableUpdateUiState,
    appUpdateState: AppUpdateUiState,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onTextSizeChange: (TextSizeScale) -> Unit,
    onAutoSelectNearestChange: (Boolean) -> Unit,
    onDefaultLeadMinutesChange: (Int) -> Unit,
    onArrivalMinutesBeforeChange: (Int) -> Unit,
    onToggleBackgroundArrivalAlert: (Boolean) -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onImportJson: (String) -> Unit,
    onFetchRemoteJson: (String) -> Unit,
    onResetBundledJson: () -> Unit,
    onCheckAppUpdates: (String) -> Unit,
    onDownloadAppUpdate: (AppUpdateInfo) -> Unit,
    onInstallReadyUpdate: (AppUpdateUiState.ReadyToInstall) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = preferences.language == AppLanguage.AR
    val context = LocalContext.current
    val exactAlarmsAllowed = remember(preferences) {
        TrainAlarmScheduler.canScheduleExactAlarms(context)
    }

    var showImportDialog by remember { mutableStateOf(false) }
    var remoteUrlText by remember(preferences.customTimetableUrl) {
        mutableStateOf(preferences.customTimetableUrl)
    }
    var githubRepoText by remember(preferences.githubRepoSlug) {
        mutableStateOf(preferences.githubRepoSlug)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. In-App GitHub Updates
        item {
            SettingsCard(title = if (isArabic) "تحديثات التطبيق (GitHub)" else "App Updates (GitHub Releases)") {
                Text(
                    text = if (isArabic)
                        "الإصدار المثبت حالياً: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                    else
                        "Installed version: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = githubRepoText,
                    onValueChange = { githubRepoText = it },
                    label = { Text(if (isArabic) "مستودع GitHub (OWNER/REPO)" else "GitHub Repository (OWNER/REPO)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input")
                )

                Button(
                    onClick = { onCheckAppUpdates(githubRepoText) },
                    enabled = appUpdateState !is AppUpdateUiState.Checking &&
                        appUpdateState !is AppUpdateUiState.Downloading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("check_app_updates_btn")
                ) {
                    Text(
                        when (appUpdateState) {
                            is AppUpdateUiState.Checking -> if (isArabic) "جاري التحقق..." else "Checking..."
                            else -> if (isArabic) "التحقق من وجود تحديث" else "Check for Updates"
                        }
                    )
                }

                when (appUpdateState) {
                    is AppUpdateUiState.UpToDate -> {
                        Text(
                            text = if (isArabic) "التطبيق محدث لأحدث إصدار ✓" else "You are on the latest version ✓",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    is AppUpdateUiState.Available -> {
                        Text(
                            text = if (isArabic)
                                "يتوفر الإصدار ${appUpdateState.info.tagName}"
                            else
                                "Version ${appUpdateState.info.tagName} is available",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = { onDownloadAppUpdate(appUpdateState.info) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(if (isArabic) "تنزيل APK وتثبيته" else "Download & Install APK")
                        }
                    }
                    is AppUpdateUiState.Downloading -> {
                        val pct = (appUpdateState.progress * 100).toInt()
                        Text(
                            text = if (isArabic) "جاري التنزيل... $pct%" else "Downloading... $pct%",
                            style = MaterialTheme.typography.bodySmall
                        )
                        LinearProgressIndicator(
                            progress = { appUpdateState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                    is AppUpdateUiState.ReadyToInstall -> {
                        Button(
                            onClick = { onInstallReadyUpdate(appUpdateState) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(if (isArabic) "فتح شاشة تثبيت التحديث" else "Open Android Installer")
                        }
                    }
                    is AppUpdateUiState.Error -> {
                        Text(
                            text = if (isArabic) appUpdateState.messageAr else appUpdateState.messageEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }
            }
        }

        // 2. Appearance & Language
        item {
            SettingsCard(title = if (isArabic) "المظهر واللغة" else "Appearance & Language") {
                Text(
                    text = if (isArabic) "اللغة" else "Language",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.language == AppLanguage.AR,
                        onClick = { onLanguageChange(AppLanguage.AR) },
                        label = { Text("العربية") },
                        modifier = Modifier.testTag("lang_ar_chip")
                    )
                    FilterChip(
                        selected = preferences.language == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        label = { Text("English") },
                        modifier = Modifier.testTag("lang_en_chip")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isArabic) "سمة التطبيق" else "Theme",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            AppThemeMode.LIGHT -> if (isArabic) "فاتح" else "Light"
                            AppThemeMode.DARK -> if (isArabic) "داكن" else "Dark"
                            AppThemeMode.AUTO -> if (isArabic) "تلقائي" else "Auto"
                        }
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isArabic) "حجم الخط" else "Text Size",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSizeScale.entries.forEach { scale ->
                        val label = when (scale) {
                            TextSizeScale.SMALL -> if (isArabic) "صغير" else "Small"
                            TextSizeScale.NORMAL -> if (isArabic) "عادي" else "Normal"
                            TextSizeScale.LARGE -> if (isArabic) "كبير" else "Large"
                        }
                        FilterChip(
                            selected = preferences.textSizeScale == scale,
                            onClick = { onTextSizeChange(scale) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // 3. Location & Arrival Alerts
        item {
            SettingsCard(title = if (isArabic) "الموقع وتنبيهات الوصول" else "Location & Arrival Alerts") {
                SettingSwitchRow(
                    title = if (isArabic) "اختيار أقرب محطة تلقائياً عند الفتح" else "Auto-select nearest station on launch",
                    subtitle = if (isArabic) "يضبط محطة القيام تلقائياً حسب موقعك الحالي" else "Automatically sets departure station from GPS",
                    checked = preferences.autoSelectNearestOnLaunch,
                    onCheckedChange = onAutoSelectNearestChange
                )

                SettingSwitchRow(
                    title = if (isArabic) "تنبيه الوصول والشاشة مغلقة" else "Screen-off arrival alert",
                    subtitle = if (isArabic) "يستخدم الموقع في الخلفية لتنبيهك قبل محطة الوصول" else "Uses background location for geofence alerts",
                    checked = preferences.backgroundArrivalAlertEnabled,
                    onCheckedChange = onToggleBackgroundArrivalAlert
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isArabic)
                        "التنبيه قبل الوصول بـ: ${preferences.arrivalAlertMinutesBefore} دقائق"
                    else
                        "Alert before arrival: ${preferences.arrivalAlertMinutesBefore} min",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = preferences.arrivalAlertMinutesBefore.toFloat(),
                    onValueChange = { onArrivalMinutesBeforeChange(it.roundToInt()) },
                    valueRange = 1f..10f,
                    steps = 8
                )
            }
        }

        // 4. Notifications & Exact Alarms
        item {
            SettingsCard(title = if (isArabic) "المنبهات والإشعارات" else "Alarms & Notifications") {
                Text(
                    text = if (isArabic) "وقت التنبيه الافتراضي قبل تحرك القطار" else "Default departure lead time",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { min ->
                        FilterChip(
                            selected = preferences.defaultLeadMinutes == min,
                            onClick = { onDefaultLeadMinutesChange(min) },
                            label = { Text(if (isArabic) "$min د" else "${min}m") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "إذن المنبه الدقيق (Android 12+)" else "Exact Alarm Permission",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = if (exactAlarmsAllowed) {
                                if (isArabic) "مفعّل — التنبيهات تعمل بدقة في وضع السكون" else "Granted — reliable under Doze mode"
                            } else {
                                if (isArabic) "غير مفعّل — قد تتأخر التنبيهات قليلاً في وضع السكون" else "Not granted — alarms may be delayed in Doze"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!exactAlarmsAllowed) {
                        OutlinedButton(
                            onClick = onRequestExactAlarmPermission,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (isArabic) "تفعيل" else "Allow")
                        }
                    }
                }
            }
        }

        // 5. Offline Data & Versioned JSON Updates
        item {
            SettingsCard(title = if (isArabic) "تحديث جداول المواعيد (JSON)" else "Timetable Data (Versioned JSON)") {
                Text(
                    text = if (isArabic)
                        "الإصدار النشط: ${timetable.version} • آخر تحديث: ${timetable.updatedAt}"
                    else
                        "Active version: ${timetable.version} • Updated: ${timetable.updatedAt}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = if (isArabic)
                        "يمكنك تحديث مواعيد القطارات عبر رابط JSON موثوق (HTTPS) أو استيراد ملف JSON بدون تحديث التطبيق."
                    else
                        "Update schedules via HTTPS JSON endpoint or paste JSON without updating the APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = remoteUrlText,
                    onValueChange = { remoteUrlText = it },
                    label = { Text(if (isArabic) "رابط JSON للتحديث (اختياري)" else "HTTPS JSON Update URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onFetchRemoteJson(remoteUrlText) },
                        enabled = !updateState.isUpdating && remoteUrlText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(if (isArabic) "تحديث من الرابط" else "Fetch URL")
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(if (isArabic) "لصق JSON" else "Paste JSON")
                    }
                }

                TextButton(onClick = onResetBundledJson) {
                    Text(if (isArabic) "استعادة الجدول الافتراضي المدمج" else "Restore Bundled Timetable")
                }

                updateState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (updateState.isError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(if (isArabic) "استيراد جدول JSON مهيكل" else "Import Versioned JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("JSON") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJson(jsonInput)
                        showImportDialog = false
                    },
                    enabled = jsonInput.isNotBlank()
                ) {
                    Text(if (isArabic) "تطبيق" else "Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
