package com.mobhealth.app.data.monitor

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.mobhealth.app.data.model.BatteryHealthCode
import com.mobhealth.app.data.model.BatterySnapshot
import com.mobhealth.app.data.model.ChargingSource
import com.mobhealth.app.data.model.ChargingStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BatteryMonitor(private val context: Context) {

    private val batteryManager: BatteryManager? =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private val cachedDesignCapacityMah: Int? by lazy {
        readDesignCapacityFromPowerProfile(context)
    }

    fun observeBattery(estimatedDischargeRatePerHour: () -> Float? = { null }): Flow<BatterySnapshot> =
        callbackFlow {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    intent?.let {
                        trySend(parseIntent(it, estimatedDischargeRatePerHour()))
                    }
                }
            }

            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val initialIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(receiver, filter)
            }

            if (initialIntent != null) {
                trySend(parseIntent(initialIntent, estimatedDischargeRatePerHour()))
            } else {
                trySend(readCurrentSnapshot(estimatedDischargeRatePerHour()))
            }

            awaitClose {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }

    fun readCurrentSnapshot(dischargeRatePercentPerHour: Float? = null): BatterySnapshot {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(null, filter)
        }
        return if (intent != null) {
            parseIntent(intent, dischargeRatePercentPerHour)
        } else {
            val fallbackLevel = batteryManager
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?.takeIf { it in 0..100 } ?: 0
            BatterySnapshot(
                levelPercent = fallbackLevel,
                healthCode = BatteryHealthCode.UNKNOWN,
                healthCategory = BatteryHealthEvaluator.mapHealthCategory(
                    BatteryHealthCode.UNKNOWN,
                    null
                ),
                temperatureCelsius = null,
                voltageMv = null,
                chargingStatus = ChargingStatus.UNKNOWN,
                chargingSource = ChargingSource.UNKNOWN,
                technology = null,
                currentNowMicroAmps = null,
                chargeCounterMicroAh = null,
                energyCounterNwh = null,
                designCapacityMah = cachedDesignCapacityMah,
                estimatedFullChargeCapacityMah = null,
                hardwareHealthPercent = null,
                estimatedPowerWatts = null,
                estimatedTimeToFullMinutes = null,
                estimatedRemainingBatteryMinutes = null,
                timestampMillis = System.currentTimeMillis()
            )
        }
    }

    private fun parseIntent(intent: Intent, dischargeRatePercentPerHour: Float?): BatterySnapshot {
        val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val levelPercent = if (rawLevel >= 0 && scale > 0) {
            ((rawLevel * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?.takeIf { it in 0..100 } ?: 0
        }

        val healthCode = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthCode.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthCode.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthCode.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthCode.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealthCode.UNSPECIFIED_FAILURE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthCode.COLD
            else -> BatteryHealthCode.UNKNOWN
        }

        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempCelsius = if (rawTemp != Int.MIN_VALUE && rawTemp > -500 && rawTemp < 1500) {
            rawTemp / 10f
        } else {
            null
        }

        val rawVoltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val voltageMv = if (rawVoltage > 0) rawVoltage else null

        val chargingStatus = when (intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> ChargingStatus.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> ChargingStatus.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingStatus.NOT_CHARGING
            else -> ChargingStatus.UNKNOWN
        }

        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val chargingSource = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargingSource.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargingSource.USB
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargingSource.WIRELESS
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> ChargingSource.DOCK
            plugged == 0 -> ChargingSource.NONE
            else -> ChargingSource.UNKNOWN
        }

        val technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() }

        val currentNow = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE && it != 0 }

        val chargeCounter = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?.takeIf { it != Int.MIN_VALUE && it > 0 }

        val energyCounter = batteryManager
            ?.getLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)
            ?.takeIf { it != Long.MIN_VALUE && it > 0L }

        val estimatedFullMah = BatteryHealthEvaluator.estimateFullChargeCapacityMah(
            chargeCounterMicroAh = chargeCounter,
            levelPercent = levelPercent
        )

        // Only compute hardware health % if both design capacity and estimated/full capacity exist.
        // Note: estimatedFullMah is derived from chargeCounter, so we only treat it as hardwareHealthPercent
        // if designCapacityMah is also genuinely reported by the system.
        val hardwareHealthPercent = BatteryHealthEvaluator.computeHardwareHealthPercent(
            fullChargeCapacityMah = estimatedFullMah,
            designCapacityMah = cachedDesignCapacityMah
        )

        val healthCategory = BatteryHealthEvaluator.mapHealthCategory(
            healthCode = healthCode,
            hardwareHealthPercent = hardwareHealthPercent
        )

        val powerWatts = BatteryHealthEvaluator.estimatePowerWatts(
            voltageMv = voltageMv,
            currentMicroAmps = currentNow
        )

        val timeToFullMin = if (
            chargingStatus == ChargingStatus.CHARGING &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {
            val ms = batteryManager?.computeChargeTimeRemaining() ?: -1L
            if (ms > 0L) (ms / 60_000L).coerceAtLeast(1L) else null
        } else {
            null
        }

        val remainingBatteryMin = if (
            chargingStatus != ChargingStatus.CHARGING &&
            chargingStatus != ChargingStatus.FULL &&
            dischargeRatePercentPerHour != null &&
            dischargeRatePercentPerHour > 0.2f
        ) {
            ((levelPercent / dischargeRatePercentPerHour) * 60f).toLong().coerceAtLeast(1L)
        } else {
            null
        }

        return BatterySnapshot(
            levelPercent = levelPercent,
            healthCode = healthCode,
            healthCategory = healthCategory,
            temperatureCelsius = tempCelsius,
            voltageMv = voltageMv,
            chargingStatus = chargingStatus,
            chargingSource = chargingSource,
            technology = technology,
            currentNowMicroAmps = currentNow,
            chargeCounterMicroAh = chargeCounter,
            energyCounterNwh = energyCounter,
            designCapacityMah = cachedDesignCapacityMah,
            estimatedFullChargeCapacityMah = estimatedFullMah,
            hardwareHealthPercent = hardwareHealthPercent,
            estimatedPowerWatts = powerWatts,
            estimatedTimeToFullMinutes = timeToFullMin,
            estimatedRemainingBatteryMinutes = remainingBatteryMin,
            timestampMillis = System.currentTimeMillis()
        )
    }

    /**
     * Attempts to read OEM-configured design battery capacity from Android's internal PowerProfile.
     * Returns null on devices/OS versions where this hidden API is restricted or returns <= 0.
     */
    @SuppressLint("PrivateApi")
    private fun readDesignCapacityFromPowerProfile(context: Context): Int? {
        return runCatching {
            val powerProfileClass = Class.forName("com.android.internal.os.PowerProfile")
            val constructor = powerProfileClass.getConstructor(Context::class.java)
            val instance = constructor.newInstance(context)
            val method = powerProfileClass.getMethod("getBatteryCapacity")
            val capacity = (method.invoke(instance) as? Double)?.toInt()
            if (capacity != null && capacity in 500..20_000) capacity else null
        }.getOrNull()
    }
}
