# ApexDrive — Universal Tesla-Style Android Companion App

**ApexDrive** is a native Android app (Kotlin + Jetpack Compose) that brings a sleek, minimalist **Tesla-inspired aesthetic** to **any car** — electric, gasoline, hybrid, or plug-in hybrid — on any Android phone, tablet, or in-car Android head unit (Android 8.0+ / API 26+).

## Core Principle: Zero Clutter, Adaptive UI
Every vehicle has a granular `VehicleCapabilities` profile. **If a car doesn't support a feature, ApexDrive completely hides it** — no dead buttons, no greyed-out EV menus on a gas car:

| Vehicle Type | What Appears | What Automatically Disappears |
|---|---|---|
| **All-Electric (EV)** | Battery bar, Charging & limit slider, Frunk, Climate (Dog/Camp Mode), Sentry Mode, Summon, Phone Key, Nearby Chargers | Fuel Tank, Oil Life, Remote Engine Start |
| **Modern Gasoline** | Fuel tank %, Miles-to-empty, Oil Life, Remote Engine Start, Lock, Trunk, Horn/Flash, TPMS, GPS & Nearby Gas Stations | EV Charging, Charge Port, Frunk, Battery Preconditioning, Dog/Camp Mode, Summon |
| **Plug-in Hybrid (PHEV)** | **Both** Electric Battery Charging **and** Gas Fuel Range, Climate, Lock, Sunroof, Chargers & Gas Stations | Frunk, Sentry, Summon (unless supported) |
| **Older Gas Car (OBD-II Bluetooth)** | Fuel %, Oil Life, Live Engine RPM, Coolant Temp, 12V Battery Voltage, MPG, Check-Engine DTC Scanner | All unsupported remote controls (Lock, Climate, GPS, Sentry, Schedule) |

## Car Compatibility
See the full **[Car Compatibility List (COMPATIBILITY.md)](./COMPATIBILITY.md)** — sorted by **Brand → Model → Year** with exact working features for 24 brands and 160+ model-years (also searchable directly inside the app under **Car Compatibility** with one-tap **Add to Garage**).

## Real Vehicle Connectivity
1. **Built-in Demo Garage** — Swipe right out of the box between an EV Sedan, a Gas Mustang GT, a Plug-in Hybrid RAV4 Prime, and an OBD-II-only Civic to see the UI dynamically morph in real time.
2. **comma.ai openpilot & sunnypilot Auto-Detection & Settings** (`OpenpilotClient`, `OpenpilotScreen`) — Automatically scans local Wi-Fi/hotspot (`192.168.43.1`, `comma.local`, `sunnypilot.local`, or custom IP) or links via the official **comma.ai Athena Cloud API** (`api.commadotai.com` / `athena.comma.ai`). Automatically detects whether your comma device runs **stock openpilot** or **sunnypilot** — unlocking core openpilot `Params` (`OpenpilotEnabledToggle`, `LongitudinalPersonality`, `ExperimentalMode`, `AlphaLongitudinalEnabled`, `DisengageOnAccelerator`, `IsLdwEnabled`, `AlwaysOnDM`, `RecordFront`, `IsMetric`, `SshEnabled`, `QuietDrive`) plus **sunnypilot-exclusive controls** (`EnableMads`, `MadsMainEnabled`, `EnableMadsLaneChangeAssist`, `NeuralNetworkLateralControl` NNLC, `DynamicExperimentalControl` DEC, `SpeedLimitControl` + policy/offset, `VisionTurnControl` V-TSC, `TurnSpeedControl` M-TSC, `DynamicLaneProfile`, `CustomDrivingModel`, `HandsOnWheelMonitoring`) only when sunnypilot is detected. When no device is present, the menu stays completely hidden.
3. **ELM327 OBD-II Bluetooth + Tesla-Style Live Drive Display** (`Obd2BluetoothClient`, `TeslaObdDriveScreen`) — Plug in any standard Bluetooth ELM327 / Veepeak / OBDLink / Vgate scanner on nearly any 1996+ car and tap the Bluetooth icon on the home screen. Continuously streams live Speed (MPH/KM/H), RPM, Throttle %, Engine Load %, Turbo Boost / Vacuum PSI, Coolant & Intake Temp, Fuel %, 12V Voltage, Instant MPG, and Check-Engine DTC codes onto a Tesla-inspired live driving HUD (complete with a razor-thin power bar, `P R N D` strip, speed-reactive perspective road & car visual, and automatic wide-screen mode for Android tablets and car head units).
4. **Smartcar Cloud API** (`SmartcarApiClient`) — Connects to 35+ automakers via Smartcar API v2.0 and **auto-detects capabilities** directly from the car's granted Smartcar permissions.
5. **Custom Capability Matrix** — Add your own car and toggle individual hardware features on or off inside **Specs & Capabilities**.

## Android Auto Support
ApexDrive implements the official **Jetpack Car App Library (`androidx.car.app`)** via `ApexCarAppService` so it appears directly on your car's **Android Auto app launcher**:
- **Switch Cars** right from your car screen (`Switch Car` top bar action)
- **Live Bluetooth OBD-II Telemetry** on your car display (Speed, RPM, Throttle, Boost PSI, Coolant, 12V, Fuel, DTCs)
- **Adaptive Controls Grid, Climate, EV Charging / Fuel & Range, Nearby Chargers/Gas**, and **openpilot / sunnypilot** live toggles (only shown when a comma device is detected)

### Launching a Sideloaded APK in Android Auto (1-Time Setup)
Because Android Auto hides non-Play-Store apps by default:
1. On your phone, open **Settings → Connected devices → Android Auto** (or search **Android Auto** in Settings).
2. Scroll to the bottom and tap **Version** 10 times to enable **Developer Mode**.
3. Tap the top-right **`⋮`** menu → **Developer settings** → check **Unknown sources**.
4. Plug into (or connect wirelessly to) Android Auto — **ApexDrive** now appears in your car's Android Auto app launcher!

## Building, Installing & Pushing OTA Updates

### How In-App Over-the-Air (OTA) Updates Work
ApexDrive includes a Tesla-style **Software Updates** system backed by **GitHub Releases**:
1. Every push to `main` (or any `v*` tag, or manual workflow dispatch) runs `.github/workflows/android-build.yml`, bumps the version automatically, builds a consistently signed `ApexDrive.apk`, and publishes it as the latest GitHub Release.
2. When ApexDrive opens on any Android device, it checks `https://api.github.com/repos/Wujumind/ApexDrive/releases/latest`.
3. If a newer version is available, a **Software Update Available** banner appears on the home screen (and under **Software**). Tapping **Download & Install** downloads the APK with a live progress bar and installs the update in place.

### First-Time Install on Android
Download the latest `ApexDrive.apk` from the **Releases** page on GitHub (or build locally with `./gradlew assembleRelease`) and install it on any Android phone, tablet, or Android head unit. After the first install, all future updates happen directly inside the app!

## Tech Stack
- **Language:** Kotlin 2.2
- **UI:** Jetpack Compose + Material 3 (Dark Obsidian theme + custom studio-lit Canvas vehicle renderer)
- **Responsive Layout:** Portrait phone mode + automatic 2-pane landscape layout for Android tablets and Android car head units
- **Connectivity:** Android Bluetooth Classic RFCOMM (ELM327 OBD-II), OkHttp + Smartcar REST API v2.0, Gson local garage persistence
