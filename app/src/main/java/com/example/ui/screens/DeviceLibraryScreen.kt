package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.DeviceProfileCatalog
import com.example.core.model.DeviceProfilePreset
import com.example.core.model.HostDeviceInfo
import com.example.core.model.InterfaceThemeMode
import com.example.core.model.VirtualEnvironment
import com.example.ui.components.EnvironmentStatusBadge
import com.example.ui.components.NegmGraphiteCard
import com.example.ui.components.formatBytes
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTech
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun DeviceLibraryScreen(
    environments: List<VirtualEnvironment>,
    hostInfo: HostDeviceInfo,
    onCreateEnvironment: (
        environmentName: String,
        displayName: String,
        profileId: String,
        resolution: String,
        densityDpi: Int,
        language: String,
        region: String,
        timeZone: String,
        themeMode: InterfaceThemeMode,
        storageQuotaMb: Long
    ) -> Unit,
    onStartEnvironment: (String) -> Unit,
    onDeleteEnvironment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPresetForWizard by remember { mutableStateOf<DeviceProfilePreset?>(null) }
    var envPendingDelete by remember { mutableStateOf<VirtualEnvironment?>(null) }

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
                text = "مكتبة الأجهزة والبيئات",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            // Real Host Device Info Panel (Strictly Separate)
            NegmGraphiteCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.DeveloperBoard, contentDescription = "الهاتف الحقيقي", tint = CyanTech)
                    Text(
                        text = "معلومات الجهاز الحقيقي (Host Device)",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${hostInfo.manufacturer} ${hostInfo.model} • Android ${hostInfo.androidVersion} (SDK ${hostInfo.sdkInt})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )
                Text(
                    text = "ABI: ${hostInfo.primaryAbi} • المساحة الحرة: ${formatBytes(hostInfo.internalFreeBytes)} / ${formatBytes(hostInfo.internalTotalBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver
                )
                Text(
                    text = "GMS: ${if (hostInfo.hasGooglePlayServices) "متوفر" else "غير متوفر"} • AVF: ${if (hostInfo.hasAndroidVirtualizationFramework) "مدعوم" else "غير متوفر"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
            }

            // Existing Created Environments
            Text(
                text = "البيئات المنشأة (${environments.size})",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )

            if (environments.isEmpty()) {
                NegmGraphiteCard {
                    Text(
                        text = "لا توجد بيئات منشأة بعد. اختر ملف تجربة جهاز بالأسفل لإنشاء بيئتك الأولى.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                environments.forEach { env ->
                    NegmGraphiteCard(highlightBorder = env.status.name == "RUNNING") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = env.environmentName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${env.displayName} • ${env.resolution} • ${env.storageQuotaMb} MB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSilver
                                )
                            }
                            EnvironmentStatusBadge(status = env.status)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartEnvironment(env.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("library_start_${env.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("تفعيل وتشغيل")
                            }
                            IconButton(
                                onClick = { envPendingDelete = env },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("library_delete_${env.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "حذف البيئة",
                                    tint = CrimsonBright
                                )
                            }
                        }
                    }
                }
            }

            // 6 Virtual Experience Profiles
            Text(
                text = "ملفات تجربة الأجهزة (Experience Profiles)",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Text(
                text = "هذه ملفات تجربة واجهة وتهيئة للبيئة المعزولة ولا تقوم بتزييف هوية العتاد الحقيقي لتجاوز فحوصات الأمان.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )

            DeviceProfileCatalog.presets.forEach { preset ->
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
                                Icons.Rounded.Smartphone,
                                contentDescription = preset.name,
                                tint = CrimsonBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${preset.defaultResolution} • ${preset.defaultDensityDpi} DPI • ${preset.defaultStorageQuotaMb} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                                Text(
                                    text = preset.formFactorNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { selectedPresetForWizard = preset },
                            modifier = Modifier.testTag("wizard_open_${preset.id}"),
                            border = BorderStroke(1.dp, CrimsonRed)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CrimsonBright, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("إنشاء", color = PureWhite)
                        }
                    }
                }
            }
        }
    }

    selectedPresetForWizard?.let { preset ->
        DeviceCreationWizardDialog(
            preset = preset,
            onDismiss = { selectedPresetForWizard = null },
            onConfirm = { envName, dispName, res, dpi, lang, reg, tz, theme, quota ->
                onCreateEnvironment(envName, dispName, preset.id, res, dpi, lang, reg, tz, theme, quota)
                selectedPresetForWizard = null
            }
        )
    }

    envPendingDelete?.let { env ->
        AlertDialog(
            onDismissRequest = { envPendingDelete = null },
            title = { Text("تأكيد حذف البيئة المعزولة") },
            text = {
                Text("سيتم حذف '${env.environmentName}' ومجلدها المعزول فقط. لن يتم حذف أي صورة أو رسالة أو تطبيق من جهازك الحقيقي.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEnvironment(env.id)
                        envPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("حذف البيئة فقط")
                }
            },
            dismissButton = {
                TextButton(onClick = { envPendingDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun DeviceCreationWizardDialog(
    preset: DeviceProfilePreset,
    onDismiss: () -> Unit,
    onConfirm: (
        envName: String,
        displayName: String,
        resolution: String,
        densityDpi: Int,
        language: String,
        region: String,
        timeZone: String,
        themeMode: InterfaceThemeMode,
        storageQuotaMb: Long
    ) -> Unit
) {
    var envName by remember { mutableStateOf("نجم - ${preset.name.substringAfterLast(" ")}") }
    var displayName by remember { mutableStateOf(preset.name) }
    var resolution by remember { mutableStateOf(preset.defaultResolution) }
    var dpiText by remember { mutableStateOf(preset.defaultDensityDpi.toString()) }
    var language by remember { mutableStateOf("ar") }
    var region by remember { mutableStateOf("EG") }
    var timeZone by remember { mutableStateOf("Africa/Cairo") }
    var quotaText by remember { mutableStateOf(preset.defaultStorageQuotaMb.toString()) }
    var selectedTheme by remember { mutableStateOf(InterfaceThemeMode.CRIMSON_OBSIDIAN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("معالج إنشاء: ${preset.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = envName,
                    onValueChange = { envName = it },
                    label = { Text("اسم البيئة الافتراضية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wizard_env_name")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("اسم العرض للجهاز الافتراضي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = resolution,
                        onValueChange = { resolution = it },
                        label = { Text("الدقة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dpiText,
                        onValueChange = { dpiText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("DPI") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = language,
                        onValueChange = { language = it },
                        label = { Text("اللغة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = region,
                        onValueChange = { region = it },
                        label = { Text("المنطقة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = timeZone,
                    onValueChange = { timeZone = it },
                    label = { Text("المنطقة الزمنية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quotaText,
                    onValueChange = { quotaText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("حصة التخزين المعزول (MB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("ثيم الواجهة:", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InterfaceThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedTheme == mode,
                            onClick = { selectedTheme = mode },
                            label = { Text(mode.displayName.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        envName,
                        displayName,
                        resolution,
                        dpiText.toIntOrNull() ?: preset.defaultDensityDpi,
                        language,
                        region,
                        timeZone,
                        selectedTheme,
                        quotaText.toLongOrNull() ?: preset.defaultStorageQuotaMb
                    )
                },
                modifier = Modifier.testTag("wizard_confirm_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
            ) {
                Text("إنشاء وتشغيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
