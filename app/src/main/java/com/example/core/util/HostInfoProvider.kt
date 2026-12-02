package com.example.core.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import com.example.core.model.HostDeviceInfo

class HostInfoProvider(private val context: Context) {

    fun collectHostDeviceInfo(): HostDeviceInfo {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val freeBytes = statFs.availableBlocksLong * statFs.blockSizeLong

        return HostDeviceInfo(
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            internalFreeBytes = freeBytes,
            internalTotalBytes = totalBytes,
            hasGooglePlayServices = isPackageInstalled("com.google.android.gms"),
            hasPlayStoreApp = isPackageInstalled("com.android.vending"),
            hasAndroidVirtualizationFramework = hasVirtualizationFeature(),
            isNotificationListenerEnabled = isNotificationListenerEnabled(),
            isBatteryOptimizationIgnored = isIgnoringBatteryOptimizations()
        )
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasVirtualizationFeature(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.packageManager.hasSystemFeature("android.software.virtualization_framework")
        } else {
            false
        }
    }

    fun isNotificationListenerEnabled(): Boolean {
        return try {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val expectedComponent = ComponentName(
                context.packageName,
                "com.example.notifications.NegmNotificationBridgeService"
            ).flattenToString()
            enabledListeners.contains(expectedComponent) ||
                enabledListeners.contains(context.packageName)
        } catch (_: Throwable) {
            false
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        } catch (_: Throwable) {
            false
        }
    }
}
