<div align="center">

# ApexDrive

### A Tesla-inspired Android & Android Auto companion app for **any car** — EV, Gas, Hybrid, or Plug-in Hybrid.

[![Build & Publish OTA Update](https://github.com/Wujumind/ApexDrive/actions/workflows/android-build.yml/badge.svg)](https://github.com/Wujumind/ApexDrive/actions/workflows/android-build.yml)
[![Latest Release](https://img.shields.io/github/v/release/Wujumind/ApexDrive?label=Download%20APK&color=3B82F6)](https://github.com/Wujumind/ApexDrive/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-10B981?logo=android&logoColor=white)](https://github.com/Wujumind/ApexDrive/releases/latest)
[![Android Auto](https://img.shields.io/badge/Android%20Auto-Supported-38BDF8?logo=androidauto&logoColor=white)](#-android-auto)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2%20%7C%20Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#-tech-stack--architecture)

[Download Latest APK](https://github.com/Wujumind/ApexDrive/releases/latest) ·
[Adaptive UI](#-adaptive-capability-engine) ·
[OBD-II Live HUD](#-bluetooth-obd-ii--tesla-style-live-drive-display) ·
[Android Auto](#-android-auto) ·
[openpilot & sunnypilot](#-commaai-openpilot--sunnypilot) ·
[Car Compatibility](./COMPATIBILITY.md) ·
[Changelog](./CHANGELOG.md)

</div>

---

## Overview

**ApexDrive** brings the sleek dark obsidian look and intuitive control layout of the Tesla mobile app to **phones, tablets, Android head units, and Android Auto** — without showing broken or irrelevant buttons on cars that don't have those features.

> **Core Rule — Zero Clutter:** Every vehicle runs on a granular capability profile. If your car is a gas car without EV charging, a frunk, or Sentry Mode, those menus **never appear**. If you plug in a **comma 3X** running **openpilot** or **sunnypilot**, those controls **unlock automatically**.

---

## Quick Download & Install

1. Download **`ApexDrive.apk`** from [**GitHub Releases (Latest)**](https://github.com/Wujumind/ApexDrive/releases/latest).
2. Open the APK on any Android phone, tablet, or Android head unit (Android 8.0+ / API 26+) and install.
3. **Future Updates Are Automatic:** Once installed, ApexDrive checks GitHub Releases automatically on launch so you can download and install future updates right inside **ApexDrive → Software** with one tap.

---

## Adaptive Capability Engine

ApexDrive ships with a **4-car Demo Garage** right out of the box (swipe left/right on the studio-lit car hero to switch cars and watch the entire UI morph live):

| Vehicle Type | Shown Automatically | Hidden Automatically |
| :--- | :--- | :--- |
| **All-Electric (EV)** | Battery bar & `% / mi` toggle, EV Charging & limit slider, Charge Port, Frunk, Climate (Dog / Camp Mode & heated seats), Sentry Mode, Summon, Phone Key, Nearby Chargers | Gas Fuel Tank, Oil Life, Remote Engine Start |
| **Modern Gasoline** | Fuel Tank bar & miles-to-empty, Engine Oil Life, Remote Engine Start, Lock/Unlock, Trunk, Horn & Lights, TPMS, GPS & Nearby Gas Stations, Live OBD-II HUD | EV Charging, Charge Port, Frunk, Battery Preconditioning, Dog / Camp Mode, Summon |
| **Plug-in Hybrid (PHEV)** | **Both** Electric Battery Charging **and** Gas Fuel Range, Climate, Lock/Unlock, Sunroof, Nearby Chargers & Gas Stations | Frunk, Sentry Mode, Summon (unless supported) |
| **Older Gas Car (OBD-II Only)** | Fuel %, Oil Life, Live OBD-II Drive Display, Engine RPM, Coolant Temp, 12V Battery Voltage, MPG, Check-Engine DTC Scanner | Unsupported remote controls (Lock, Climate, GPS, Sentry, Schedule) |

You can also customize individual hardware toggles anytime under **Specs & Capabilities**.

---

## Bluetooth OBD-II & Tesla-Style Live Drive Display

Plug any standard **Bluetooth ELM327 OBD-II scanner** (Veepeak, OBDLink, Vgate, BAFX, Carista, or generic ELM327) into virtually any **1996+ vehicle** and tap the **Bluetooth** icon in the top-right header.

* **Tesla Model 3 / Y Inspired HUD:** Giant minimalist speedometer (`MPH` / `KM/H`), `P R N D` live gear strip, razor-thin horizontal power/RPM sweep bar, and an animated perspective lane & top-down car canvas that scrolls dynamically with live OBD-II speed.
* **Responsive Tablet & Head-Unit Layout:** Automatically switches to a 2-pane horizontal Tesla dashboard on screens `≥ 720dp`.
* **Live Streamed OBD-II PIDs:**

| Metric | OBD-II PID / Command | Display Behavior |
| :--- | :---: | :--- |
| **Vehicle Speed** | `010D` | Giant speedometer + road animation speed + `P`/`D` shift |
| **Engine RPM** | `010C` | Live tach bar (turns amber `> 4,200` & red `> 5,800` RPM) |
| **Throttle & Load** | `0111` / `0104` | Drives the Tesla top power sweep bar & telemetry card |
| **Boost / Vacuum** | `010B` | Live manifold pressure converted to `±PSI` |
| **Coolant & Intake Temp** | `0105` / `010F` | Live `°F` readout (overheat warning `> 210°F`) |
| **Fuel Level & 12V System** | `012F` / `ATRV` | Fuel `%` + range & alternator charging health (`V`) |
| **Instant MPG** | `0110` (MAF) + `010D` | Real-time fuel economy while moving |
| **Check-Engine Codes** | Mode `03` / `04` | Reads human-readable DTC descriptions + one-tap Clear |

*Includes a built-in **Demo Drive** button so you can preview the live Tesla display before plugging in a scanner.*

---

## Android Auto

ApexDrive implements the official **Jetpack Car App Library (`androidx.car.app`)** via `ApexCarAppService` (`minCarApiLevel = 1`) so it launches directly on your car's **Android Auto** screen:

* **Switch Cars** right from the car display (`Switch Car` header action)
* **Live Bluetooth OBD-II Telemetry** streamed straight onto your car screen
* **Adaptive Vehicle Controls Grid**, **Climate**, **EV Charging / Fuel & Range**, and **Nearby Chargers / Gas Stations**
* **openpilot / sunnypilot** live toggles (shown only when a comma device is detected)

<details>
<summary><strong>1-Time Setup: Show Sideloaded ApexDrive in Android Auto</strong></summary>

Because Android Auto hides apps installed outside the Play Store by default:
1. On your phone, open **Settings → Connected devices → Android Auto** (or search **Android Auto** in Settings).
2. Scroll to the bottom and tap **Version** 10 times to enable **Developer Mode**.
3. Tap the top-right **`⋮`** menu → **Developer settings** → enable **Unknown sources**.
4. Connect to Android Auto — **ApexDrive** now appears in your car's Android Auto app launcher.

</details>

---

## comma.ai openpilot & sunnypilot

ApexDrive automatically detects **comma 3X / comma 3 / comma two** hardware over **Local Wi-Fi / Hotspot** (`192.168.43.1`, `comma.local`, `sunnypilot.local`, or custom IP) or via the official **comma.ai Athena Cloud API** (`api.commadotai.com` / `athena.comma.ai`).

* **Hidden Until Detected:** No openpilot or sunnypilot menus appear unless a device is detected.
* **Automatic Fork Detection:** Automatically distinguishes **stock openpilot** vs. **sunnypilot** and adapts the settings UI accordingly:

| Stock openpilot Controls | sunnypilot-Exclusive Controls |
| :--- | :--- |
| `OpenpilotEnabledToggle` (Master Enable / Dashcam Only) | `EnableMads` / `MadsMainEnabled` / `EnableMadsLaneChangeAssist` (**MADS**) |
| `LongitudinalPersonality` (`Aggressive` / `Standard` / `Relaxed`) | `NeuralNetworkLateralControl` (**NNLC**) |
| `ExperimentalMode` (End-to-End Alpha) | `DynamicExperimentalControl` (**DEC**) |
| `AlphaLongitudinalEnabled` | `SpeedLimitControl` (**SLC**) + `SpeedLimitControlPolicy` & `SpeedLimitValueOffset` |
| `DisengageOnAccelerator`, `IsLdwEnabled`, `QuietDrive` | `VisionTurnControl` (**V-TSC**) & `TurnSpeedControl` (**M-TSC**) |
| `AlwaysOnDM`, `RecordFront`, `IsMetric`, `SshEnabled` | `DynamicLaneProfile`, `CustomDrivingModel`, `HandsOnWheelMonitoring` |

*Includes **Demo openpilot** and **Demo sunnypilot** test modes inside **Specs & Capabilities**.*

---

## Car Compatibility

ApexDrive includes a searchable **Car Compatibility Catalog** covering **24 brands and 185 model-years**, strictly sorted by **Brand → Model → Year**, showing exact working features, auto-hidden features, and **openpilot / sunnypilot** readiness — with one-tap **Add to Garage** inside the app.

* Browse the full table on GitHub: **[`COMPATIBILITY.md`](./COMPATIBILITY.md)**
* **Universal 1996+ Fallback:** Any 1996+ car not listed still works via Bluetooth ELM327 OBD-II for Fuel %, Live Speed/RPM/Boost/Coolant/12V, and DTC codes.
* **Cloud Connected Cars:** Connect 35+ automakers via the built-in **Smartcar API v2.0** client (`SmartcarApiClient`), which auto-detects capabilities directly from granted permissions.

---

## Over-the-Air (OTA) Updates

Every push to `main` (or any `v*` tag) triggers [`.github/workflows/android-build.yml`](./.github/workflows/android-build.yml):
1. Runs all JVM unit tests (`testDebugUnitTest`).
2. Auto-increments `versionCode` & `versionName` and signs `ApexDrive.apk` with a consistent OTA keystore so updates install cleanly in place.
3. Publishes the new APK to **GitHub Releases**, where installed ApexDrive apps detect and install it with one tap.

---

## Tech Stack & Architecture

```text
app/src/main/java/com/apexdrive/app/
├── MainActivity.kt                  # Compose root, edge-to-edge dark UI & Bluetooth permissions
├── auto/                            # Official Android Auto (Jetpack Car App Library)
│   ├── ApexCarAppService.kt         # CarAppService + Session entry point
│   ├── AutoGarageStore.kt           # Shared phone/car garage state & AutoMenuResolver
│   ├── AutoHomeScreen.kt            # Adaptive Android Auto dashboard
│   └── AutoSubScreens.kt            # Controls grid, Climate, Energy, Live OBD-II, openpilot/sp
├── data/
│   ├── obd/                         # ELM327 Bluetooth RFCOMM live streamer + PID/DTC parser
│   ├── openpilot/                   # Local Wi-Fi + comma.ai Athena JSON-RPC client & fork detector
│   ├── smartcar/                    # Smartcar REST API v2.0 client & permission mapper
│   ├── update/                      # GitHub Releases OTA updater + semantic version comparator
│   └── repository/                  # Demo garage factory & Gson local persistence
├── domain/model/                    # VehicleCapabilities, CapabilityResolver, CarCompatibilityCatalog, OpenpilotModels
├── ui/
│   ├── components/                  # VehicleHeroCanvas (custom studio render) & Tesla UI primitives
│   ├── screens/                     # Home, Section Details, TeslaObdDriveScreen, OpenpilotScreen, Compatibility, AddVehicle
│   └── theme/                       # Dark obsidian Tesla-inspired Material 3 palette & typography
└── viewmodel/                       # GarageViewModel (live telemetry, OBD stream, openpilot sync, OTA)
```

---

## Build & Test Locally

**Requirements:** JDK 21 · Android SDK (API 35)

```bash
# Run all unit tests (CapabilityResolver, OBD-II Parser, Car Compatibility sorting, openpilot/sunnypilot, Android Auto, OTA)
./gradlew testDebugUnitTest

# Build signed installable release APK
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```
