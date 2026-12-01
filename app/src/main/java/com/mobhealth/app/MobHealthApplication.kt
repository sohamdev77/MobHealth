package com.mobhealth.app

import android.app.Application
import com.mobhealth.app.data.monitor.BatteryMonitor
import com.mobhealth.app.data.monitor.SystemMonitor
import com.mobhealth.app.data.repository.MobHealthRepository
import com.mobhealth.app.notifications.NotificationHelper
import com.mobhealth.app.worker.BatteryMonitoringWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MobHealthApplication : Application() {

    val repository: MobHealthRepository by lazy { MobHealthRepository(this) }
    val batteryMonitor: BatteryMonitor by lazy { BatteryMonitor(this) }
    val systemMonitor: SystemMonitor by lazy { SystemMonitor(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)

        appScope.launch {
            val settings = repository.settingsFlow.first()
            BatteryMonitoringWorker.schedule(
                context = this@MobHealthApplication,
                intervalMinutes = settings.monitoringIntervalMinutes,
                enabled = settings.backgroundMonitoringEnabled
            )
        }
    }
}
