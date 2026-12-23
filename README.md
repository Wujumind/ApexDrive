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

## Real Vehicle Connectivity
1. **Built-in Demo Garage** — Swipe right out of the box between an EV Sedan, a Gas Mustang GT, a Plug-in Hybrid RAV4 Prime, and an OBD-II-only Civic to see the UI dynamically morph in real time.
2. **ELM327 OBD-II Bluetooth** (`Obd2BluetoothClient`) — Connects via Android Bluetooth SPP to any standard \$15 ELM327 adapter on nearly any 1996+ car to read live RPM, speed, coolant temp, fuel level, 12V voltage, and Diagnostic Trouble Codes (DTCs).
3. **Smartcar Cloud API** (`SmartcarApiClient`) — Connects to 35+ automakers via Smartcar API v2.0 and **auto-detects capabilities** directly from the car's granted Smartcar permissions.
4. **Custom Capability Matrix** — Add your own car and toggle individual hardware features on or off inside **Specs & Capabilities**.

## Building & Installing on Android
### Option 1: Download APK from GitHub Actions
Every push to `main` automatically builds `ApexDrive-debug-apk` under the **Actions** tab — download and sideload `app-debug.apk` onto any Android device.

### Option 2: Build Locally
```bash
./gradlew assembleDebug
```
The installable APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

## Tech Stack
- **Language:** Kotlin 2.2
- **UI:** Jetpack Compose + Material 3 (Dark Obsidian theme + custom studio-lit Canvas vehicle renderer)
- **Responsive Layout:** Portrait phone mode + automatic 2-pane landscape layout for Android tablets and Android car head units
- **Connectivity:** Android Bluetooth Classic RFCOMM (ELM327 OBD-II), OkHttp + Smartcar REST API v2.0, Gson local garage persistence
