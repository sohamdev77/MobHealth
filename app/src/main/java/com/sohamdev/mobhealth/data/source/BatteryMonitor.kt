package com.sohamdev.mobhealth.data.source

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.sohamdev.mobhealth.domain.calculator.BatteryHealthCalculator
import com.sohamdev.mobhealth.domain.model.BatteryHealthStatus
import com.sohamdev.mobhealth.domain.model.BatteryInfo
import com.sohamdev.mobhealth.domain.model.ChargingSource
import com.sohamdev.mobhealth.domain.model.ChargingStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File

class BatteryMonitor(private val context: Context) {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    fun observeBatteryInfo(): Flow<BatteryInfo> = callbackFlow {
        // Emit initial sticky snapshot immediately
        trySend(readSnapshot())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent != null) {
                    trySend(parseIntent(intent))
                } else {
                    trySend(readSnapshot())
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun readSnapshot(): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return if (intent != null) {
            parseIntent(intent)
        } else {
            BatteryInfo(
                levelPercent = 0,
                healthStatus = BatteryHealthStatus.UNKNOWN,
                temperatureCelsius = null,
                voltageMillivolts = null,
                chargingStatus = ChargingStatus.UNKNOWN,
                chargingSource = ChargingSource.UNKNOWN,
                technology = null,
                currentNowMicroAmps = null,
                chargeCounterMicroAmpHours = null,
                energyCounterNanoWattHours = null,
                fullChargeCapacityMah = null,
                designCapacityMah = null,
                capacityHealthPercent = null,
                estimatedChargeTimeRemainingMs = null,
                powerSaveMode = powerManager?.isPowerSaveMode ?: false,
                timestampMs = System.currentTimeMillis()
            )
        }
    }

    private fun parseIntent(intent: Intent): BatteryInfo {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val levelPercent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

        val healthCode = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val healthStatus = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthStatus.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthStatus.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthStatus.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthStatus.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealthStatus.UNSPECIFIED_FAILURE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthStatus.COLD
            else -> BatteryHealthStatus.UNKNOWN
        }

        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val temperatureCelsius = if (rawTemp != Int.MIN_VALUE && rawTemp > -500 && rawTemp < 1500) {
            rawTemp / 10f
        } else {
            null
        }

        val rawVoltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val voltageMillivolts = if (rawVoltage > 0) rawVoltage else null

        val statusCode = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val chargingStatus = when (statusCode) {
            BatteryManager.BATTERY_STATUS_CHARGING -> ChargingStatus.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> ChargingStatus.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingStatus.NOT_CHARGING
            else -> ChargingStatus.UNKNOWN
        }

        val pluggedCode = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val chargingSource = when (pluggedCode) {
            BatteryManager.BATTERY_PLUGGED_AC -> ChargingSource.AC
            BatteryManager.BATTERY_PLUGGED_USB -> ChargingSource.USB
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> ChargingSource.WIRELESS
            BatteryManager.BATTERY_PLUGGED_DOCK -> ChargingSource.DOCK
            0 -> ChargingSource.NONE
            else -> ChargingSource.UNKNOWN
        }

        val technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }

        val currentNowMicroAmps = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE && it != 0 }

        val chargeCounterMicroAmpHours = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?.takeIf { it != Int.MIN_VALUE && it > 0 }

        val energyCounterNanoWattHours = batteryManager
            ?.getLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)
            ?.takeIf { it != Long.MIN_VALUE && it > 0L }

        val fullChargeMah = readSysfsMicroAmpHoursToMah("/sys/class/power_supply/battery/charge_full")
        val designMah = readSysfsMicroAmpHoursToMah("/sys/class/power_supply/battery/charge_full_design")
            ?: readPowerProfileDesignCapacityMah()

        val capacityHealth = BatteryHealthCalculator.computeCapacityHealthPercent(
            fullChargeCapacityMah = fullChargeMah,
            designCapacityMah = designMah
        )

        val estimatedChargeRemainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            chargingStatus == ChargingStatus.CHARGING
        ) {
            runCatching { batteryManager?.computeChargeTimeRemaining() }
                .getOrNull()
                ?.takeIf { it > 0L }
        } else {
            null
        }

        return BatteryInfo(
            levelPercent = levelPercent,
            healthStatus = healthStatus,
            temperatureCelsius = temperatureCelsius,
            voltageMillivolts = voltageMillivolts,
            chargingStatus = chargingStatus,
            chargingSource = chargingSource,
            technology = technology,
            currentNowMicroAmps = currentNowMicroAmps,
            chargeCounterMicroAmpHours = chargeCounterMicroAmpHours,
            energyCounterNanoWattHours = energyCounterNanoWattHours,
            fullChargeCapacityMah = fullChargeMah,
            designCapacityMah = designMah,
            capacityHealthPercent = capacityHealth,
            estimatedChargeTimeRemainingMs = estimatedChargeRemainingMs,
            powerSaveMode = powerManager?.isPowerSaveMode ?: false,
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun readSysfsMicroAmpHoursToMah(path: String): Int? = runCatching {
        val file = File(path)
        if (!file.exists() || !file.canRead()) return@runCatching null
        val raw = file.readText().trim().toLongOrNull() ?: return@runCatching null
        when {
            raw >= 100_000L -> (raw / 1000L).toInt() // reported in µAh
            raw in 500L..25_000L -> raw.toInt() // reported directly in mAh
            else -> null
        }
    }.getOrNull()

    /**
     * Attempts to read the OEM-configured design capacity from Android's internal PowerProfile
     * when accessible. Returns null on restricted devices without fabricating.
     */
    @Suppress("PrivateApi")
    private fun readPowerProfileDesignCapacityMah(): Int? = runCatching {
        val powerProfileClass = Class.forName("com.android.internal.os.PowerProfile")
        val instance = powerProfileClass.getConstructor(Context::class.java).newInstance(context)
        val capacity = powerProfileClass
            .getMethod("getBatteryCapacity")
            .invoke(instance) as? Double
        capacity?.toInt()?.takeIf { it in 500..25_000 }
    }.getOrNull()
}

