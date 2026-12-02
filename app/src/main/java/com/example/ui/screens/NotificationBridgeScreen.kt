package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.model.HostDeviceInfo
import com.example.core.model.NotificationRelayItem
import com.example.data.preferences.NegmUserPreferences
import com.example.ui.components.NegmGraphiteCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun NotificationBridgeScreen(
    hostInfo: HostDeviceInfo,
    prefs: NegmUserPreferences,
    logs: List<NotificationRelayItem>,
    onRefreshHostInfo: () -> Unit,
    onToggleKeepAlive24x7: (Boolean) -> Unit,
    onToggleBridge: (Boolean) -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var customPkgInput by remember { mutableStateOf("") }

    var hasPostNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotifPermission = granted
    }

    val knownApps = listOf(
        "com.whatsapp" to "واتساب (WhatsApp)",
        "com.whatsapp.w4b" to "واتساب للأعمال",
        "org.telegram.messenger" to "تيليجرام (Telegram)",
        "org.thoughtcrime.securesms" to "سيجنال (Signal)"
    )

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
            Text(
                text = "مركز الإشعارات المستمر 24/7",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            // 24/7 Checklist Card
            NegmGraphiteCard(highlightBorder = true) {
                Text(
                    text = "تهيئة استمرارية الإشعارات 24 ساعة بلا توقف",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "لضمان وصول إشعارات واتساب والتطبيقات فوراً داخل إشعارات نجم وعدم إيقافها بواسطة نظام توفير البطارية:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(10.dp))

                // 1. POST_NOTIFICATIONS
                PermissionStatusRow(
                    title = "1. إذن إظهار الإشعارات",
                    granted = hasPostNotifPermission,
                    actionLabel = "منح الإذن",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                // 2. NotificationListenerService
                PermissionStatusRow(
                    title = "2. جسر قراءة إشعارات النظام (واتساب وغيرها)",
                    granted = hostInfo.isNotificationListenerEnabled,
                    actionLabel = "فتح إعدادات الإشعارات",
                    onAction = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )

                // 3. Battery optimization exemption
                PermissionStatusRow(
                    title = "3. استثناء توفير البطارية (24 ساعة)",
                    granted = hostInfo.isBatteryOptimizationIgnored,
                    actionLabel = "تعطيل التقييد",
                    onAction = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRefreshHostInfo,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text("تحديث حالة الأذونات", color = PureWhite)
                }
            }

            // 24/7 Keep-Alive & Bridge Switches
            NegmGraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("خدمة المراقبة المستمرة 24/7", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            text = "تشغيل خدمة foreground دائمة + فحص دوري كل 15 دقيقة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    Switch(
                        checked = prefs.isKeepAlive24x7Enabled,
                        onCheckedChange = onToggleKeepAlive24x7,
                        modifier = Modifier.testTag("switch_keep_alive_24x7")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تفعيل ترحيل إشعارات التطبيقات إلى نجم", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            text = "عند وصول رسالة جديدة يظهر إشعار باسم نجم وبيئتك المعزولة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    Switch(
                        checked = prefs.isNotificationBridgeEnabled,
                        onCheckedChange = onToggleBridge,
                        modifier = Modifier.testTag("switch_notification_bridge")
                    )
                }
            }

            // Bridged Packages Selection
            NegmGraphiteCard {
                Text("التطبيقات المربوطة بجسر نجم", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(8.dp))
                knownApps.forEach { (pkg, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                            Text(pkg, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        }
                        Switch(
                            checked = pkg in prefs.bridgedPackages,
                            onCheckedChange = { onTogglePackage(pkg, it) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customPkgInput,
                        onValueChange = { customPkgInput = it },
                        label = { Text("إضافة Package مخصص") },
                        placeholder = { Text("com.example.app") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (customPkgInput.isNotBlank()) {
                                onTogglePackage(customPkgInput.trim(), true)
                                customPkgInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                    ) {
                        Text("ربط")
                    }
                }
            }

            // Relayed Notification Feed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("سجل الإشعارات المرحّلة (${logs.size})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Row {
                    TextButton(onClick = onMarkAllRead) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("قراءة الكل")
                    }
                    TextButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonBright)
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("مسح", color = CrimsonBright)
                    }
                }
            }

            if (logs.isEmpty()) {
                NegmGraphiteCard {
                    Text(
                        text = "لم تصل إشعارات مرحّلة بعد. بعد تفعيل إذن الوصول للإشعارات، أي رسالة واتساب أو تطبيق مربوط ستصل هنا فوراً على مدار 24 ساعة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                logs.forEach { item ->
                    NegmGraphiteCard(highlightBorder = !item.isRead) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "نجم [${item.environmentName}] • ${item.sourceAppLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonBright
                            )
                            Text(
                                text = formatTimestamp(item.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(item.message, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) EmeraldOnline else AmberWarning,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                Text(
                    text = if (granted) "مفعّل ويعمل" else "غير مفعّل بعد",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) EmeraldOnline else AmberWarning
                )
            }
        }
        if (!granted) {
            OutlinedButton(
                onClick = onAction,
                border = BorderStroke(1.dp, CrimsonRed),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(actionLabel, color = PureWhite, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
