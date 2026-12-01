package com.mobhealth.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mobhealth.app.data.monitor.BatteryMonitor
import com.mobhealth.app.data.repository.MobHealthRepository
import com.mobhealth.app.notifications.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class BatteryMonitoringWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = MobHealthRepository(applicationContext)
        val batteryMonitor = BatteryMonitor(applicationContext)

        val snapshot = batteryMonitor.readCurrentSnapshot()
        repository.recordBatterySnapshot(snapshot, minSampleGapMillis = 60_000L)

        val settings = repository.settingsFlow.first()

        if (settings.chargingNotificationsEnabled && snapshot.isCharging) {
            NotificationHelper.showChargingNotification(
                context = applicationContext,
                level = snapshot.levelPercent,
                source = snapshot.chargingSource.label,
                tempCelsius = snapshot.temperatureCelsius
            )
        }

        if (settings.lowBatteryAlertEnabled &&
            !snapshot.isCharging &&
            snapshot.levelPercent <= settings.lowBatteryThreshold
        ) {
            NotificationHelper.showLowBatteryWarning(
                context = applicationContext,
                level = snapshot.levelPercent
            )
        }

        val temp = snapshot.temperatureCelsius
        if (settings.highTempAlertEnabled &&
            temp != null &&
            temp >= settings.highTempThresholdCelsius
        ) {
            NotificationHelper.showHighTemperatureWarning(
                context = applicationContext,
                tempCelsius = temp
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "mobhealth_battery_monitoring"

        fun schedule(context: Context, intervalMinutes: Int, enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (!enabled) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val interval = intervalMinutes.coerceAtLeast(15).toLong()
            val request = PeriodicWorkRequestBuilder<BatteryMonitoringWorker>(
                interval,
                TimeUnit.MINUTES
            ).build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
