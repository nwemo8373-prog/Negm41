package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.NegmApplication
import com.example.core.model.BackupRecord
import com.example.core.model.CatalogAppItem
import com.example.core.model.DeviceProfileCatalog
import com.example.core.model.EnvironmentStatus
import com.example.core.model.HostDeviceInfo
import com.example.core.model.InterfaceThemeMode
import com.example.core.model.NotificationRelayItem
import com.example.core.model.OperationJournalEntry
import com.example.core.model.ReleaseCheckState
import com.example.core.model.SafDocumentItem
import com.example.core.model.StorageInspection
import com.example.core.model.VirtualAppInfo
import com.example.core.model.VirtualEnvironment
import com.example.core.model.VirtualFileItem
import com.example.data.preferences.NegmUserPreferences
import com.example.marketplace.ApkDownloadState
import com.example.notifications.NegmEnvironmentKeepAliveService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NegmViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as NegmApplication).container
    private val envManager = container.environmentManager
    private val appManager = container.appManager
    private val storageManager = container.storageManager
    private val prefsRepo = container.preferencesRepository
    private val marketplace = container.marketplaceManager
    private val releaseService = container.releaseService
    private val hostInfoProvider = container.hostInfoProvider

    val preferences: StateFlow<NegmUserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NegmUserPreferences())

    val environments: StateFlow<List<VirtualEnvironment>> = envManager.environments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEnvironment: StateFlow<VirtualEnvironment?> = combine(
        environments,
        preferences
    ) { envs, prefs ->
        envs.firstOrNull { it.id == prefs.activeEnvironmentId }
            ?: envs.firstOrNull { it.status == EnvironmentStatus.RUNNING }
            ?: envs.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allApps: StateFlow<List<VirtualAppInfo>> = appManager.listAllApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backups: StateFlow<List<BackupRecord>> = envManager.backups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationLogs: StateFlow<List<NotificationRelayItem>> =
        container.database.notificationLogDao().observeRecent()
            .map { list -> list.map { it.toDomain() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val interruptedOperations: StateFlow<List<OperationJournalEntry>> = envManager.interruptedOperations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isOnline: StateFlow<Boolean> = container.networkMonitor.isOnline

    private val _hostInfo = MutableStateFlow(hostInfoProvider.collectHostDeviceInfo())
    val hostInfo: StateFlow<HostDeviceInfo> = _hostInfo.asStateFlow()

    private val _storageInspection = MutableStateFlow<StorageInspection?>(null)
    val storageInspection: StateFlow<StorageInspection?> = _storageInspection.asStateFlow()

    private val _sandboxFiles = MutableStateFlow<List<VirtualFileItem>>(emptyList())
    val sandboxFiles: StateFlow<List<VirtualFileItem>> = _sandboxFiles.asStateFlow()

    private val _currentSubPath = MutableStateFlow("")
    val currentSubPath: StateFlow<String> = _currentSubPath.asStateFlow()

    private val _safItems = MutableStateFlow<List<SafDocumentItem>>(emptyList())
    val safItems: StateFlow<List<SafDocumentItem>> = _safItems.asStateFlow()

    private val _releaseCheckState = MutableStateFlow<ReleaseCheckState>(ReleaseCheckState.Idle)
    val releaseCheckState: StateFlow<ReleaseCheckState> = _releaseCheckState.asStateFlow()

    private val _downloadStates = MutableStateFlow<Map<String, ApkDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, ApkDownloadState>> = _downloadStates.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val catalogApps: List<CatalogAppItem> = marketplace.getCatalog()
    val engineCapabilities = envManager.getEngineCapabilities()
    val nativeHookNote: String = container.nativeVirtualizationHook.getIntegrationStatusNote()

    init {
        viewModelScope.launch {
            val recovered = envManager.recoverInterruptedOperations()
            if (recovered > 0) {
                _statusMessage.value = "تمت استعادة $recovered عملية غير مكتملة بأمان."
            }
            val currentPrefs = prefsRepo.preferences.first()
            if (currentPrefs.isKeepAlive24x7Enabled) {
                NegmEnvironmentKeepAliveService.start(getApplication())
            }
            if (container.networkMonitor.checkCurrentConnectivity() &&
                currentPrefs.githubOwner != "OWNER" &&
                currentPrefs.githubRepo != "REPOSITORY"
            ) {
                checkGitHubUpdates()
            }
        }
        viewModelScope.launch {
            activeEnvironment.collect { env ->
                if (env != null) {
                    refreshActiveStorage(env)
                } else {
                    _storageInspection.value = null
                    _sandboxFiles.value = emptyList()
                }
            }
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                prefs.savedSafTreeUri?.let { uriStr ->
                    loadSafDirectory(Uri.parse(uriStr))
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun refreshHostInfo() {
        _hostInfo.value = hostInfoProvider.collectHostDeviceInfo()
    }

    fun markOnboardingDone() {
        viewModelScope.launch {
            prefsRepo.setOnboardingDone(true)
        }
    }

    fun ensureQuickWorkspaceAndStart() {
        viewModelScope.launch {
            val existing = envManager.environments
                .first()
            if (existing.isEmpty()) {
                val preset = DeviceProfileCatalog.presets.first()
                envManager.createEnvironment(
                    environmentName = "بيئة نجم الأساسية",
                    displayName = preset.name,
                    profileId = preset.id
                ).onSuccess { env ->
                    prefsRepo.setActiveEnvironmentId(env.id)
                    envManager.startEnvironment(env.id)
                    prefsRepo.setOnboardingDone(true)
                }
            } else {
                val target = activeEnvironment.value ?: existing.first()
                prefsRepo.setActiveEnvironmentId(target.id)
                envManager.startEnvironment(target.id)
                prefsRepo.setOnboardingDone(true)
            }
        }
    }

    fun createEnvironment(
        environmentName: String,
        displayName: String,
        profileId: String,
        resolution: String,
        densityDpi: Int,
        language: String,
        region: String,
        timeZone: String,
        themeMode: InterfaceThemeMode,
        storageQuotaMb: Long,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            envManager.createEnvironment(
                environmentName = environmentName,
                displayName = displayName,
                profileId = profileId,
                resolution = resolution,
                densityDpi = densityDpi,
                language = language,
                region = region,
                timeZone = timeZone,
                themeMode = themeMode,
                storageQuotaMb = storageQuotaMb
            ).onSuccess { env ->
                prefsRepo.setActiveEnvironmentId(env.id)
                envManager.startEnvironment(env.id)
                _statusMessage.value = "تم إنشاء وتشغيل البيئة المعزولة: ${env.environmentName}"
                onCreated()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "فشل إنشاء البيئة"
            }
        }
    }

    fun selectAndStartEnvironment(envId: String) {
        viewModelScope.launch {
            prefsRepo.setActiveEnvironmentId(envId)
            envManager.startEnvironment(envId)
                .onSuccess { _statusMessage.value = "تم تفعيل البيئة المعزولة بنجاح" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun pauseEnvironment(envId: String) {
        viewModelScope.launch {
            envManager.pauseEnvironment(envId)
                .onSuccess { _statusMessage.value = "تم إيقاف البيئة مؤقتاً" }
        }
    }

    fun stopEnvironment(envId: String) {
        viewModelScope.launch {
            envManager.stopEnvironment(envId)
                .onSuccess { _statusMessage.value = "تم إيقاف تشغيل البيئة بالكامل" }
        }
    }

    fun restartEnvironment(envId: String) {
        viewModelScope.launch {
            envManager.restartEnvironment(envId)
                .onSuccess { _statusMessage.value = "تمت إعادة تشغيل البيئة المعزولة" }
        }
    }

    fun deleteEnvironment(envId: String) {
        viewModelScope.launch {
            envManager.deleteEnvironment(envId)
                .onSuccess {
                    if (preferences.value.activeEnvironmentId == envId) {
                        prefsRepo.setActiveEnvironmentId(null)
                    }
                    _statusMessage.value = "تم حذف البيئة وملفاتها المعزولة فقط دون المساس بملفات هاتفك."
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun updateEnvironment(updated: VirtualEnvironment) {
        viewModelScope.launch {
            envManager.updateEnvironment(updated)
                .onSuccess { _statusMessage.value = "تم حفظ إعدادات البيئة" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun refreshActiveStorage(env: VirtualEnvironment? = activeEnvironment.value) {
        val target = env ?: return
        viewModelScope.launch {
            _storageInspection.value = storageManager.inspectStorage(target.id, target.storageQuotaMb)
            _sandboxFiles.value = storageManager.listFiles(target.id, _currentSubPath.value)
        }
    }

    fun openSandboxFolder(subPath: String) {
        _currentSubPath.value = subPath
        refreshActiveStorage()
    }

    fun createSandboxNote(fileName: String, content: String) {
        val env = activeEnvironment.value ?: return
        viewModelScope.launch {
            storageManager.createSandboxFile(env.id, "documents", fileName, content)
            refreshActiveStorage(env)
            _statusMessage.value = "تم إنشاء الملف داخل الصندوق المعزول"
        }
    }

    fun importFileIntoSandbox(uri: Uri) {
        val env = activeEnvironment.value ?: return
        viewModelScope.launch {
            storageManager.importUriIntoSandbox(env.id, uri, "documents")
                .onSuccess { item ->
                    refreshActiveStorage(env)
                    _statusMessage.value = "تم نسخ ${item.name} داخل بيئة نجم المعزولة (SHA-256 موثق)"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun deleteSandboxFile(relativePath: String) {
        val env = activeEnvironment.value ?: return
        viewModelScope.launch {
            if (storageManager.deleteSandboxFile(env.id, relativePath)) {
                refreshActiveStorage(env)
                _statusMessage.value = "تم حذف الملف من البيئة المعزولة"
            }
        }
    }

    fun saveSafTreeAndCreateIndependentFolder(treeUri: Uri) {
        val env = activeEnvironment.value
        val envName = env?.environmentName ?: "NEGM_Default"
        viewModelScope.launch {
            prefsRepo.setSavedSafTreeUri(treeUri.toString())
            storageManager.createIndependentSafFolder(treeUri, envName)
                .onSuccess { folderName ->
                    loadSafDirectory(treeUri)
                    _statusMessage.value = "تم الوصول للملفات الداخلية وإنشاء مجلد مستقل تماماً: $folderName"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun loadSafDirectory(treeUri: Uri) {
        viewModelScope.launch {
            storageManager.listSafDirectory(treeUri)
                .onSuccess { _safItems.value = it }
        }
    }

    fun createBackup(envId: String) {
        viewModelScope.launch {
            envManager.backupEnvironment(envId)
                .onSuccess { record ->
                    _statusMessage.value = "تم إنشاء نسخة احتياطية موثقة (${record.id})"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun restoreBackup(backupId: String) {
        viewModelScope.launch {
            envManager.restoreEnvironment(backupId)
                .onSuccess { count ->
                    refreshActiveStorage()
                    _statusMessage.value = "تمت استعادة $count ملف مع التحقق الكامل من SHA-256 و Keystore"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun exportBackupToSaf(record: BackupRecord, treeUri: Uri) {
        viewModelScope.launch {
            storageManager.exportBackupToSafUri(record, treeUri)
                .onSuccess { name -> _statusMessage.value = "تم تصدير النسخة $name إلى المجلد المستقل" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun downloadCatalogApp(item: CatalogAppItem) {
        val env = activeEnvironment.value ?: run {
            _statusMessage.value = "أنشئ أو شغّل بيئة معزولة أولاً"
            return
        }
        viewModelScope.launch {
            marketplace.downloadAndVerifyApk(env.id, item).collect { state ->
                _downloadStates.value = _downloadStates.value + (item.id to state)
                if (state is ApkDownloadState.Completed) {
                    refreshActiveStorage(env)
                    _statusMessage.value = "تم تنزيل والتحقق من ${item.name} داخل البيئة المعزولة"
                } else if (state is ApkDownloadState.Failed) {
                    _statusMessage.value = state.error
                }
            }
        }
    }

    fun importLocalApk(uri: Uri) {
        val env = activeEnvironment.value ?: run {
            _statusMessage.value = "أنشئ أو شغّل بيئة معزولة أولاً"
            return
        }
        viewModelScope.launch {
            marketplace.importLocalApkFromSaf(env.id, uri)
                .onSuccess { summary ->
                    refreshActiveStorage(env)
                    _statusMessage.value = "تم فحص وتسجيل الحزمة: $summary"
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun removeWorkspaceApp(appId: String) {
        viewModelScope.launch {
            appManager.removeApp(appId)
            _statusMessage.value = "تمت إزالة التطبيق من قائمة البيئة المعزولة"
        }
    }

    fun setKeepAlive24x7(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setKeepAlive24x7(enabled)
            if (enabled) {
                NegmEnvironmentKeepAliveService.start(getApplication())
                _statusMessage.value = "تم تفعيل وضع المراقبة والإشعارات المستمر 24/7"
            } else {
                NegmEnvironmentKeepAliveService.stop(getApplication())
                _statusMessage.value = "تم إيقاف خدمة الخلفية المستمرة"
            }
        }
    }

    fun setNotificationBridgeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationBridge(enabled)
        }
    }

    fun toggleBridgedPackage(pkg: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.toggleBridgedPackage(pkg, enabled)
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            container.database.notificationLogDao().markAllRead()
        }
    }

    fun clearNotificationLogs() {
        viewModelScope.launch {
            container.database.notificationLogDao().clearAll()
        }
    }

    fun saveGitHubRepo(owner: String, repo: String) {
        viewModelScope.launch {
            prefsRepo.setGitHubRepo(owner, repo)
            _statusMessage.value = "تم حفظ مستودع GitHub: ${owner.trim()}/${repo.trim()}"
            checkGitHubUpdates()
        }
    }

    fun checkGitHubUpdates() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferences.first()
            _releaseCheckState.value = ReleaseCheckState.Checking
            _releaseCheckState.value = releaseService.fetchLatestRelease(
                owner = prefs.githubOwner,
                repo = prefs.githubRepo,
                installedVersion = BuildConfig.VERSION_NAME
            )
        }
    }
}

private suspend fun com.example.virtualization.VirtualEnvironmentManager.updateEnvironment(
    updated: VirtualEnvironment
): Result<Unit> = updateEnvironmentSettings(updated)
