package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.core.model.CatalogAppItem
import com.example.core.model.HostDeviceInfo
import com.example.marketplace.ApkDownloadState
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

@Composable
fun MarketplaceScreen(
    catalog: List<CatalogAppItem>,
    hostInfo: HostDeviceInfo,
    isOnline: Boolean,
    downloadStates: Map<String, ApkDownloadState>,
    onDownloadApk: (CatalogAppItem) -> Unit,
    onImportLocalApk: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportLocalApk(it) }
    }

    val categories = remember(catalog) {
        listOf("الكل") + catalog.map { it.category }.distinct()
    }

    val filtered = remember(catalog, query, selectedCategory) {
        catalog.filter { item ->
            val matchCat = selectedCategory == "الكل" || item.category == selectedCategory
            val matchQuery = query.isBlank() ||
                item.name.contains(query, ignoreCase = true) ||
                item.packageName.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true)
            matchCat && matchQuery
        }
    }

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
                text = "كتالوج ومتجر التطبيقات",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            // Honest GMS / Google Play Compatibility Banner
            NegmGraphiteCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = if (hostInfo.hasGooglePlayServices) EmeraldOnline else AmberWarning
                    )
                    Text(
                        text = if (hostInfo.hasGooglePlayServices && hostInfo.hasPlayStoreApp) {
                            "متجر Google Play الرسمي متاح عبر النظام المضيف"
                        } else {
                            "وضع التوافق: Google Play غير مدمج داخل البيئة المعزولة"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "لا ينشئ نجم متجراً مزيفاً لـ Google Play. تُفتح التطبيقات التجارية عبر روابط متجرها الرسمية، وتُنزّل حزم المصدر المفتوح مع فحص SHA-256 كامل.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, "https://play.google.com/store") },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Google Play", color = PureWhite)
                    }
                    OutlinedButton(
                        onClick = { apkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("import_local_apk_button"),
                        border = BorderStroke(1.dp, CrimsonRed)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = CrimsonBright, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("فحص APK محلي", color = PureWhite)
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
                label = { Text("ابحث عن تطبيق أو اسم حزمة...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("marketplace_search_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            filtered.forEach { item ->
                val dlState = downloadStates[item.id]
                NegmGraphiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                text = "${item.packageName} • ${item.versionName} • ${item.license}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanTech
                            )
                        }
                        Text(
                            text = formatBytes(item.estimatedSizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    Spacer(modifier = Modifier.height(10.dp))

                    when (dlState) {
                        is ApkDownloadState.Downloading -> {
                            LinearProgressIndicator(
                                progress = { dlState.progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = CrimsonRed,
                                trackColor = ElevatedGraphite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "جاري التنزيل: ${(dlState.progress * 100).toInt()}% (${formatBytes(dlState.bytesRead)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite
                            )
                        }
                        is ApkDownloadState.Verifying -> {
                            Text("جاري التحقق من سلامة الحزمة SHA-256...", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                        }
                        is ApkDownloadState.Completed -> {
                            Text(
                                text = "✓ محفوظ ومفحوص في البيئة المعزولة (SHA-256: ${dlState.sha256.take(14)}...)",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOnline
                            )
                        }
                        is ApkDownloadState.Failed -> {
                            Text(dlState.error, style = MaterialTheme.typography.labelSmall, color = CrimsonBright)
                        }
                        null -> Unit
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item.directApkUrl != null) {
                            Button(
                                onClick = { onDownloadApk(item) },
                                enabled = isOnline && dlState !is ApkDownloadState.Downloading,
                                modifier = Modifier.weight(1f).testTag("download_apk_${item.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (isOnline) "تنزيل وفحص APK" else "يتطلب اتصال")
                            }
                        }
                        OutlinedButton(
                            onClick = { openExternalUrl(context, item.officialStoreUrl) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("المصدر الرسمي", color = PureWhite)
                        }
                    }
                }
            }
        }
    }
}
