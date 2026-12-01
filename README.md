# MobHealth — Android Device Health & Hardware Diagnostic Utility

MobHealth is a lightweight, privacy-first Android device health and hardware monitoring application built with **Kotlin**, **Jetpack Compose**, and **Material 3**. It delivers transparent battery diagnostics, live charging telemetry, local historical analytics, thermal monitoring, storage & RAM inspection, and full device specifications without fabricating unsupported hardware metrics.

---

## Key Features

### 1. Overview Dashboard
- **Animated Circular Battery Gauge** showing real-time charge level, charging status, and power source.
- **Quick Diagnostic Cards** for battery health, temperature, storage usage, RAM utilization, and device model.
- **On-Demand System Health Scan** evaluating battery, thermal, storage, and memory subsystems.
- **Manual Refresh** with smooth UI state updates.

### 2. Battery Health & Live Charging Monitor
- **Transparent Health Assessment**: Maps Android `BatteryManager` health codes (`GOOD`, `OVERHEAT`, `DEAD`, `OVER_VOLTAGE`, `UNSPECIFIED_FAILURE`, `COLD`, `UNKNOWN`) honestly.
  - When both full-charge capacity and design capacity are exposed by hardware, computes:
    $$\text{Battery Health (\%)} = \frac{\text{Current Full Charge Capacity}}{\text{Design Capacity}} \times 100$$
  - Otherwise, displays the system-reported status and clearly explains why an authoritative capacity percentage is unavailable.
- **Live Telemetry**: Temperature (°C), voltage (mV), battery technology, charging current (mA when exposed), charge counter, estimated full-charge capacity, estimated time to full (API 28+), and estimated remaining battery time from local discharge history.
- **Dedicated Charging Monitor**: Live charging source (`AC`, `USB`, `Wireless`, `Dock`), estimated power (W, clearly labeled as estimated from $V \times I$), active session duration, charge progress, and recent charging session history.

### 3. Battery Analytics (Local & Honest)
- **Battery Percentage & Temperature History Charts** powered by Vico Compose charts.
- **Discharge Rate (%/hr)** and **Charging Speed (%/hr)** calculated strictly from locally recorded samples.
- **Daily Battery Statistics** (min/max level, average temperature, sample count).
- **Insufficient Data Handling**: Clearly indicates when fewer than 3 samples or less than 5 minutes of history have been collected.

### 4. Device, Storage, RAM & Thermal Monitor
- **Device Specifications**: Manufacturer, model, Android version, SDK level, build number, security patch level, processor info, CPU cores, supported ABIs, screen resolution, screen density, kernel version, and uptime.
- **Storage Health**: Total, used, and available internal storage via `StatFs`, plus an explicit notice that Android does not expose eMMC/UFS flash wear-leveling counters to standard apps.
- **RAM Monitor**: Total, used, and available RAM, utilization percentage, and low-memory threshold via `ActivityManager.MemoryInfo`.
- **Thermal Status**: Battery temperature, `PowerManager` thermal status (API 29+), and thermal headroom forecast (API 30+ where supported).

### 5. Settings, Alerts & Privacy
- **Dark & Light Theme Toggle** (defaults to Deep Black `#090B10` + Graphite `#151922` + Cyan `#25D9E6`).
- **WorkManager Background Monitoring** for periodic local sampling.
- **Configurable Alerts**: Charging notification, low-battery warning threshold, and high-temperature warning threshold.
- **Permission Management**: Only requests `POST_NOTIFICATIONS` on Android 13+ when alerts are enabled; no location, contacts, SMS, or phone permissions.
- **100% Offline & Local**: All history is stored locally in Jetpack DataStore; zero external telemetry.

---

## Architecture

MobHealth follows a clean **MVVM** architecture:

```text
app/src/main/java/com/mobhealth/app/
├── MobHealthApplication.kt         # App initialization, notification channels & WorkManager setup
├── MainActivity.kt                 # Edge-to-edge activity & 5-tab Compose NavigationBar
├── data/
│   ├── model/SystemModels.kt       # Immutable domain models & Serializable history records
│   ├── monitor/
│   │   ├── BatteryMonitor.kt       # ACTION_BATTERY_CHANGED & BatteryManager telemetry
│   │   ├── BatteryHealthEvaluator.kt # Pure health scoring, capacity & power math
│   │   ├── SystemMonitor.kt        # Storage (StatFs), RAM (ActivityManager), Thermal & Device specs
│   │   └── AnalyticsCalculator.kt  # Discharge/charging rate & daily stats computation
│   └── repository/
│       └── MobHealthRepository.kt  # Jetpack DataStore persistence for settings & history
├── notifications/
│   └── NotificationHelper.kt       # Notification channels & permission-checked alerts
├── worker/
│   └── BatteryMonitoringWorker.kt  # Periodic WorkManager background sampler
└── ui/
    ├── MobHealthViewModel.kt       # Reactive StateFlow orchestration
    ├── theme/                      # Material 3 Dark/Light themes, colors & typography
    ├── components/                 # Reusable gauges, cards, rings, pills & formatters
    └── screens/                    # Overview, Battery, Analytics, Device & Settings screens
```

---

## Screenshots

> Add real device screenshots to `docs/screenshots/` and replace the placeholders below:
> 1. Install the app on an Android device or emulator.
> 2. Capture screenshots with `adb exec-out screencap -p > docs/screenshots/<name>.png`.

| Overview | Battery & Charging | Analytics | Device & Hardware | Settings |
| :---: | :---: | :---: | :---: | :---: |
| *Screenshot placeholder* | *Screenshot placeholder* | *Screenshot placeholder* | *Screenshot placeholder* | *Screenshot placeholder* |

---

## Installation & Building from Source

### Prerequisites
- Android Studio Jellyfish / Ladybug or newer (or JDK 17 + Android SDK 34)
- Minimum Android version: **Android 8.0 (API 26)**

### Build Commands
```bash
git clone https://github.com/sohamdev77/MobHealth.git
cd MobHealth

# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Unsigned Release APK
./gradlew assembleRelease
```

### APK Output Locations
- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK (unsigned)**: `app/build/outputs/apk/release/app-release-unsigned.apk`

Install on a connected device via ADB:
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](file:///home/sohamdev77/MobHealth/LICENSE) file for details.
