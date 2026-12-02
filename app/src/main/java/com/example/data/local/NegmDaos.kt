package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VirtualEnvironmentDao {
    @Query("SELECT * FROM virtual_environments ORDER BY lastActiveAt DESC")
    fun observeAll(): Flow<List<VirtualEnvironmentEntity>>

    @Query("SELECT * FROM virtual_environments ORDER BY lastActiveAt DESC")
    suspend fun getAllOnce(): List<VirtualEnvironmentEntity>

    @Query("SELECT * FROM virtual_environments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VirtualEnvironmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VirtualEnvironmentEntity)

    @Query("UPDATE virtual_environments SET status = :status, lastActiveAt = :timestamp WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, timestamp: Long)

    @Query("DELETE FROM virtual_environments WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface VirtualAppDao {
    @Query("SELECT * FROM virtual_apps WHERE environmentId = :envId ORDER BY installedAt DESC")
    fun observeForEnvironment(envId: String): Flow<List<VirtualAppEntity>>

    @Query("SELECT * FROM virtual_apps ORDER BY installedAt DESC")
    fun observeAll(): Flow<List<VirtualAppEntity>>

    @Query("SELECT * FROM virtual_apps WHERE environmentId = :envId")
    suspend fun getForEnvironmentOnce(envId: String): List<VirtualAppEntity>

    @Query("SELECT * FROM virtual_apps WHERE id = :appId LIMIT 1")
    suspend fun getById(appId: String): VirtualAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VirtualAppEntity)

    @Query("UPDATE virtual_apps SET isNotificationBridged = :bridged WHERE id = :appId")
    suspend fun updateNotificationBridge(appId: String, bridged: Boolean)

    @Query("DELETE FROM virtual_apps WHERE id = :appId")
    suspend fun deleteById(appId: String)

    @Query("DELETE FROM virtual_apps WHERE environmentId = :envId")
    suspend fun deleteAllForEnvironment(envId: String)
}

@Dao
interface BackupRecordDao {
    @Query("SELECT * FROM backup_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BackupRecordEntity>>

    @Query("SELECT * FROM backup_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BackupRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BackupRecordEntity)

    @Query("DELETE FROM backup_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<NotificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotificationLogEntity): Long

    @Query("UPDATE notification_logs SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notification_logs")
    suspend fun clearAll()
}

@Dao
interface OperationJournalDao {
    @Query("SELECT * FROM operation_journal WHERE status = 'IN_PROGRESS' ORDER BY startedAt DESC")
    fun observeInProgress(): Flow<List<OperationJournalEntity>>

    @Query("SELECT * FROM operation_journal WHERE status = 'IN_PROGRESS'")
    suspend fun getInProgressOnce(): List<OperationJournalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: OperationJournalEntity)

    @Query("UPDATE operation_journal SET status = :status, details = :details WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, details: String)

    @Query("DELETE FROM operation_journal WHERE id = :id")
    suspend fun deleteById(id: String)
}
