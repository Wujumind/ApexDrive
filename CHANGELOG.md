# Changelog

All notable updates shipped to **ApexDrive** (delivered automatically via GitHub Releases OTA).

## Latest Release — Full Platform Rollup
* **GitHub Repository & Documentation Overhaul:** Redesigned `README.md`, added `CHANGELOG.md`, and upgraded `COMPATIBILITY.md` with A–Z brand navigation and `openpilot / sunnypilot` readiness badges.
* **Android Auto Integration (`androidx.car.app`):** Added `ApexCarAppService`, `AutoHomeScreen`, adaptive `AutoControlsScreen` grid, `AutoClimateScreen`, `AutoEnergyScreen`, live streaming `AutoObdTelemetryScreen`, `AutoOpenpilotScreen` (supporting both stock openpilot & sunnypilot), and `AutoStationsScreen`.
* **sunnypilot Support:** Automatic fork detection (`STOCK_OPENPILOT` vs. `SUNNYPILOT`) and live parameter controls for **MADS**, **NNLC**, **DEC**, **Speed Limit Control (SLC)** policy/offset, **V-TSC**, **M-TSC**, **Dynamic Lane Profile**, **Custom Driving Models**, and **Hands-on-Wheel Monitoring**.
* **Bluetooth OBD-II Streaming & Tesla-Style Live Drive Display:** Continuous ELM327 RFCOMM streaming (`Speed`, `RPM`, `Throttle`, `Engine Load`, `Boost/Vac PSI`, `Coolant`, `Intake Temp`, `Fuel`, `12V`, `Instant MPG`, `DTCs`) with a Tesla Model 3/Y style speedometer, power bar, animated speed-reactive lane canvas, responsive tablet/head-unit layout, and Demo Drive preview.
* **comma.ai openpilot Integration:** Automatic local Wi-Fi/hotspot detection and official comma.ai Athena Cloud (`getParams` / `setParams`) sync with strict hide-until-detected UI gating.
* **Car Compatibility Catalog:** Searchable catalog of 24 brands and 160+ model-years sorted strictly by **Brand → Model → Year**, showing exact working vs. auto-hidden features with one-tap **Add to Garage**.
* **Tesla-Style Over-the-Air (OTA) Software Updates:** Automatic GitHub Releases update checker, live APK download progress bar, `FileProvider` in-place installer, consistent OTA signing keystore, and automated GitHub Actions release pipeline.
* **Core ApexDrive App:** Native Kotlin + Jetpack Compose Android app with Tesla dark obsidian theme, custom studio-lit `VehicleHeroCanvas`, adaptive `VehicleCapabilities` engine, 4-car Demo Garage (EV, Gas, PHEV, OBD-II-only), and Smartcar API v2.0 integration.
