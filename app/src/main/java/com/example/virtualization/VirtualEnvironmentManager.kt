package com.example.virtualization

import com.example.core.model.BackupRecord
import com.example.core.model.DeviceProfileCatalog
import com.example.core.model.EnvironmentStatus
import com.example.core.model.InterfaceThemeMode
import com.example.core.model.OperationJournalEntry
import com.example.core.model.VirtualEnvironment
import com.example.core.security.KeystoreCryptoManager
import com.example.data.local.BackupRecordDao
import com.example.data.local.BackupRecordEntity
import com.example.data.local.OperationJournalDao
import com.example.data.local.OperationJournalEntity
import com.example.data.local.VirtualAppDao
import com.example.data.local.VirtualEnvironmentDao
import com.example.data.local.VirtualEnvironmentEntity
import com.example.storage.VirtualStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class VirtualEnvironmentManager(
    private val environmentDao: VirtualEnvironmentDao,
    private val appDao: VirtualAppDao,
    private val backupDao: BackupRecordDao,
    private val journalDao: OperationJournalDao,
    private val storageManager: VirtualStorageManager,
    private val engineAdapter: VirtualizationEngineAdapter,
    private val cryptoManager: KeystoreCryptoManager
) {
    val environments: Flow<List<VirtualEnvironment>> =
        environmentDao.observeAll().map { list -> list.map { it.toDomain() } }

    val backups: Flow<List<BackupRecord>> =
        backupDao.observeAll().map { list -> list.map { it.toDomain() } }

    val interruptedOperations: Flow<List<OperationJournalEntry>> =
        journalDao.observeInProgress().map { list -> list.map { it.toDomain() } }

    fun getEngineCapabilities(): EngineCapabilities = engineAdapter.capabilities

    suspend fun createEnvironment(
        environmentName: String,
        displayName: String,
        profileId: String,
        resolution: String? = null,
        densityDpi: Int? = null,
        language: String = "ar",
        region: String = "EG",
        timeZone: String = "Africa/Cairo",
        themeMode: InterfaceThemeMode = InterfaceThemeMode.CRIMSON_OBSIDIAN,
        storageQuotaMb: Long? = null
    ): Result<VirtualEnvironment> = runCatching {
        val profile = DeviceProfileCatalog.findById(profileId)
        val quota = storageQuotaMb ?: profile.defaultStorageQuotaMb
        val validationError = cryptoManager.validateEnvironmentInput(environmentName, displayName, quota)
        if (validationError != null) throw IllegalArgumentException(validationError)

        val now = System.currentTimeMillis()
        val envId = "env_${UUID.randomUUID().toString().take(8)}"
        val opId = "op_${UUID.randomUUID().toString().take(8)}"

        journalDao.upsert(
            OperationJournalEntity(
                id = opId,
                operationType = "CREATE_ENVIRONMENT",
                targetEnvId = envId,
                status = "IN_PROGRESS",
                startedAt = now,
                details = "Creating isolated environment $environmentName"
            )
        )

        val env = VirtualEnvironment(
            id = envId,
            environmentName = cryptoManager.sanitizeName(environmentName, 36),
            displayName = cryptoManager.sanitizeName(displayName, 36),
            profileId = profile.id,
            resolution = resolution?.takeIf { it.isNotBlank() } ?: profile.defaultResolution,
            densityDpi = densityDpi ?: profile.defaultDensityDpi,
            language = language.ifBlank { "ar" },
            region = region.ifBlank { "EG" },
            timeZone = timeZone.ifBlank { "UTC" },
            themeMode = themeMode,
            storageQuotaMb = quota,
            status = EnvironmentStatus.CREATED,
            engineMode = engineAdapter.capabilities.engineMode,
            createdAt = now,
            lastActiveAt = now
        )

        engineAdapter.prepareEnvironment(env).getOrThrow()
        environmentDao.upsert(VirtualEnvironmentEntity.fromDomain(env))
        journalDao.updateStatus(opId, "COMPLETED", "Created $envId")
        env
    }

    suspend fun startEnvironment(envId: String): Result<EnvironmentStatus> = runCatching {
        val existing = environmentDao.getById(envId)?.toDomain()
            ?: error("البيئة غير موجودة")
        // Pause any other currently running environment to keep single active workspace clarity
        environmentDao.getAllOnce()
            .filter { it.id != envId && it.status == EnvironmentStatus.RUNNING.name }
            .forEach { other ->
                environmentDao.updateStatus(other.id, EnvironmentStatus.PAUSED.name, System.currentTimeMillis())
            }

        val newStatus = engineAdapter.startEnvironment(existing).getOrThrow()
        environmentDao.updateStatus(envId, newStatus.name, System.currentTimeMillis())
        newStatus
    }

    suspend fun pauseEnvironment(envId: String): Result<EnvironmentStatus> = runCatching {
        val existing = environmentDao.getById(envId)?.toDomain()
            ?: error("البيئة غير موجودة")
        val newStatus = engineAdapter.pauseEnvironment(existing).getOrThrow()
        environmentDao.updateStatus(envId, newStatus.name, System.currentTimeMillis())
        newStatus
    }

    suspend fun stopEnvironment(envId: String): Result<EnvironmentStatus> = runCatching {
        val existing = environmentDao.getById(envId)?.toDomain()
            ?: error("البيئة غير موجودة")
        val newStatus = engineAdapter.stopEnvironment(existing).getOrThrow()
        environmentDao.updateStatus(envId, newStatus.name, System.currentTimeMillis())
        newStatus
    }

    suspend fun restartEnvironment(envId: String): Result<EnvironmentStatus> = runCatching {
        stopEnvironment(envId).getOrThrow()
        startEnvironment(envId).getOrThrow()
    }

    suspend fun updateEnvironmentSettings(updated: VirtualEnvironment): Result<Unit> = runCatching {
        val validationError = cryptoManager.validateEnvironmentInput(
            updated.environmentName,
            updated.displayName,
            updated.storageQuotaMb
        )
        if (validationError != null) throw IllegalArgumentException(validationError)
        environmentDao.upsert(VirtualEnvironmentEntity.fromDomain(updated))
    }

    suspend fun deleteEnvironment(envId: String): Result<Unit> = runCatching {
        val existing = environmentDao.getById(envId)?.toDomain()
            ?: error("البيئة غير موجودة")
        val opId = "op_${UUID.randomUUID().toString().take(8)}"
        journalDao.upsert(
            OperationJournalEntity(
                id = opId,
                operationType = "DELETE_ENVIRONMENT",
                targetEnvId = envId,
                status = "IN_PROGRESS",
                startedAt = System.currentTimeMillis(),
                details = "Deleting isolated workspace ${existing.environmentName}"
            )
        )
        engineAdapter.destroyEnvironment(existing).getOrThrow()
        appDao.deleteAllForEnvironment(envId)
        environmentDao.deleteById(envId)
        journalDao.updateStatus(opId, "COMPLETED", "Deleted $envId")
    }

    suspend fun backupEnvironment(envId: String): Result<BackupRecord> = runCatching {
        val existing = environmentDao.getById(envId)?.toDomain()
            ?: error("البيئة غير موجودة")
        val opId = "op_${UUID.randomUUID().toString().take(8)}"
        journalDao.upsert(
            OperationJournalEntity(
                id = opId,
                operationType = "BACKUP_ENVIRONMENT",
                targetEnvId = envId,
                status = "IN_PROGRESS",
                startedAt = System.currentTimeMillis(),
                details = "Archiving ${existing.environmentName}"
            )
        )
        val record = storageManager.backupFiles(existing.id, existing.environmentName).getOrThrow()
        backupDao.upsert(BackupRecordEntity.fromDomain(record))
        journalDao.updateStatus(opId, "COMPLETED", "Backup ${record.id} created")
        record
    }

    suspend fun restoreEnvironment(backupId: String): Result<Int> = runCatching {
        val record = backupDao.getById(backupId)?.toDomain()
            ?: error("سجل النسخة الاحتياطية غير موجود")
        val opId = "op_${UUID.randomUUID().toString().take(8)}"
        journalDao.upsert(
            OperationJournalEntity(
                id = opId,
                operationType = "RESTORE_ENVIRONMENT",
                targetEnvId = record.environmentId,
                status = "IN_PROGRESS",
                startedAt = System.currentTimeMillis(),
                details = "Restoring ${record.environmentName}"
            )
        )
        val count = storageManager.restoreFiles(record).getOrThrow()
        // Ensure environment row exists if it had been deleted before restore
        if (environmentDao.getById(record.environmentId) == null) {
            val defaultProfile = DeviceProfileCatalog.presets.first()
            environmentDao.upsert(
                VirtualEnvironmentEntity(
                    id = record.environmentId,
                    environmentName = record.environmentName,
                    displayName = record.environmentName,
                    profileId = defaultProfile.id,
                    resolution = defaultProfile.defaultResolution,
                    densityDpi = defaultProfile.defaultDensityDpi,
                    language = "ar",
                    region = "EG",
                    timeZone = "Africa/Cairo",
                    themeMode = InterfaceThemeMode.CRIMSON_OBSIDIAN.name,
                    storageQuotaMb = defaultProfile.defaultStorageQuotaMb,
                    status = EnvironmentStatus.STOPPED.name,
                    engineMode = engineAdapter.capabilities.engineMode.name,
                    createdAt = System.currentTimeMillis(),
                    lastActiveAt = System.currentTimeMillis()
                )
            )
        }
        journalDao.updateStatus(opId, "COMPLETED", "Restored $count files")
        count
    }

    suspend fun getEnvironmentStatus(envId: String): EnvironmentStatus? {
        return environmentDao.getById(envId)?.toDomain()?.status
    }

    suspend fun recoverInterruptedOperations(): Int {
        val pending = journalDao.getInProgressOnce()
        var recovered = 0
        pending.forEach { op ->
            when (op.operationType) {
                "CREATE_ENVIRONMENT" -> {
                    val env = environmentDao.getById(op.targetEnvId)
                    if (env == null) {
                        storageManager.deleteEnvironmentStorage(op.targetEnvId)
                    } else {
                        storageManager.createVirtualStorage(env.id, env.environmentName)
                    }
                    journalDao.updateStatus(op.id, "RECOVERED", "Cleaned partial creation")
                    recovered++
                }
                "DELETE_ENVIRONMENT" -> {
                    storageManager.deleteEnvironmentStorage(op.targetEnvId)
                    appDao.deleteAllForEnvironment(op.targetEnvId)
                    environmentDao.deleteById(op.targetEnvId)
                    journalDao.updateStatus(op.id, "RECOVERED", "Completed interrupted deletion")
                    recovered++
                }
                else -> {
                    journalDao.updateStatus(op.id, "RECOVERED", "Marked interrupted operation safe")
                    recovered++
                }
            }
        }
        return recovered
    }
}
