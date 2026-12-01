package com.mobhealth.app.notifications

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
import com.mobhealth.app.MainActivity
import com.mobhealth.app.R

object NotificationHelper {

    const val CHANNEL_CHARGING = "mobhealth_charging"
    const val CHANNEL_ALERTS = "mobhealth_alerts"

    private const val ID_CHARGING = 1001
    private const val ID_LOW_BATTERY = 1002
    private const val ID_HIGH_TEMP = 1003

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val chargingChannel = NotificationChannel(
            CHANNEL_CHARGING,
            "Charging Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Displays live charging status updates when enabled."
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Battery & Thermal Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Warns when battery level is critically low or temperature exceeds threshold."
        }

        manager.createNotificationChannel(chargingChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showChargingNotification(context: Context, level: Int, source: String, tempCelsius: Float?) {
        if (!hasNotificationPermission(context)) return
        val tempText = tempCelsius?.let { " • ${"%.1f".format(it)}°C" } ?: ""
        val text = "Charging via $source ($level%$tempText)"
        postNotification(
            context = context,
            channelId = CHANNEL_CHARGING,
            notificationId = ID_CHARGING,
            title = "MobHealth Charging Monitor",
            body = text,
            priority = NotificationCompat.PRIORITY_LOW
        )
    }

    fun showLowBatteryWarning(context: Context, level: Int) {
        if (!hasNotificationPermission(context)) return
        postNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            notificationId = ID_LOW_BATTERY,
            title = "Low Battery Warning ($level%)",
            body = "Battery level has dropped to $level%. Connect a charger soon.",
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun showHighTemperatureWarning(context: Context, tempCelsius: Float) {
        if (!hasNotificationPermission(context)) return
        postNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            notificationId = ID_HIGH_TEMP,
            title = "High Battery Temperature (${"%.1f".format(tempCelsius)}°C)",
            body = "Battery temperature is elevated. Consider unplugging or resting the device.",
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        priority: Int
    ) {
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
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
