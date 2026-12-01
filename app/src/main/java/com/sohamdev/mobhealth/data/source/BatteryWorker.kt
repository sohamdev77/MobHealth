package com.sohamdev.mobhealth.data.source

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sohamdev.mobhealth.domain.model.BatteryReading
import java.util.concurrent.TimeUnit

class BatteryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val batteryMonitor = BatteryMonitor(applicationContext)
        val dataStore = HistoryDataStore(applicationContext)
        val info = batteryMonitor.readSnapshot()
        val settings = dataStore.getSettingsOnce()

        dataStore.appendReading(
            BatteryReading(
                timestampMs = info.timestampMs,
                levelPercent = info.levelPercent,
                temperatureCelsius = info.temperatureCelsius,
                voltageMillivolts = info.voltageMillivolts,
                isCharging = info.isCharging,
                chargingSource = info.chargingSource,
                currentNowMicroAmps = info.currentNowMicroAmps
            )
        )

        if (settings.lowBatteryWarningEnabled &&
            !info.isCharging &&
            info.levelPercent <= settings.lowBatteryThreshold
        ) {
            NotificationHelper.showLowBatteryAlert(
                applicationContext,
                info.levelPercent,
                settings.lowBatteryThreshold
            )
        }

        val temp = info.temperatureCelsius
        if (settings.highTempWarningEnabled &&
            temp != null &&
            temp >= settings.highTempThresholdCelsius
        ) {
            NotificationHelper.showHighTempAlert(
                applicationContext,
                temp,
                settings.highTempThresholdCelsius
            )
        }

        if (settings.chargingNotificationsEnabled && info.isCharging) {
            NotificationHelper.showChargingNotification(
                applicationContext,
                info.levelPercent,
                info.chargingSource.label
            )
        }

        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "mobhealth_periodic_battery_monitor"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BatteryWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

