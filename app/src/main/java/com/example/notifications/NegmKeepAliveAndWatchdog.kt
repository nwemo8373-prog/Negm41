package com.example.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.core.model.ReleaseCheckState
import com.example.data.preferences.NegmPreferencesRepository
import com.example.updater.GitHubReleaseService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class NegmEnvironmentKeepAliveService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        NegmNotificationChannels.ensureChannels(this)
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, NegmEnvironmentKeepAliveService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, NegmNotificationChannels.CHANNEL_KEEPALIVE)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("نجم بيئة معزولة • نشط 24/7")
            .setContentText("جسر الإشعارات ومراقبة تحديثات GitHub يعملان باستمرار في الخلفية.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pending)
            .addAction(0, "إيقاف المراقبة", stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NegmNotificationChannels.KEEPALIVE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NegmNotificationChannels.KEEPALIVE_NOTIFICATION_ID, notification)
        }

        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.example.negm.ACTION_STOP_KEEPALIVE"

        fun start(context: Context) {
            val intent = Intent(context, NegmEnvironmentKeepAliveService::class.java)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, NegmEnvironmentKeepAliveService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}

class NegmWatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsRepo = NegmPreferencesRepository(applicationContext)
        val prefs = prefsRepo.preferences.first()

        if (prefs.isKeepAlive24x7Enabled) {
            NegmEnvironmentKeepAliveService.start(applicationContext)
        }

        val releaseService = GitHubReleaseService()
        val state = releaseService.fetchLatestRelease(prefs.githubOwner, prefs.githubRepo)
        if (state is ReleaseCheckState.UpdateAvailable) {
            val release = state.release
            if (prefs.lastNotifiedReleaseTag != release.tagName) {
                val targetUrl = release.apkDownloadUrl ?: release.htmlUrl
                NegmNotificationChannels.postUpdateAvailableNotification(
                    context = applicationContext,
                    tagName = release.tagName,
                    downloadUrl = targetUrl
                )
                prefsRepo.setLastNotifiedReleaseTag(release.tagName)
            }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "negm_24_7_watchdog"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()

            val request = PeriodicWorkRequestBuilder<NegmWatchdogWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = NegmPreferencesRepository(context).preferences.first()
                NegmWatchdogWorker.schedule(context)
                if (prefs.isKeepAlive24x7Enabled) {
                    NegmEnvironmentKeepAliveService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
