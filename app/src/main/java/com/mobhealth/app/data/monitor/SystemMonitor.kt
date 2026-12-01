package com.mobhealth.app.data.monitor

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import com.mobhealth.app.data.model.DeviceSpecsSnapshot
import com.mobhealth.app.data.model.DeviceThermalStatus
import com.mobhealth.app.data.model.RamSnapshot
import com.mobhealth.app.data.model.StorageSnapshot
import com.mobhealth.app.data.model.ThermalSnapshot
import java.io.File

class SystemMonitor(private val context: Context) {

    fun readStorageSnapshot(): StorageSnapshot {
        val dataDir = Environment.getDataDirectory()
        val stat = StatFs(dataDir.path)
        val totalBytes = stat.totalBytes
        val availableBytes = stat.availableBytes
        val usedBytes = (totalBytes - availableBytes).coerceAtLeast(0L)
        val usagePercent = if (totalBytes > 0L) {
            ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
        } else {
            0f
        }

        val appDataBytes = runCatching {
            context.filesDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } +
                context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrNull()

        return StorageSnapshot(
            totalBytes = totalBytes,
            usedBytes = usedBytes,
            availableBytes = availableBytes,
            usagePercent = usagePercent,
            internalPath = dataDir.absolutePath,
            appDataBytes = appDataBytes,
            flashWearSupported = false
        )
    }

    fun readRamSnapshot(): RamSnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val totalBytes = memInfo.totalMem.coerceAtLeast(0L)
        val availableBytes = memInfo.availMem.coerceAtLeast(0L)
        val usedBytes = (totalBytes - availableBytes).coerceAtLeast(0L)
        val utilizationPercent = if (totalBytes > 0L) {
            ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
        } else {
            0f
        }

        return RamSnapshot(
            totalBytes = totalBytes,
            availableBytes = availableBytes,
            usedBytes = usedBytes,
            utilizationPercent = utilizationPercent,
            lowMemory = memInfo.lowMemory,
            thresholdBytes = memInfo.threshold
        )
    }

    fun readThermalSnapshot(
        batteryTempCelsius: Float?,
        highTempThreshold: Float = 42.0f
    ): ThermalSnapshot {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val deviceThermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> DeviceThermalStatus.NONE
                PowerManager.THERMAL_STATUS_LIGHT -> DeviceThermalStatus.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> DeviceThermalStatus.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> DeviceThermalStatus.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL -> DeviceThermalStatus.CRITICAL
                PowerManager.THERMAL_STATUS_EMERGENCY -> DeviceThermalStatus.EMERGENCY
                PowerManager.THERMAL_STATUS_SHUTDOWN -> DeviceThermalStatus.SHUTDOWN
                else -> DeviceThermalStatus.UNAVAILABLE
            }
        } else {
            DeviceThermalStatus.UNAVAILABLE
        }

        val thermalHeadroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && powerManager != null) {
            runCatching {
                val headroom = powerManager.getThermalHeadroom(10)
                if (headroom.isNaN() || headroom < 0f) null else headroom
            }.getOrNull()
        } else {
            null
        }

        val warning = BatteryHealthEvaluator.evaluateThermalWarning(
            batteryTempCelsius = batteryTempCelsius,
            highTempThreshold = highTempThreshold
        )

        return ThermalSnapshot(
            batteryTempCelsius = batteryTempCelsius,
            deviceThermalStatus = deviceThermalStatus,
            thermalWarning = warning,
            thermalHeadroom = thermalHeadroom
        )
    }

    fun readDeviceSpecs(): DeviceSpecsSnapshot {
        val metrics = readDisplayMetrics()
        val resolution = "${metrics.widthPixels} × ${metrics.heightPixels} px"
        val densityDpi = metrics.densityDpi
        val densityBucket = when {
            densityDpi <= DisplayMetrics.DENSITY_LOW -> "ldpi ($densityDpi dpi)"
            densityDpi <= DisplayMetrics.DENSITY_MEDIUM -> "mdpi ($densityDpi dpi)"
            densityDpi <= DisplayMetrics.DENSITY_HIGH -> "hdpi ($densityDpi dpi)"
            densityDpi <= DisplayMetrics.DENSITY_XHIGH -> "xhdpi ($densityDpi dpi)"
            densityDpi <= DisplayMetrics.DENSITY_XXHIGH -> "xxhdpi ($densityDpi dpi)"
            else -> "xxxhdpi ($densityDpi dpi)"
        }

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val processorInfo = readProcessorInfo(cpuCores)
        val kernelVersion = readKernelVersion()

        return DeviceSpecsSnapshot(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            brand = Build.BRAND.replaceFirstChar { it.uppercase() },
            device = Build.DEVICE,
            hardware = Build.HARDWARE,
            board = Build.BOARD,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkVersion = Build.VERSION.SDK_INT,
            buildNumber = Build.DISPLAY ?: Build.ID,
            securityPatch = Build.VERSION.SECURITY_PATCH?.takeIf { it.isNotBlank() },
            processorInfo = processorInfo,
            cpuCores = cpuCores,
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            screenResolution = resolution,
            screenDensityDpi = densityDpi,
            screenDensityBucket = densityBucket,
            kernelVersion = kernelVersion,
            uptimeMillis = SystemClock.elapsedRealtime()
        )
    }

    private fun readDisplayMetrics(): DisplayMetrics {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
            val bounds = windowManager.currentWindowMetrics.bounds
            val dm = context.resources.displayMetrics
            return DisplayMetrics().apply {
                widthPixels = bounds.width()
                heightPixels = bounds.height()
                densityDpi = dm.densityDpi
                density = dm.density
            }
        }
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager?.defaultDisplay?.getRealMetrics(dm)
        if (dm.widthPixels == 0 || dm.heightPixels == 0) {
            return context.resources.displayMetrics
        }
        return dm
    }

    private fun readProcessorInfo(cores: Int): String {
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
        } else {
            null
        }
        if (socModel != null) {
            return "$socModel ($cores cores)"
        }

        val cpuInfoHardware = runCatching {
            File("/proc/cpuinfo").takeIf { it.canRead() }?.useLines { lines ->
                lines.firstOrNull {
                    it.startsWith("Hardware", ignoreCase = true) ||
                        it.startsWith("model name", ignoreCase = true)
                }?.substringAfter(":")?.trim()
            }
        }.getOrNull()?.takeIf { !it.isNullOrBlank() }

        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown ABI"
        return if (cpuInfoHardware != null) {
            "$cpuInfoHardware ($cores cores, $primaryAbi)"
        } else {
            "${Build.HARDWARE} ($cores cores, $primaryAbi)"
        }
    }

    private fun readKernelVersion(): String {
        val osVersion = System.getProperty("os.version")?.takeIf { it.isNotBlank() }
        val procVersion = runCatching {
            File("/proc/version").takeIf { it.canRead() }?.readText()?.trim()
        }.getOrNull()?.takeIf { !it.isNullOrBlank() }

        return when {
            osVersion != null && procVersion != null -> {
                val shortProc = procVersion.substringBefore(" (").take(48)
                if (shortProc.contains(osVersion)) shortProc else "$osVersion ($shortProc)"
            }
            osVersion != null -> osVersion
            procVersion != null -> procVersion.take(60)
            else -> "Unavailable"
        }
    }
}
