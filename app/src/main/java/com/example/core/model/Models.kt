package com.example.core.model

import kotlinx.serialization.Serializable

enum class EnvironmentStatus {
    CREATED,
    RUNNING,
    PAUSED,
    STOPPED
}

enum class EngineMode(val labelAr: String, val labelEn: String, val isFullOsVirtualization: Boolean) {
    COMPATIBILITY_WORKSPACE(
        labelAr = "وضع التوافق المعزول (Workspace Mode)",
        labelEn = "Isolated Compatibility Workspace",
        isFullOsVirtualization = false
    ),
    NATIVE_VIRTUALIZATION_ENGINE(
        labelAr = "محرك افتراضي أصلي (Native Engine)",
        labelEn = "Native Virtualization Engine",
        isFullOsVirtualization = true
    )
}

enum class InterfaceThemeMode(val displayName: String) {
    CRIMSON_OBSIDIAN("Obsidian & Crimson"),
    GRAPHITE_STEALTH("Graphite Stealth"),
    AMOLED_PURE("AMOLED Pure Black")
}

@Serializable
data class DeviceProfilePreset(
    val id: String,
    val name: String,
    val manufacturer: String,
    val defaultResolution: String,
    val defaultDensityDpi: Int,
    val defaultStorageQuotaMb: Long,
    val accentHex: Long,
    val formFactorNote: String
)

object DeviceProfileCatalog {
    val presets: List<DeviceProfilePreset> = listOf(
        DeviceProfilePreset(
            id = "samsung_s20_ultra",
            name = "Samsung Galaxy S20 Ultra",
            manufacturer = "Samsung Profile",
            defaultResolution = "1440 x 3200",
            defaultDensityDpi = 511,
            defaultStorageQuotaMb = 4096L,
            accentHex = 0xFFE11D48,
            formFactorNote = "6.9\" WQHD+ Experience Profile"
        ),
        DeviceProfilePreset(
            id = "samsung_s24_ultra",
            name = "Samsung Galaxy S24 Ultra",
            manufacturer = "Samsung Profile",
            defaultResolution = "1440 x 3120",
            defaultDensityDpi = 505,
            defaultStorageQuotaMb = 8192L,
            accentHex = 0xFFDC2626,
            formFactorNote = "6.8\" QHD+ Titanium Experience Profile"
        ),
        DeviceProfilePreset(
            id = "samsung_s25_ultra",
            name = "Samsung Galaxy S25 Ultra",
            manufacturer = "Samsung Profile",
            defaultResolution = "1440 x 3120",
            defaultDensityDpi = 500,
            defaultStorageQuotaMb = 12288L,
            accentHex = 0xFFF43F5E,
            formFactorNote = "6.9\" Next-Gen Experience Profile"
        ),
        DeviceProfilePreset(
            id = "pixel_8_pro",
            name = "Google Pixel 8 Pro",
            manufacturer = "Google Profile",
            defaultResolution = "1344 x 2992",
            defaultDensityDpi = 489,
            defaultStorageQuotaMb = 6144L,
            accentHex = 0xFFEF4444,
            formFactorNote = "6.7\" Super Actua Experience Profile"
        ),
        DeviceProfilePreset(
            id = "pixel_9_pro",
            name = "Google Pixel 9 Pro",
            manufacturer = "Google Profile",
            defaultResolution = "1280 x 2856",
            defaultDensityDpi = 495,
            defaultStorageQuotaMb = 8192L,
            accentHex = 0xFFE11D48,
            formFactorNote = "6.3\" Pro Compact Experience Profile"
        ),
        DeviceProfilePreset(
            id = "generic_android",
            name = "Generic Android Device",
            manufacturer = "AOSP Profile",
            defaultResolution = "1080 x 2400",
            defaultDensityDpi = 420,
            defaultStorageQuotaMb = 2048L,
            accentHex = 0xFFFB7185,
            formFactorNote = "Standard 1080p Compatibility Profile"
        )
    )

    fun findById(id: String): DeviceProfilePreset =
        presets.firstOrNull { it.id == id } ?: presets.last()
}

data class VirtualEnvironment(
    val id: String,
    val environmentName: String,
    val displayName: String,
    val profileId: String,
    val resolution: String,
    val densityDpi: Int,
    val language: String,
    val region: String,
    val timeZone: String,
    val themeMode: InterfaceThemeMode,
    val storageQuotaMb: Long,
    val status: EnvironmentStatus,
    val engineMode: EngineMode,
    val createdAt: Long,
    val lastActiveAt: Long
)

data class HostDeviceInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val primaryAbi: String,
    val internalFreeBytes: Long,
    val internalTotalBytes: Long,
    val hasGooglePlayServices: Boolean,
    val hasPlayStoreApp: Boolean,
    val hasAndroidVirtualizationFramework: Boolean,
    val isNotificationListenerEnabled: Boolean,
    val isBatteryOptimizationIgnored: Boolean
)

data class VirtualAppInfo(
    val id: String,
    val environmentId: String,
    val packageName: String,
    val appName: String,
    val versionName: String,
    val sourceType: String,
    val sizeBytes: Long,
    val sha256: String,
    val permissions: List<String>,
    val installedAt: Long,
    val isNotificationBridged: Boolean
)

data class VirtualFileItem(
    val name: String,
    val absolutePath: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val sha256: String = ""
)

data class StorageInspection(
    val environmentId: String,
    val rootPath: String,
    val usedBytes: Long,
    val quotaBytes: Long,
    val fileCount: Int,
    val categoryBreakdownBytes: Map<String, Long>
)

data class BackupRecord(
    val id: String,
    val environmentId: String,
    val environmentName: String,
    val archivePath: String,
    val sizeBytes: Long,
    val sha256: String,
    val hmacSignature: String,
    val keystoreBacked: Boolean,
    val createdAt: Long,
    val status: String
)

data class OperationJournalEntry(
    val id: String,
    val operationType: String,
    val targetEnvId: String,
    val status: String,
    val startedAt: Long,
    val details: String
)

data class NotificationRelayItem(
    val id: Long = 0,
    val sourcePackage: String,
    val sourceAppLabel: String,
    val environmentId: String,
    val environmentName: String,
    val title: String,
    val message: String,
    val timestamp: Long,
    val isRead: Boolean = false
)

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelog: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val apkSizeBytes: Long?,
    val isNewerThanInstalled: Boolean
)

sealed interface ReleaseCheckState {
    data object Idle : ReleaseCheckState
    data object Checking : ReleaseCheckState
    data class UpdateAvailable(val release: GitHubReleaseInfo) : ReleaseCheckState
    data class UpToDate(val release: GitHubReleaseInfo) : ReleaseCheckState
    data class NoPublishedRelease(val repoSlug: String) : ReleaseCheckState
    data class NotConfigured(val message: String) : ReleaseCheckState
    data class Error(val message: String) : ReleaseCheckState
}

data class CatalogAppItem(
    val id: String,
    val name: String,
    val packageName: String,
    val versionName: String,
    val category: String,
    val license: String,
    val minSdk: Int,
    val description: String,
    val officialStoreUrl: String,
    val directApkUrl: String?,
    val expectedSha256: String?,
    val estimatedSizeBytes: Long
)

data class SafDocumentItem(
    val name: String,
    val uriString: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val mimeType: String?
)
