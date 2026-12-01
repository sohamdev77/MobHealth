package com.sohamdev.mobhealth.data.source

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sohamdev.mobhealth.MainActivity
import com.sohamdev.mobhealth.R

object NotificationHelper {

    private const val CHANNEL_ALERTS = "mobhealth_alerts"
    private const val CHANNEL_CHARGING = "mobhealth_charging"

    private const val NOTIF_ID_LOW_BATTERY = 1001
    private const val NOTIF_ID_HIGH_TEMP = 1002
    private const val NOTIF_ID_CHARGING = 1003

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            "Battery & Thermal Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for low battery level or high battery temperature."
        }
        val charging = NotificationChannel(
            CHANNEL_CHARGING,
            "Charging Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Status updates when your device is charging."
        }
        manager.createNotificationChannel(alerts)
        manager.createNotificationChannel(charging)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showLowBatteryAlert(context: Context, level: Int, threshold: Int) {
        postNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            notificationId = NOTIF_ID_LOW_BATTERY,
            title = "Low Battery ($level%)",
            body = "Battery dropped below your $threshold% warning threshold."
        )
    }

    fun showHighTempAlert(context: Context, tempCelsius: Float, threshold: Float) {
        postNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            notificationId = NOTIF_ID_HIGH_TEMP,
            title = "High Battery Temperature (${"%.1f".format(tempCelsius)} °C)",
            body = "Battery temperature exceeded ${"%.1f".format(threshold)} °C. Consider pausing heavy tasks."
        )
    }

    fun showChargingNotification(context: Context, level: Int, sourceLabel: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_CHARGING,
            notificationId = NOTIF_ID_CHARGING,
            title = "Charging via $sourceLabel ($level%)",
            body = "MobHealth is monitoring your active charging session."
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

