package com.example.virtualization

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.core.model.VirtualAppInfo
import com.example.core.security.KeystoreCryptoManager
import com.example.data.local.VirtualAppDao
import com.example.data.local.VirtualAppEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class VirtualAppManager(
    private val context: Context,
    private val appDao: VirtualAppDao,
    private val cryptoManager: KeystoreCryptoManager
) {
    fun listInstalledApps(envId: String): Flow<List<VirtualAppInfo>> =
        appDao.observeForEnvironment(envId).map { list -> list.map { it.toDomain() } }

    fun listAllApps(): Flow<List<VirtualAppInfo>> =
        appDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun inspectApp(appId: String): VirtualAppInfo? =
        appDao.getById(appId)?.toDomain()

    suspend fun removeApp(appId: String) {
        appDao.deleteById(appId)
    }

    suspend fun toggleAppNotificationBridge(appId: String, bridged: Boolean) {
        appDao.updateNotificationBridge(appId, bridged)
    }

    suspend fun inspectAppPermissions(packageName: String): List<String> =
        withContext(Dispatchers.IO) {
            try {
                val flags = PackageManager.GET_PERMISSIONS
                val pkgInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(flags.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(packageName, flags)
                }
                pkgInfo.requestedPermissions?.toList() ?: emptyList()
            } catch (_: Throwable) {
                emptyList()
            }
        }

    suspend fun inspectApkArchive(apkFile: File): VirtualAppInfo? = withContext(Dispatchers.IO) {
        if (!apkFile.exists()) return@withContext null
        try {
            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            }
            val sha256 = cryptoManager.computeSha256(apkFile)
            val appName = pkgInfo?.applicationInfo?.let {
                it.sourceDir = apkFile.absolutePath
                it.publicSourceDir = apkFile.absolutePath
                pm.getApplicationLabel(it).toString()
            } ?: apkFile.nameWithoutExtension

            VirtualAppInfo(
                id = "apk_${UUID.randomUUID().toString().take(8)}",
                environmentId = "",
                packageName = pkgInfo?.packageName ?: "unknown.package",
                appName = appName,
                versionName = pkgInfo?.versionName ?: "1.0",
                sourceType = "LOCAL_APK_VERIFIED",
                sizeBytes = apkFile.length(),
                sha256 = sha256,
                permissions = pkgInfo?.requestedPermissions?.toList() ?: emptyList(),
                installedAt = System.currentTimeMillis(),
                isNotificationBridged = false
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun registerAppInEnvironment(
        envId: String,
        packageName: String,
        appName: String,
        versionName: String,
        sourceType: String,
        sizeBytes: Long,
        sha256: String,
        permissions: List<String>,
        isNotificationBridged: Boolean
    ): VirtualAppInfo {
        val entity = VirtualAppEntity(
            id = "vapp_${UUID.randomUUID().toString().take(8)}",
            environmentId = envId,
            packageName = packageName,
            appName = appName,
            versionName = versionName,
            sourceType = sourceType,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            permissionsCsv = permissions.joinToString("|"),
            installedAt = System.currentTimeMillis(),
            isNotificationBridged = isNotificationBridged
        )
        appDao.upsert(entity)
        return entity.toDomain()
    }
}
