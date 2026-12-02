package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.model.BackupRecord
import com.example.core.model.EngineMode
import com.example.core.model.EnvironmentStatus
import com.example.core.model.InterfaceThemeMode
import com.example.core.model.NotificationRelayItem
import com.example.core.model.OperationJournalEntry
import com.example.core.model.VirtualAppInfo
import com.example.core.model.VirtualEnvironment

@Entity(tableName = "virtual_environments")
data class VirtualEnvironmentEntity(
    @PrimaryKey val id: String,
    val environmentName: String,
    val displayName: String,
    val profileId: String,
    val resolution: String,
    val densityDpi: Int,
    val language: String,
    val region: String,
    val timeZone: String,
    val themeMode: String,
    val storageQuotaMb: Long,
    val status: String,
    val engineMode: String,
    val createdAt: Long,
    val lastActiveAt: Long
) {
    fun toDomain(): VirtualEnvironment = VirtualEnvironment(
        id = id,
        environmentName = environmentName,
        displayName = displayName,
        profileId = profileId,
        resolution = resolution,
        densityDpi = densityDpi,
        language = language,
        region = region,
        timeZone = timeZone,
        themeMode = InterfaceThemeMode.entries.firstOrNull { it.name == themeMode }
            ?: InterfaceThemeMode.CRIMSON_OBSIDIAN,
        storageQuotaMb = storageQuotaMb,
        status = EnvironmentStatus.entries.firstOrNull { it.name == status }
            ?: EnvironmentStatus.STOPPED,
        engineMode = EngineMode.entries.firstOrNull { it.name == engineMode }
            ?: EngineMode.COMPATIBILITY_WORKSPACE,
        createdAt = createdAt,
        lastActiveAt = lastActiveAt
    )

    companion object {
        fun fromDomain(env: VirtualEnvironment) = VirtualEnvironmentEntity(
            id = env.id,
            environmentName = env.environmentName,
            displayName = env.displayName,
            profileId = env.profileId,
            resolution = env.resolution,
            densityDpi = env.densityDpi,
            language = env.language,
            region = env.region,
            timeZone = env.timeZone,
            themeMode = env.themeMode.name,
            storageQuotaMb = env.storageQuotaMb,
            status = env.status.name,
            engineMode = env.engineMode.name,
            createdAt = env.createdAt,
            lastActiveAt = env.lastActiveAt
        )
    }
}

@Entity(tableName = "virtual_apps")
data class VirtualAppEntity(
    @PrimaryKey val id: String,
    val environmentId: String,
    val packageName: String,
    val appName: String,
    val versionName: String,
    val sourceType: String,
    val sizeBytes: Long,
    val sha256: String,
    val permissionsCsv: String,
    val installedAt: Long,
    val isNotificationBridged: Boolean
) {
    fun toDomain(): VirtualAppInfo = VirtualAppInfo(
        id = id,
        environmentId = environmentId,
        packageName = packageName,
        appName = appName,
        versionName = versionName,
        sourceType = sourceType,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        permissions = if (permissionsCsv.isBlank()) emptyList() else permissionsCsv.split("|"),
        installedAt = installedAt,
        isNotificationBridged = isNotificationBridged
    )

    companion object {
        fun fromDomain(app: VirtualAppInfo) = VirtualAppEntity(
            id = app.id,
            environmentId = app.environmentId,
            packageName = app.packageName,
            appName = app.appName,
            versionName = app.versionName,
            sourceType = app.sourceType,
            sizeBytes = app.sizeBytes,
            sha256 = app.sha256,
            permissionsCsv = app.permissions.joinToString("|"),
            installedAt = app.installedAt,
            isNotificationBridged = app.isNotificationBridged
        )
    }
}

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey val id: String,
    val environmentId: String,
    val environmentName: String,
    val archivePath: String,
    val sizeBytes: Long,
    val sha256: String,
    val hmacSignature: String,
    val keystoreBacked: Boolean,
    val createdAt: Long,
    val status: String
) {
    fun toDomain(): BackupRecord = BackupRecord(
        id = id,
        environmentId = environmentId,
        environmentName = environmentName,
        archivePath = archivePath,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        hmacSignature = hmacSignature,
        keystoreBacked = keystoreBacked,
        createdAt = createdAt,
        status = status
    )

    companion object {
        fun fromDomain(record: BackupRecord) = BackupRecordEntity(
            id = record.id,
            environmentId = record.environmentId,
            environmentName = record.environmentName,
            archivePath = record.archivePath,
            sizeBytes = record.sizeBytes,
            sha256 = record.sha256,
            hmacSignature = record.hmacSignature,
            keystoreBacked = record.keystoreBacked,
            createdAt = record.createdAt,
            status = record.status
        )
    }
}

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourcePackage: String,
    val sourceAppLabel: String,
    val environmentId: String,
    val environmentName: String,
    val title: String,
    val message: String,
    val timestamp: Long,
    val isRead: Boolean
) {
    fun toDomain(): NotificationRelayItem = NotificationRelayItem(
        id = id,
        sourcePackage = sourcePackage,
        sourceAppLabel = sourceAppLabel,
        environmentId = environmentId,
        environmentName = environmentName,
        title = title,
        message = message,
        timestamp = timestamp,
        isRead = isRead
    )
}

@Entity(tableName = "operation_journal")
data class OperationJournalEntity(
    @PrimaryKey val id: String,
    val operationType: String,
    val targetEnvId: String,
    val status: String,
    val startedAt: Long,
    val details: String
) {
    fun toDomain(): OperationJournalEntry = OperationJournalEntry(
        id = id,
        operationType = operationType,
        targetEnvId = targetEnvId,
        status = status,
        startedAt = startedAt,
        details = details
    )
}
