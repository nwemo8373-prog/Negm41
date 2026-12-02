package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.model.DeviceProfileCatalog
import com.example.core.model.EnvironmentStatus
import com.example.core.model.HostDeviceInfo
import com.example.core.model.ReleaseCheckState
import com.example.core.model.StorageInspection
import com.example.core.model.VirtualEnvironment
import com.example.data.preferences.NegmUserPreferences
import com.example.ui.components.EnvironmentStatusBadge
import com.example.ui.components.GitHubUpdateAvailableBanner
import com.example.ui.components.NegmGraphiteCard
import com.example.ui.components.formatBytes
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTech
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import com.example.virtualization.EngineCapabilities

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    activeEnv: VirtualEnvironment?,
    storageInspection: StorageInspection?,
    hostInfo: HostDeviceInfo,
    prefs: NegmUserPreferences,
    isOnline: Boolean,
    installedAppsCount: Int,
    unreadNotificationsCount: Int,
    releaseCheckState: ReleaseCheckState,
    engineCapabilities: EngineCapabilities,
    onEnterWorkspace: () -> Unit,
    onOpenDeviceLibrary: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBackupCenter: () -> Unit,
    onStartEnv: (String) -> Unit,
    onPauseEnv: (String) -> Unit,
    onStopEnv: (String) -> Unit,
    onRestartEnv: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Online/Offline indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "لوحة تحكم نجم",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • ${engineCapabilities.engineMode.labelAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = (if (isOnline) EmeraldOnline else AmberWarning).copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        (if (isOnline) EmeraldOnline else AmberWarning).copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = "حالة الاتصال",
                            tint = if (isOnline) EmeraldOnline else AmberWarning,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isOnline) "متصل" else "وضع أوفلاين",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) EmeraldOnline else AmberWarning
                        )
                    }
                }
            }

            // GitHub Update Banner when newer release exists
            if (releaseCheckState is ReleaseCheckState.UpdateAvailable) {
                GitHubUpdateAvailableBanner(
                    release = releaseCheckState.release,
                    onUpdateNow = { url -> openExternalUrl(context, url) }
                )
            }

            // Active Environment Card
            NegmGraphiteCard(highlightBorder = activeEnv?.status == EnvironmentStatus.RUNNING) {
                if (activeEnv == null) {
                    Text(
                        text = "لا توجد بيئة معزولة نشطة بعد",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "أنشئ بيئة جهاز افتراضي جديدة من مكتبة الأجهزة للبدء في عزل ملفاتك وتطبيقاتك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenDeviceLibrary,
                        modifier = Modifier.testTag("dashboard_create_env_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                    ) {
                        Text("إنشاء بيئة معزولة جديدة")
                    }
                } else {
                    val preset = DeviceProfileCatalog.findById(activeEnv.profileId)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeEnv.environmentName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "${preset.name} • ${activeEnv.resolution} @ ${activeEnv.densityDpi}dpi",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSilver
                            )
                        }
                        EnvironmentStatusBadge(status = activeEnv.status)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Primary Enter Workspace button
                    Button(
                        onClick = onEnterWorkspace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enter_workspace_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("فتح شاشة الجهاز الافتراضي والملفات", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Lifecycle Quick Actions
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onStartEnv(activeEnv.id) },
                            modifier = Modifier.testTag("env_start_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ElevatedGraphite,
                                contentColor = EmeraldOnline
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("تشغيل")
                        }
                        FilledTonalButton(
                            onClick = { onPauseEnv(activeEnv.id) },
                            modifier = Modifier.testTag("env_pause_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ElevatedGraphite,
                                contentColor = AmberWarning
                            )
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("إيقاف مؤقت")
                        }
                        FilledTonalButton(
                            onClick = { onStopEnv(activeEnv.id) },
                            modifier = Modifier.testTag("env_stop_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ElevatedGraphite,
                                contentColor = CrimsonBright
                            )
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("إيقاف")
                        }
                        FilledTonalButton(
                            onClick = { onRestartEnv(activeEnv.id) },
                            modifier = Modifier.testTag("env_restart_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ElevatedGraphite,
                                contentColor = CyanTech
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("إعادة تشغيل")
                        }
                    }
                }
            }

            // 24/7 Notifications Bridge Summary Card
            NegmGraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "إشعارات 24 ساعة",
                            tint = if (hostInfo.isNotificationListenerEnabled && prefs.isKeepAlive24x7Enabled) {
                                EmeraldOnline
                            } else {
                                AmberWarning
                            },
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "مركز الإشعارات المستمر 24/7",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = buildString {
                                    append(if (hostInfo.isNotificationListenerEnabled) "الجسر مفعّل" else "يتطلب إذن الوصول للإشعارات")
                                    append(" • ")
                                    append("$unreadNotificationsCount إشعار جديد")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("open_notifications_center_button"),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text("إدارة", color = PureWhite)
                    }
                }
            }

            // Storage & Workspace Apps Telemetry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NegmGraphiteCard(modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.FolderCopy,
                        contentDescription = "التخزين المعزول",
                        tint = CrimsonBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("التخزين المعزول", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    val used = storageInspection?.usedBytes ?: 0L
                    val quota = storageInspection?.quotaBytes ?: (1024L * 1024L * 1024L)
                    val ratio = (used.toFloat() / quota.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth(),
                        color = CrimsonRed,
                        trackColor = ElevatedGraphite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${formatBytes(used)} / ${formatBytes(quota)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }

                NegmGraphiteCard(modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.Apps,
                        contentDescription = "تطبيقات البيئة",
                        tint = CyanTech
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("تطبيقات البيئة", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$installedAppsCount",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "${storageInspection?.fileCount ?: 0} ملف معزول",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
            }

            // Quick Links: Backups + GitHub Updates
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenBackupCenter,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_backup_button"),
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = PureWhite)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("النسخ الاحتياطي", color = PureWhite)
                }

                OutlinedButton(
                    onClick = onCheckUpdates,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_check_updates_button"),
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CrimsonBright)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("فحص GitHub", color = PureWhite)
                }
            }

            // Honesty & Engine Architecture Notice
            NegmGraphiteCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = "الشفافية الأمنية", tint = CyanTech)
                    Text(
                        text = "نطاق العزل الفعلي (${engineCapabilities.engineMode.labelEn})",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = engineCapabilities.honestySummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
            }
        }
    }
}
