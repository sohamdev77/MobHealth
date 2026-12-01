package com.sohamdev.mobhealth

import android.app.Application
import com.sohamdev.mobhealth.data.repository.MobHealthRepository
import com.sohamdev.mobhealth.data.source.BatteryMonitor
import com.sohamdev.mobhealth.data.source.BatteryWorker
import com.sohamdev.mobhealth.data.source.DeviceSystemMonitor
import com.sohamdev.mobhealth.data.source.HistoryDataStore
import com.sohamdev.mobhealth.data.source.NotificationHelper

class MobHealthApplication : Application() {

    lateinit var repository: MobHealthRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        repository = MobHealthRepository(
            batteryMonitor = BatteryMonitor(this),
            systemMonitor = DeviceSystemMonitor(this),
            historyDataStore = HistoryDataStore(this)
        )
        BatteryWorker.schedule(this)
    }
}

