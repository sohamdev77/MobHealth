package com.sohamdev.mobhealth.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sohamdev.mobhealth.data.repository.MobHealthRepository
import com.sohamdev.mobhealth.domain.calculator.BatteryAnalyticsCalculator
import com.sohamdev.mobhealth.domain.calculator.BatteryHealthCalculator
import com.sohamdev.mobhealth.domain.model.AnalyticsSummary
import com.sohamdev.mobhealth.domain.model.AppSettings
import com.sohamdev.mobhealth.domain.model.BatteryInfo
import com.sohamdev.mobhealth.domain.model.DeviceSpecs
import com.sohamdev.mobhealth.domain.model.DiagnosticScanResult
import com.sohamdev.mobhealth.domain.model.RamInfo
import com.sohamdev.mobhealth.domain.model.StorageInfo
import com.sohamdev.mobhealth.domain.model.ThermalInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MobHealthUiState(
    val battery: BatteryInfo,
    val specs: DeviceSpecs,
    val storage: StorageInfo,
    val ram: RamInfo,
    val thermal: ThermalInfo,
    val analytics: AnalyticsSummary,
    val settings: AppSettings,
    val scanResult: DiagnosticScanResult? = null,
    val isRefreshing: Boolean = false
)

class MobHealthViewModel(
    private val repository: MobHealthRepository
) : ViewModel() {

    private val specs: DeviceSpecs = repository.readDeviceSpecs()
    private val storageFlow = MutableStateFlow(repository.readStorageInfo())
    private val ramFlow = MutableStateFlow(repository.readRamInfo())
    private val scanResultFlow = MutableStateFlow<DiagnosticScanResult?>(null)
    private val isRefreshingFlow = MutableStateFlow(false)

    private val initialBattery = repository.readBatterySnapshot()
    private val initialSettings = AppSettings()

    val uiState: StateFlow<MobHealthUiState> = combine(
        repository.observeBatteryInfo(),
        repository.readingsFlow,
        repository.settingsFlow,
        storageFlow,
        ramFlow
    ) { battery, readings, settings, storage, ram ->
        val thermal = repository.readThermalInfo(
            batteryTempCelsius = battery.temperatureCelsius,
            highTempThresholdCelsius = settings.highTempThresholdCelsius
        )
        val analytics = BatteryAnalyticsCalculator.summarize(
            readings = readings,
            currentLevelPercent = battery.levelPercent,
            isCurrentlyCharging = battery.isCharging
        )
        MobHealthUiState(
            battery = battery,
            specs = specs,
            storage = storage,
            ram = ram,
            thermal = thermal,
            analytics = analytics,
            settings = settings,
            scanResult = scanResultFlow.value,
            isRefreshing = isRefreshingFlow.value
        )
    }.combine(scanResultFlow) { state, scanResult ->
        state.copy(scanResult = scanResult)
    }.combine(isRefreshingFlow) { state, refreshing ->
        state.copy(isRefreshing = refreshing)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MobHealthUiState(
            battery = initialBattery,
            specs = specs,
            storage = storageFlow.value,
            ram = ramFlow.value,
            thermal = repository.readThermalInfo(
                initialBattery.temperatureCelsius,
                initialSettings.highTempThresholdCelsius
            ),
            analytics = BatteryAnalyticsCalculator.summarize(
                readings = emptyList(),
                currentLevelPercent = initialBattery.levelPercent,
                isCurrentlyCharging = initialBattery.isCharging
            ),
            settings = initialSettings
        )
    )

    init {
        viewModelScope.launch {
            repository.observeBatteryInfo().collect { info ->
                repository.recordSample(info)
            }
        }
        // Periodic lightweight RAM/Storage refresh while UI is active
        viewModelScope.launch {
            while (true) {
                delay(10_000L)
                storageFlow.value = repository.readStorageInfo()
                ramFlow.value = repository.readRamInfo()
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            isRefreshingFlow.value = true
            val snapshot = repository.readBatterySnapshot()
            storageFlow.value = repository.readStorageInfo()
            ramFlow.value = repository.readRamInfo()
            repository.recordSample(snapshot)
            delay(350L)
            isRefreshingFlow.value = false
        }
    }

    fun runDiagnosticScan() {
        viewModelScope.launch {
            isRefreshingFlow.value = true
            val battery = repository.readBatterySnapshot()
            val storage = repository.readStorageInfo()
            val ram = repository.readRamInfo()
            storageFlow.value = storage
            ramFlow.value = ram
            val currentSettings = uiState.value.settings
            val thermal = repository.readThermalInfo(
                battery.temperatureCelsius,
                currentSettings.highTempThresholdCelsius
            )
            delay(350L)
            scanResultFlow.value = BatteryHealthCalculator.evaluateDeviceScan(
                battery = battery,
                storage = storage,
                ram = ram,
                thermal = thermal,
                lowBatteryThreshold = currentSettings.lowBatteryThreshold,
                scannedAtMs = System.currentTimeMillis()
            )
            isRefreshingFlow.value = false
        }
    }

    fun dismissScanResult() {
        scanResultFlow.value = null
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(isDarkTheme = enabled) }
        }
    }

    fun setChargingNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(chargingNotificationsEnabled = enabled) }
        }
    }

    fun setLowBatteryWarning(enabled: Boolean, threshold: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    lowBatteryWarningEnabled = enabled,
                    lowBatteryThreshold = threshold.coerceIn(5, 50)
                )
            }
        }
    }

    fun setHighTempWarning(enabled: Boolean, thresholdCelsius: Float) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    highTempWarningEnabled = enabled,
                    highTempThresholdCelsius = thresholdCelsius.coerceIn(35f, 55f)
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    class Factory(private val repository: MobHealthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MobHealthViewModel::class.java)) {
                return MobHealthViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

