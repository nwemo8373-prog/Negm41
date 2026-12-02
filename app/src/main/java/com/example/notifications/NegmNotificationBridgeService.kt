package com.example.notifications

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.NegmDatabase
import com.example.data.local.NotificationLogEntity
import com.example.data.preferences.NegmPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NegmNotificationBridgeService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NegmNotificationChannels.ensureChannels(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotif = sbn ?: return
        val pkg = statusBarNotif.packageName ?: return
        // Ignore self notifications and system foreground group summaries to prevent loops
        if (pkg == packageName) return
        if ((statusBarNotif.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = statusBarNotif.notification.extras ?: return
        val origTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val origText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (origTitle.isBlank() && origText.isBlank()) return

        serviceScope.launch {
            val prefs = NegmPreferencesRepository(applicationContext).preferences.first()
            if (!prefs.isNotificationBridgeEnabled) return@launch
            if (pkg !in prefs.bridgedPackages) return@launch

            val db = NegmDatabase.getInstance(applicationContext)
            val envs = db.environmentDao().getAllOnce()
            val activeEnv = envs.firstOrNull { it.id == prefs.activeEnvironmentId }
                ?: envs.firstOrNull { it.status == "RUNNING" }
                ?: envs.firstOrNull()

            val envId = activeEnv?.id ?: "default_negm"
            val envName = activeEnv?.environmentName ?: "نجم"
            val sourceLabel = resolveFriendlyAppName(pkg)

            db.notificationLogDao().insert(
                NotificationLogEntity(
                    sourcePackage = pkg,
                    sourceAppLabel = sourceLabel,
                    environmentId = envId,
                    environmentName = envName,
                    title = origTitle.ifBlank { sourceLabel },
                    message = origText.ifBlank { "رسالة جديدة" },
                    timestamp = System.currentTimeMillis(),
                    isRead = false
                )
            )

            postRelayedNegmNotification(
                envName = envName,
                sourceLabel = sourceLabel,
                origTitle = origTitle,
                origText = origText
            )
        }
    }

    private fun postRelayedNegmNotification(
        envName: String,
        sourceLabel: String,
        origTitle: String,
        origText: String
    ) {
        NegmNotificationChannels.ensureChannels(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            3001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val headerTitle = "نجم [$envName] • رسالة جديدة ($sourceLabel)"
        val bodyText = buildString {
            if (origTitle.isNotBlank()) append(origTitle)
            if (origTitle.isNotBlank() && origText.isNotBlank()) append(": ")
            if (origText.isNotBlank()) append(origText)
        }

        val notif = NotificationCompat.Builder(this, NegmNotificationChannels.CHANNEL_RELAY)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(headerTitle)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        val notifId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(4000)
        runCatching { nm.notify(notifId, notif) }
    }

    private fun resolveFriendlyAppName(pkg: String): String {
        return when (pkg) {
            "com.whatsapp" -> "واتساب"
            "com.whatsapp.w4b" -> "واتساب للأعمال"
            "org.telegram.messenger" -> "تيليجرام"
            "org.thoughtcrime.securesms" -> "سيجنال"
            else -> runCatching {
                val ai = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
