package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object NegmNotificationChannels {
    const val CHANNEL_RELAY = "negm_relay_channel"
    const val CHANNEL_KEEPALIVE = "negm_keepalive_channel"
    const val CHANNEL_UPDATES = "negm_updates_channel"

    const val KEEPALIVE_NOTIFICATION_ID = 1001
    const val UPDATE_NOTIFICATION_ID = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val relayChannel = NotificationChannel(
            CHANNEL_RELAY,
            context.getString(R.string.notif_channel_relay_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_relay_desc)
            enableVibration(true)
            setShowBadge(true)
        }

        val keepAliveChannel = NotificationChannel(
            CHANNEL_KEEPALIVE,
            context.getString(R.string.notif_channel_keepalive_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_keepalive_desc)
            setShowBadge(false)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            context.getString(R.string.notif_channel_updates_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_updates_desc)
            enableVibration(true)
            setShowBadge(true)
        }

        nm.createNotificationChannels(listOf(relayChannel, keepAliveChannel, updatesChannel))
    }

    fun postUpdateAvailableNotification(
        context: Context,
        tagName: String,
        downloadUrl: String
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val downloadIntent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val downloadPending = PendingIntent.getActivity(
            context,
            2001,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            2002,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("تحديث جديد متاح لتطبيق نجم ($tagName)")
            .setContentText("اضغط تحديث الآن للانتقال مباشرة إلى رابط تنزيل الإصدار الجديد من GitHub.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPending)
            .addAction(0, "تحديث الآن", downloadPending)
            .build()

        runCatching { nm.notify(UPDATE_NOTIFICATION_ID, notification) }
    }
}
