# MobHealth

**MobHealth** is a lightweight, privacy-first Android device health and hardware diagnostics application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **DataStore**, and **WorkManager**.

MobHealth provides real-time battery telemetry, transparent battery health assessment, charging session monitoring, historical analytics, thermal status, storage & RAM monitoring, and detailed hardware specifications — **without fabricating unsupported hardware metrics or uploading data to external servers**.

---

## Key Features

- **Overview Dashboard**: Animated circular battery gauge, health status badge, charging state, temperature, quick storage/RAM cards, and a one-tap **Manual Device Health Scan**.
- **Battery Health Dashboard**: Live charge level, system-reported health status (`GOOD`, `OVERHEAT`, `DEAD`, `OVER_VOLTAGE`, `UNSPECIFIED_FAILURE`, `COLD`), temperature (°C), voltage (mV), current (mA), technology, and transparent capacity health scoring:
  - Computes `(Full Charge Capacity / Design Capacity) × 100%` **only** when both hardware values are genuinely exposed by the device.
  - Clearly distinguishes hardware-reported `computeChargeTimeRemaining()` from software-estimated discharge time.
- **Dedicated Charging Monitor**: Live charging source (`AC`, `USB`, `Wireless`, `Dock`), voltage, current, estimated wattage (when current is exposed), active session duration, and charging history.
- **Battery Analytics**: Local DataStore history with custom Compose Canvas charts for battery percentage and temperature trends, discharge rate (`%/hr`), charging speed (`%/hr`), and charging session logs. Explicitly indicates when historical samples are insufficient.
- **Device & System Diagnostics**:
  - **Specs**: Manufacturer, model, Android/SDK version, build number, security patch, CPU cores/ABIs, kernel version, screen resolution & density.
  - **Storage**: Total, used, and available internal storage (`StatFs`) with an explicit note that Android does not expose flash/UFS wear or SMART metrics.
  - **RAM**: Total, used, available RAM, utilization %, and low-memory threshold (`ActivityManager.MemoryInfo`).
  - **Thermal**: Battery temperature, Android thermal status (`PowerManager.getCurrentThermalStatus()` on API 29+), and thermal warnings.
- **Settings & Privacy**: Dark/Light theme toggle (Dark `#090B10` + Graphite `#151922` + Cyan `#25D9E6` by default), optional `POST_NOTIFICATIONS` alerts for charging, low battery, and high temperature, local history clearing, Permission Management, Privacy Policy, and About page.

---

## Screenshots

> **Adding Screenshots**: Capture screenshots on a physical Android device or emulator (`adb exec-out screencap -p > docs/screenshots/overview.png`) and place them in `docs/screenshots/`.

| Overview | Battery Health | Analytics | Device & System |
| :---: | :---: | :---: | :---: |
| ![Overview](docs/screenshots/overview.png) | ![Battery](docs/screenshots/battery.png) | ![Analytics](docs/screenshots/analytics.png) | ![Device](docs/screenshots/device.png) |

---

## Architecture

MobHealth follows a clean **MVVM** architecture with unidirectional data flow:

```
app/src/main/java/com/sohamdev/mobhealth/
├── data/
│   ├── repository/MobHealthRepository.kt   # Unified data & telemetry repository
│   └── source/
│       ├── BatteryMonitor.kt               # BroadcastReceiver + BatteryManager APIs
│       ├── DeviceSystemMonitor.kt          # Build, StatFs, ActivityManager, PowerManager
│       ├── HistoryDataStore.kt             # Preferences DataStore + JSON ring buffer
│       ├── BatteryWorker.kt                # Periodic WorkManager background sampler
│       └── NotificationHelper.kt           # Alert channels & runtime permission checks
├── domain/
│   ├── model/                              # Immutable domain models
│   └── calculator/
│       ├── BatteryHealthCalculator.kt      # Capacity health % & diagnostic scan rules
│       └── BatteryAnalyticsCalculator.kt   # Discharge/charge rates & session extraction
└── ui/
    ├── theme/Theme.kt                      # Dark (#090B10 / #151922 / #25D9E6) & Light M3 themes
    ├── components/                         # Reusable cards, gauges, and Canvas line charts
    ├── viewmodel/MobHealthViewModel.kt     # Lifecycle-aware StateFlow state holder
    └── screens/                            # Compose screens & sub-routes
```

---

## Installation & Build

### Prerequisites
- JDK 17
- Android SDK Platform 34 (`compileSdk = 34`, `minSdk = 26`)

### Build from Source

```bash
git clone https://github.com/sohamdev77/MobHealth.git
cd MobHealth

# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Release APK (unsigned)
./gradlew assembleRelease
```

Generated APKs:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release-unsigned.apk`

Install on a connected device via ADB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Hardware & API Limitations

- **Battery Design / Full-Charge Capacity**: Android's public SDK does not standardize a universal API for battery wear/capacity percentage on all OEMs. MobHealth checks hardware interfaces safely and displays `"Unavailable"` rather than guessing.
- **Charging Current / Wattage**: Some OEMs return `0` or `Integer.MIN_VALUE` for `BATTERY_PROPERTY_CURRENT_NOW`. MobHealth reports this as unavailable when unsupported.
- **Storage Flash Wear**: Android does not expose eMMC/UFS wear-leveling or SMART attributes to third-party applications.

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

