package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.repository.AppUpdateInfo
import com.example.data.repository.AppUpdateUiState

@Composable
fun AppUpdateBanner(
    updateState: AppUpdateUiState,
    isArabic: Boolean,
    onDownloadClick: (AppUpdateInfo) -> Unit,
    onInstallClick: (AppUpdateUiState.ReadyToInstall) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = updateState is AppUpdateUiState.Available ||
        updateState is AppUpdateUiState.Downloading ||
        updateState is AppUpdateUiState.ReadyToInstall

    AnimatedVisibility(visible = visible, modifier = modifier) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("app_update_banner")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (updateState) {
                    is AppUpdateUiState.Available -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = if (isArabic)
                                            "تحديث جديد متاح (${updateState.info.tagName})"
                                        else
                                            "New update available (${updateState.info.tagName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = updateState.info.releaseNotes.take(90),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        maxLines = 2
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = if (isArabic) "إغلاق" else "Dismiss",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Button(
                            onClick = { onDownloadClick(updateState.info) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("download_update_btn")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "تنزيل وتثبيت التحديث" else "Download & Install Update")
                        }
                    }

                    is AppUpdateUiState.Downloading -> {
                        val pct = (updateState.progress * 100).toInt()
                        Text(
                            text = if (isArabic)
                                "جاري تنزيل التحديث ${updateState.info.tagName}... $pct%"
                            else
                                "Downloading ${updateState.info.tagName}... $pct%",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }

                    is AppUpdateUiState.ReadyToInstall -> {
                        Text(
                            text = if (isArabic)
                                "اكتمل تنزيل ${updateState.info.tagName} — جاهز للتثبيت"
                            else
                                "Downloaded ${updateState.info.tagName} — ready to install",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(
                            onClick = { onInstallClick(updateState) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("install_update_btn")
                        ) {
                            Text(if (isArabic) "تثبيت الآن" else "Install Now")
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
fun UnknownSourcesPermissionDialog(
    isArabic: Boolean,
    releaseHtmlUrl: String?,
    onOpenInstallPermissionSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isArabic) "السماح بتثبيت التحديث" else "Allow App Update Install"
            )
        },
        text = {
            Text(
                if (isArabic)
                    "لفتح شاشة التثبيت تلقائياً بعد التنزيل، فعّل خيار «السماح من هذا المصدر» لقطاري ثم ارجع لإكمال التثبيت."
                else
                    "To automatically open the Android installer, enable 'Allow from this source' for Qitari in Settings."
            )
        },
        confirmButton = {
            Button(onClick = onOpenInstallPermissionSettings) {
                Text(if (isArabic) "فتح الإعدادات" else "Open Settings")
            }
        },
        dismissButton = {
            Row {
                if (!releaseHtmlUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(releaseHtmlUrl)))
                            onDismiss()
                        }
                    ) {
                        Text(if (isArabic) "فتح GitHub" else "Open GitHub")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "لاحقاً" else "Later")
                }
            }
        }
    )
}
