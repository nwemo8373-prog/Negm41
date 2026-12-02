package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VirtualEnvironmentEntity::class,
        VirtualAppEntity::class,
        BackupRecordEntity::class,
        NotificationLogEntity::class,
        OperationJournalEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NegmDatabase : RoomDatabase() {
    abstract fun environmentDao(): VirtualEnvironmentDao
    abstract fun appDao(): VirtualAppDao
    abstract fun backupDao(): BackupRecordDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun operationJournalDao(): OperationJournalDao

    companion object {
        @Volatile
        private var INSTANCE: NegmDatabase? = null

        fun getInstance(context: Context): NegmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NegmDatabase::class.java,
                    "negm_isolated_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
