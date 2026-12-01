package com.sohamdev.mobhealth.data.source

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import com.sohamdev.mobhealth.domain.model.DeviceSpecs
import com.sohamdev.mobhealth.domain.model.DeviceThermalStatus
import com.sohamdev.mobhealth.domain.model.RamInfo
import com.sohamdev.mobhealth.domain.model.StorageInfo
import com.sohamdev.mobhealth.domain.model.ThermalInfo
import java.io.File

class DeviceSystemMonitor(private val context: Context) {

    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    fun readDeviceSpecs(): DeviceSpecs {
        val (widthPx, heightPx, densityDpi) = readDisplayMetrics()
        val densityLabel = when {
            densityDpi <= DisplayMetrics.DENSITY_LOW -> "ldpi"
            densityDpi <= DisplayMetrics.DENSITY_MEDIUM -> "mdpi"
            densityDpi <= DisplayMetrics.DENSITY_HIGH -> "hdpi"
            densityDpi <= DisplayMetrics.DENSITY_XHIGH -> "xhdpi"
            densityDpi <= DisplayMetrics.DENSITY_XXHIGH -> "xxhdpi"
            else -> "xxxhdpi"
        }

        val securityPatch = Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() } ?: "Unavailable"

        return DeviceSpecs(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            device = Build.DEVICE,
            brand = Build.BRAND.replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            buildNumber = Build.DISPLAY,
            securityPatch = securityPatch,
            hardware = Build.HARDWARE,
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            cpuCoreCount = Runtime.getRuntime().availableProcessors(),
            cpuDetails = readCpuDetails(),
            kernelVersion = readKernelVersion(),
            screenWidthPx = widthPx,
            screenHeightPx = heightPx,
            screenDensityDpi = densityDpi,
            screenDensityLabel = densityLabel
        )
    }

    fun readStorageInfo(): StorageInfo {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val available = stat.availableBytes
        val used = (total - available).coerceAtLeast(0L)
        val pct = if (total > 0L) (used.toFloat() / total.toFloat()) * 100f else 0f
        return StorageInfo(
            totalBytes = total,
            availableBytes = available,
            usedBytes = used,
            usagePercent = pct.coerceIn(0f, 100f)
        )
    }

    fun readRamInfo(): RamInfo {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val total = memInfo.totalMem
        val available = memInfo.availMem
        val used = (total - available).coerceAtLeast(0L)
        val pct = if (total > 0L) (used.toFloat() / total.toFloat()) * 100f else 0f
        return RamInfo(
            totalBytes = total,
            availableBytes = available,
            usedBytes = used,
            usagePercent = pct.coerceIn(0f, 100f),
            lowMemory = memInfo.lowMemory,
            thresholdBytes = memInfo.threshold
        )
    }

    fun readThermalInfo(
        batteryTempCelsius: Float?,
        highTempThresholdCelsius: Float
    ): ThermalInfo {
        val thermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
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

        val isOverheating = batteryTempCelsius != null && batteryTempCelsius >= highTempThresholdCelsius

        return ThermalInfo(
            batteryTempCelsius = batteryTempCelsius,
            deviceThermalStatus = thermalStatus,
            highTempThresholdCelsius = highTempThresholdCelsius,
            isBatteryOverheating = isOverheating
        )
    }

    private fun readDisplayMetrics(): Triple<Int, Int, Int> {
        val dpi = context.resources.displayMetrics.densityDpi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
            val bounds = windowManager.currentWindowMetrics.bounds
            return Triple(bounds.width(), bounds.height(), dpi)
        }
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager?.defaultDisplay?.getRealMetrics(metrics)
        return Triple(metrics.widthPixels, metrics.heightPixels, dpi)
    }

    private fun readCpuDetails(): String? = runCatching {
        val file = File("/proc/cpuinfo")
        if (!file.exists() || !file.canRead()) return@runCatching null
        val lines = file.readLines()
        val hardwareLine = lines.firstOrNull { it.startsWith("Hardware", ignoreCase = true) }
            ?.substringAfter(":")?.trim()
        val modelLine = lines.firstOrNull { it.startsWith("model name", ignoreCase = true) }
            ?.substringAfter(":")?.trim()
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it != Build.UNKNOWN && it.isNotBlank() }
        } else null

        listOfNotNull(soc, hardwareLine, modelLine)
            .distinct()
            .joinToString(" • ")
            .takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun readKernelVersion(): String {
        val osVersion = System.getProperty("os.version")
        val procVersion = runCatching {
            val file = File("/proc/version")
            if (file.exists() && file.canRead()) {
                file.readText().trim().lineSequence().firstOrNull()
            } else null
        }.getOrNull()

        return when {
            !osVersion.isNullOrBlank() -> osVersion
            !procVersion.isNullOrBlank() -> procVersion.take(80)
            else -> "Unavailable"
        }
    }
}

