package com.example.virtualization

import com.example.core.model.EngineMode
import com.example.core.model.EnvironmentStatus
import com.example.core.model.VirtualEnvironment
import com.example.core.util.HostInfoProvider
import com.example.storage.VirtualStorageManager

data class EngineCapabilities(
    val engineId: String,
    val engineMode: EngineMode,
    val supportsFullOsVirtualization: Boolean,
    val supportsAppSandboxing: Boolean,
    val supportsStorageIsolation: Boolean,
    val supportsNotificationRelay: Boolean,
    val supportsProfileExperience: Boolean,
    val honestySummary: String
)

interface VirtualizationEngineAdapter {
    val capabilities: EngineCapabilities
    suspend fun prepareEnvironment(env: VirtualEnvironment): Result<Unit>
    suspend fun startEnvironment(env: VirtualEnvironment): Result<EnvironmentStatus>
    suspend fun pauseEnvironment(env: VirtualEnvironment): Result<EnvironmentStatus>
    suspend fun stopEnvironment(env: VirtualEnvironment): Result<EnvironmentStatus>
    suspend fun destroyEnvironment(env: VirtualEnvironment): Result<Unit>
}

/**
 * Genuine Compatibility Workspace Engine:
 * Provides real isolated private directory sandboxing, profile-driven UI workspace,
 * SAF independent storage vaults, Keystore-verified backups, and 24/7 notification bridging.
 * Explicitly declares supportsFullOsVirtualization = false so the user is never misled.
 */
class CompatibilityWorkspaceEngineAdapter(
    private val storageManager: VirtualStorageManager
) : VirtualizationEngineAdapter {

    override val capabilities = EngineCapabilities(
        engineId = "negm_compat_workspace_v1",
        engineMode = EngineMode.COMPATIBILITY_WORKSPACE,
        supportsFullOsVirtualization = false,
        supportsAppSandboxing = false,
        supportsStorageIsolation = true,
        supportsNotificationRelay = true,
        supportsProfileExperience = true,
        honestySummary = "يعمل التطبيق في وضع التوافق المعزول: عزل فعلي للملفات، النسخ الاحتياطي، الواجهة المخصصة، وجسر الإشعارات 24/7. تشغيل نظام أندرويد كامل معزول يتطلب دمج محرك افتراضي أصلي متوافق (AVF / Userland Plugin)."
    )

    override suspend fun prepareEnvironment(env: VirtualEnvironment): Result<Unit> = runCatching {
        storageManager.createVirtualStorage(env.id, env.environmentName)
    }

    override suspend fun startEnvironment(env: VirtualEnvironment): Result<EnvironmentStatus> =
        runCatching {
            storageManager.createVirtualStorage(env.id, env.environmentName)
            EnvironmentStatus.RUNNING
        }

    override suspend fun pauseEnvironment(env: VirtualEnvironment): Result<EnvironmentStatus> =
        runCatching { EnvironmentStatus.PAUSED }

    override suspend fun stopEnvironment(env: VirtualEnvironment): Result<EnvironmentStatus> =
        runCatching { EnvironmentStatus.STOPPED }

    override suspend fun destroyEnvironment(env: VirtualEnvironment): Result<Unit> = runCatching {
        storageManager.deleteEnvironmentStorage(env.id)
    }
}

/**
 * Integration probe for native virtualization engines (e.g., Android Virtualization Framework on API 34+
 * or an external GPL/Apache virtualization engine module).
 */
class NativeVirtualizationHook(private val hostInfoProvider: HostInfoProvider) {
    fun isNativeAvfAvailable(): Boolean =
        hostInfoProvider.collectHostDeviceInfo().hasAndroidVirtualizationFramework

    fun getIntegrationStatusNote(): String {
        return if (isNativeAvfAvailable()) {
            "Host supports android.software.virtualization_framework (AVF). Privileged VM creation still requires system/protected permissions; NEGM runs safely in Compatibility Workspace mode."
        } else {
            "Host does not expose Android Virtualization Framework (AVF). NEGM runs in Compatibility Workspace mode without root."
        }
    }
}
