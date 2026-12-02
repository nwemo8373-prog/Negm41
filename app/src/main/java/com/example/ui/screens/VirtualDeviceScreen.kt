package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.DeviceProfileCatalog
import com.example.core.model.NotificationRelayItem
import com.example.core.model.SafDocumentItem
import com.example.core.model.StorageInspection
import com.example.core.model.VirtualAppInfo
import com.example.core.model.VirtualEnvironment
import com.example.core.model.VirtualFileItem
import com.example.ui.components.EnvironmentStatusBadge
import com.example.ui.components.NegmGraphiteCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTech
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun VirtualDeviceScreen(
    activeEnv: VirtualEnvironment?,
    apps: List<VirtualAppInfo>,
    sandboxFiles: List<VirtualFileItem>,
    currentSubPath: String,
    storageInspection: StorageInspection?,
    safItems: List<SafDocumentItem>,
    savedSafUri: String?,
    recentNotifications: List<NotificationRelayItem>,
    onOpenSubFolder: (String) -> Unit,
    onCreateNote: (String, String) -> Unit,
    onImportFileToSandbox: (Uri) -> Unit,
    onDeleteSandboxFile: (String) -> Unit,
    onSafTreeGranted: (Uri) -> Unit,
    onRemoveApp: (String) -> Unit,
    onUpdateEnv: (VirtualEnvironment) -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var inspectedApp by remember { mutableStateOf<VirtualAppInfo?>(null) }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportFileToSandbox(it) }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        treeUri?.let { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onSafTreeGranted(uri)
        }
    }

    if (activeEnv == null) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            NegmGraphiteCard {
                Text("لا توجد بيئة نشطة حالياً", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "يرجى إنشاء بيئة من مكتبة الأجهزة أو تشغيلها من لوحة التحكم للدخول إلى شاشة الجهاز الافتراضي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
            }
        }
        return
    }

    val profile = DeviceProfileCatalog.findById(activeEnv.profileId)
    val virtualClock = remember(activeEnv.timeZone) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        fmt.timeZone = TimeZone.getTimeZone(activeEnv.timeZone)
        fmt.format(Date())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Virtual Phone Status Bar
        Surface(
            color = Color(0xFF101218),
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${activeEnv.displayName} • $virtualClock",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "${activeEnv.environmentName} (${activeEnv.language.uppercase()}-${activeEnv.region.uppercase()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonBright
                    )
                }
                EnvironmentStatusBadge(status = activeEnv.status)
            }
        }

        // Workspace Sub-Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DarkGraphite,
            contentColor = PureWhite
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("الرئيسية", maxLines = 1) },
                icon = { Icon(Icons.Rounded.Home, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("التطبيقات", maxLines = 1) },
                icon = { Icon(Icons.Rounded.Apps, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("الملفات", maxLines = 1) },
                icon = { Icon(Icons.Rounded.Folder, contentDescription = null) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("الإعدادات", maxLines = 1) },
                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) }
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Virtual Home Screen Canvas
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF1A0A11),
                                            Color(0xFF0E1016),
                                            Color(0xFF13161E)
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = virtualClock,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${profile.name} • ${activeEnv.resolution} @ ${activeEnv.densityDpi}dpi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrimsonBright
                                )
                                Text(
                                    text = "مساحة العمل المعزولة مستقلة تماماً عن نظامك الأساسي.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { selectedTab = 2 },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("مدير الملفات المعزول")
                                    }
                                    OutlinedButton(
                                        onClick = onOpenMarketplace,
                                        border = BorderStroke(1.dp, SubtleBorder)
                                    ) {
                                        Text("المتجر", color = PureWhite)
                                    }
                                }
                            }
                        }
                    }

                    // Live Bridged Notifications Widget on Virtual Home Screen
                    NegmGraphiteCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = EmeraldOnline)
                                Text("إشعارات البيئة (24/7)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                            TextButton(onClick = onOpenNotifications) {
                                Text("عرض الكل", color = CrimsonBright)
                            }
                        }
                        if (recentNotifications.isEmpty()) {
                            Text(
                                text = "لا توجد إشعارات مرحّلة حالياً. عند وصول رسالة واتساب سيتم إظهارها هنا وداخل إشعار نجم.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        } else {
                            recentNotifications.take(3).forEach { notif ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0E1015),
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                        Text(
                                            text = "${notif.sourceAppLabel} • ${notif.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = notif.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSilver,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // App Drawer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "درج تطبيقات البيئة (${apps.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Button(
                            onClick = onOpenMarketplace,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                        ) {
                            Text("+ إضافة تطبيق")
                        }
                    }
                    if (apps.isEmpty()) {
                        NegmGraphiteCard {
                            Text(
                                text = "لم يتم تثبيت أو تسجيل حزم داخل هذه البيئة بعد. افتح المتجر لتنزيل حزم موثقة أو استيراد APK محلي.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    } else {
                        apps.forEach { app ->
                            NegmGraphiteCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.appName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(
                                            text = "${app.packageName} • v${app.versionName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSilver
                                        )
                                        Text(
                                            text = "SHA-256: ${app.sha256.take(16)}...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanTech
                                        )
                                    }
                                    Row {
                                        TextButton(onClick = { inspectedApp = app }) {
                                            Text("الفحص", color = PureWhite)
                                        }
                                        IconButton(onClick = { onRemoveApp(app.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "إزالة", tint = CrimsonBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Isolated File Manager + SAF Internal Storage & Independent Folder
                    NegmGraphiteCard(highlightBorder = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = CrimsonBright)
                            Text(
                                text = "الوصول للملفات الداخلية وإنشاء مجلد مستقل",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "عند منح الإذن عبر Storage Access Framework، يصل نجم للملفات الداخلية المختارة وينشئ فوراً مجلداً مستقلاً (NEGM_Isolated_${activeEnv.environmentName}) معزولاً عن جميع التطبيقات.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { safFolderLauncher.launch(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_internal_saf_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                if (savedSafUri == null) "اختيار مجلد داخلي وإنشاء مجلد نجم المستقل"
                                else "تغيير المجلد / إعادة إنشاء المجلد المستقل"
                            )
                        }
                        if (safItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "محتويات المجلد الداخلي المتصل (${safItems.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldOnline
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            safItems.take(8).forEach { doc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = (if (doc.isDirectory) "📁 " else "📄 ") + doc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (doc.name.startsWith("NEGM_Isolated")) CrimsonBright else PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!doc.isDirectory) {
                                        Text(
                                            text = formatBytes(doc.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSilver
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // App-Private Sandbox Explorer
                    NegmGraphiteCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentSubPath.isNotBlank()) {
                                    IconButton(onClick = { onOpenSubFolder("") }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = PureWhite)
                                    }
                                }
                                Column {
                                    Text("صندوق الملفات المعزول", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(
                                        text = "/${currentSubPath.ifBlank { "root" }} • ${formatBytes(storageInspection?.usedBytes ?: 0L)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showCreateNoteDialog = true },
                                modifier = Modifier.weight(1f).testTag("create_sandbox_file_button"),
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("ملف جديد", color = PureWhite)
                            }
                            OutlinedButton(
                                onClick = { importFileLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.weight(1f).testTag("import_saf_file_button"),
                                border = BorderStroke(1.dp, CrimsonRed)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = CrimsonBright, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("نسخ إلى المعزول", color = PureWhite)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (sandboxFiles.isEmpty()) {
                            Text("المجلد فارغ.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        } else {
                            sandboxFiles.forEach { file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (file.isDirectory) onOpenSubFolder(file.relativePath)
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = if (file.isDirectory) CrimsonBright else CyanTech
                                        )
                                        Column {
                                            Text(file.name, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                                            Text(
                                                text = "${formatBytes(file.sizeBytes)} • ${formatTimestamp(file.lastModified)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedSilver
                                            )
                                        }
                                    }
                                    if (!file.isDirectory && file.name != "workspace_manifest.json") {
                                        IconButton(onClick = { onDeleteSandboxFile(file.relativePath) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = CrimsonBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Virtual Settings Editor
                    VirtualSettingsTab(activeEnv = activeEnv, onUpdateEnv = onUpdateEnv)
                }
            }
        }
    }

    if (showCreateNoteDialog) {
        var fileName by remember { mutableStateOf("note_${System.currentTimeMillis() % 10000}.txt") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateNoteDialog = false },
            title = { Text("إنشاء ملف داخل الصندوق المعزول") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("اسم الملف") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("المحتوى") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateNote(fileName, content)
                        showCreateNoteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateNoteDialog = false }) { Text("إلغاء") }
            }
        )
    }

    inspectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { inspectedApp = null },
            title = { Text(app.appName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Package: ${app.packageName}", style = MaterialTheme.typography.labelMedium)
                    Text("Version: ${app.versionName}", style = MaterialTheme.typography.bodyMedium)
                    Text("SHA-256: ${app.sha256}", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "Permissions (${app.permissions.size}): ${app.permissions.take(6).joinToString(", ").ifBlank { "None" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedApp = null }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun VirtualSettingsTab(
    activeEnv: VirtualEnvironment,
    onUpdateEnv: (VirtualEnvironment) -> Unit
) {
    var envName by remember(activeEnv.id) { mutableStateOf(activeEnv.environmentName) }
    var displayName by remember(activeEnv.id) { mutableStateOf(activeEnv.displayName) }
    var resolution by remember(activeEnv.id) { mutableStateOf(activeEnv.resolution) }
    var language by remember(activeEnv.id) { mutableStateOf(activeEnv.language) }
    var timeZone by remember(activeEnv.id) { mutableStateOf(activeEnv.timeZone) }
    var quota by remember(activeEnv.id) { mutableStateOf(activeEnv.storageQuotaMb.toString()) }

    NegmGraphiteCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = CrimsonBright)
            Text("إعدادات الجهاز الافتراضي الحالي", style = MaterialTheme.typography.titleMedium, color = PureWhite)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = envName,
                onValueChange = { envName = it },
                label = { Text("اسم البيئة") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("اسم العرض") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = resolution,
                onValueChange = { resolution = it },
                label = { Text("دقة الشاشة") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = language,
                onValueChange = { language = it },
                label = { Text("اللغة") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = timeZone,
                onValueChange = { timeZone = it },
                label = { Text("المنطقة الزمنية") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = quota,
                onValueChange = { quota = it.filter { ch -> ch.isDigit() } },
                label = { Text("حصة التخزين (MB)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onUpdateEnv(
                        activeEnv.copy(
                            environmentName = envName,
                            displayName = displayName,
                            resolution = resolution,
                            language = language,
                            timeZone = timeZone,
                            storageQuotaMb = quota.toLongOrNull() ?: activeEnv.storageQuotaMb
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
            ) {
                Text("حفظ إعدادات البيئة")
            }
        }
    }
}
