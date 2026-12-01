package com.mobhealth.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mobhealth.app.MobHealthApplication
import com.mobhealth.app.data.model.AnalyticsSummary
import com.mobhealth.app.data.model.AppSettings
import com.mobhealth.app.data.model.BatteryHealthCategory
import com.mobhealth.app.data.model.BatterySnapshot
import com.mobhealth.app.data.model.DeviceSpecsSnapshot
import com.mobhealth.app.data.model.DiagnosticScanResult
import com.mobhealth.app.data.model.RamSnapshot
import com.mobhealth.app.data.model.StorageSnapshot
import com.mobhealth.app.data.model.ThermalSnapshot
import com.mobhealth.app.data.model.ThermalWarningLevel
import com.mobhealth.app.data.monitor.AnalyticsCalculator
import com.mobhealth.app.worker.BatteryMonitoringWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MobHealthUiState(
    val battery: BatterySnapshot? = null,
    val storage: StorageSnapshot? = null,
    val ram: RamSnapshot? = null,
    val thermal: ThermalSnapshot? = null,
    val deviceSpecs: DeviceSpecsSnapshot? = null,
    val analytics: AnalyticsSummary = AnalyticsSummary(
        samples = emptyList(),
        chargingSessions = emptyList(),
        dischargeRatePercentPerHour = null,
        chargingSpeedPercentPerHour = null,
        minTempCelsius = null,
        maxTempCelsius = null,
        avgTempCelsius = null,
        dailyStats = emptyList(),
        hasSufficientData = false,
        dataSufficiencyMessage = "Collecting initial readings..."
    ),
    val settings: AppSettings = AppSettings(),
    val lastScanResult: DiagnosticScanResult? = null,
    val isRefreshing: Boolean = false,
    val isScanning: Boolean = false
)

class MobHealthViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MobHealthApplication
    private val repository = app.repository
    private val batteryMonitor = app.batteryMonitor
    private val systemMonitor = app.systemMonitor

    private val storageFlow = MutableStateFlow<StorageSnapshot?>(null)
    private val ramFlow = MutableStateFlow<RamSnapshot?>(null)
    private val deviceSpecsFlow = MutableStateFlow<DeviceSpecsSnapshot?>(null)
    private val lastScanFlow = MutableStateFlow<DiagnosticScanResult?>(null)
    private val isRefreshingFlow = MutableStateFlow(false)
    private val isScanningFlow = MutableStateFlow(false)

    private val analyticsFlow: StateFlow<AnalyticsSummary> = combine(
        repository.historySamplesFlow,
        repository.chargingSessionsFlow
    ) { samples, sessions ->
        AnalyticsCalculator.summarize(samples, sessions)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsCalculator.summarize(emptyList(), emptyList())
    )

    private val liveBatteryFlow = batteryMonitor.observeBattery(
        estimatedDischargeRatePerHour = { analyticsFlow.value.dischargeRatePercentPerHour }
    )

    val uiState: StateFlow<MobHealthUiState> = combine(
        liveBatteryFlow,
        storageFlow,
        ramFlow,
        deviceSpecsFlow,
        analyticsFlow,
        repository.settingsFlow,
        lastScanFlow,
        isRefreshingFlow,
        isScanningFlow
    ) { values ->
        val battery = values[0] as BatterySnapshot
        val storage = values[1] as StorageSnapshot?
        val ram = values[2] as RamSnapshot?
        val specs = values[3] as DeviceSpecsSnapshot?
        val analytics = values[4] as AnalyticsSummary
        val settings = values[5] as AppSettings
        val scan = values[6] as DiagnosticScanResult?
        val refreshing = values[7] as Boolean
        val scanning = values[8] as Boolean

        val thermal = systemMonitor.readThermalSnapshot(
            batteryTempCelsius = battery.temperatureCelsius,
            highTempThreshold = settings.highTempThresholdCelsius
        )

        MobHealthUiState(
            battery = battery,
            storage = storage,
            ram = ram,
            thermal = thermal,
            deviceSpecs = specs,
            analytics = analytics,
            settings = settings,
            lastScanResult = scan,
            isRefreshing = refreshing,
            isScanning = scanning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MobHealthUiState()
    )

    init {
        refreshSystemSnapshots()
        viewModelScope.launch {
            liveBatteryFlow.collect { snapshot ->
                repository.recordBatterySnapshot(snapshot, minSampleGapMillis = 60_000L)
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            isRefreshingFlow.value = true
            withContext(Dispatchers.IO) {
                storageFlow.value = systemMonitor.readStorageSnapshot()
                ramFlow.value = systemMonitor.readRamSnapshot()
                deviceSpecsFlow.value = systemMonitor.readDeviceSpecs()
                val currentBattery = batteryMonitor.readCurrentSnapshot(
                    analyticsFlow.value.dischargeRatePercentPerHour
                )
                repository.recordBatterySnapshot(currentBattery, minSampleGapMillis = 15_000L)
            }
            delay(350)
            isRefreshingFlow.value = false
        }
    }

    private fun refreshSystemSnapshots() {
        viewModelScope.launch(Dispatchers.IO) {
            storageFlow.value = systemMonitor.readStorageSnapshot()
            ramFlow.value = systemMonitor.readRamSnapshot()
            deviceSpecsFlow.value = systemMonitor.readDeviceSpecs()
        }
    }

    fun runDiagnosticScan() {
        viewModelScope.launch {
            isScanningFlow.value = true
            val result = withContext(Dispatchers.IO) {
                val battery = batteryMonitor.readCurrentSnapshot(
                    analyticsFlow.value.dischargeRatePercentPerHour
                )
                val storage = systemMonitor.readStorageSnapshot()
                val ram = systemMonitor.readRamSnapshot()
                storageFlow.value = storage
                ramFlow.value = ram
                deviceSpecsFlow.value = systemMonitor.readDeviceSpecs()
                repository.recordBatterySnapshot(battery, minSampleGapMillis = 0L)

                val settings = uiState.value.settings
                val thermal = systemMonitor.readThermalSnapshot(
                    battery.temperatureCelsius,
                    settings.highTempThresholdCelsius
                )

                val batteryMsg = when (battery.healthCategory) {
                    BatteryHealthCategory.GOOD -> "Battery healthy (${battery.healthCode.label}, ${battery.levelPercent}%)"
                    BatteryHealthCategory.FAIR -> "Battery fair (${battery.healthCode.label})"
                    BatteryHealthCategory.POOR -> "Battery attention needed (${battery.healthCode.label})"
                    BatteryHealthCategory.UNKNOWN -> "Health status not reported by hardware"
                }

                val thermalMsg = when (thermal.thermalWarning) {
                    ThermalWarningLevel.NORMAL -> "Thermal levels normal"
                    ThermalWarningLevel.ELEVATED -> "Slightly warm (${battery.temperatureCelsius ?: "-"}°C)"
                    ThermalWarningLevel.HIGH -> "High temperature warning"
                    ThermalWarningLevel.CRITICAL -> "Critical thermal state"
                }

                val storageMsg = if (storage.usagePercent >= 90f) {
                    "Storage nearly full (${storage.usagePercent.toInt()}% used)"
                } else {
                    "Storage healthy (${storage.usagePercent.toInt()}% used)"
                }

                val memMsg = if (ram.lowMemory || ram.utilizationPercent >= 90f) {
                    "High memory pressure (${ram.utilizationPercent.toInt()}% used)"
                } else {
                    "Memory normal (${ram.utilizationPercent.toInt()}% used)"
                }

                val hasIssues = battery.healthCategory == BatteryHealthCategory.POOR ||
                    thermal.thermalWarning == ThermalWarningLevel.HIGH ||
                    thermal.thermalWarning == ThermalWarningLevel.CRITICAL ||
                    storage.usagePercent >= 90f ||
                    ram.lowMemory

                DiagnosticScanResult(
                    timestampMillis = System.currentTimeMillis(),
                    batteryStatus = batteryMsg,
                    thermalStatus = thermalMsg,
                    storageStatus = storageMsg,
                    memoryStatus = memMsg,
                    overallSummary = if (hasIssues) {
                        "Attention recommended on one or more subsystems."
                    } else {
                        "All monitored hardware subsystems are operating normally."
                    }
                )
            }
            delay(500)
            lastScanFlow.value = result
            isScanningFlow.value = false
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
            val updated = uiState.value.settings.let(transform)
            BatteryMonitoringWorker.schedule(
                context = app,
                intervalMinutes = updated.monitoringIntervalMinutes,
                enabled = updated.backgroundMonitoringEnabled
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
