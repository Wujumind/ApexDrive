package com.apexdrive.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexdrive.app.BuildConfig
import com.apexdrive.app.data.obd.Obd2BluetoothClient
import com.apexdrive.app.data.obd.PairedObdDevice
import com.apexdrive.app.data.openpilot.OpenpilotClient
import com.apexdrive.app.data.repository.DemoGarageFactory
import com.apexdrive.app.data.repository.GarageStorage
import com.apexdrive.app.data.smartcar.SmartcarApiClient
import com.apexdrive.app.data.update.AppUpdater
import com.apexdrive.app.data.update.InstallLaunchResult
import com.apexdrive.app.data.update.ReleaseInfo
import com.apexdrive.app.data.update.UpdateCheckResult
import com.apexdrive.app.domain.model.BodyStyle
import com.apexdrive.app.domain.model.ClimateKeeperMode
import com.apexdrive.app.domain.model.CompatibleCar
import com.apexdrive.app.domain.model.ConnectionType
import com.apexdrive.app.domain.model.MenuSection
import com.apexdrive.app.domain.model.OpenpilotConnectionMode
import com.apexdrive.app.domain.model.OpenpilotDeviceInfo
import com.apexdrive.app.domain.model.OpenpilotFork
import com.apexdrive.app.domain.model.OpenpilotParamKeys
import com.apexdrive.app.domain.model.OpenpilotPersonality
import com.apexdrive.app.domain.model.OpenpilotSettings
import com.apexdrive.app.domain.model.PowertrainType
import com.apexdrive.app.domain.model.QuickAction
import com.apexdrive.app.domain.model.SunnypilotLaneMode
import com.apexdrive.app.domain.model.SunnypilotParamKeys
import com.apexdrive.app.domain.model.SunnypilotSettings
import com.apexdrive.app.domain.model.SunnypilotSlcPolicy
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.domain.model.VehicleCapabilities
import com.apexdrive.app.domain.model.VehicleState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class SoftwareUpdateUiState(
    val installedVersion: String = BuildConfig.VERSION_NAME,
    val githubRepo: String = BuildConfig.GITHUB_REPO,
    val isChecking: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApk: File? = null,
    val statusText: String = "v${BuildConfig.VERSION_NAME} · Up to date"
)

data class GarageUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val selectedIndex: Int = 0,
    val activeSection: MenuSection? = null,
    val showAddVehicle: Boolean = false,
    val bannerMessage: String? = null,
    val isHeadlightsFlashing: Boolean = false,
    val pairedObdDevices: List<PairedObdDevice> = emptyList(),
    val isConnectingExternal: Boolean = false,
    val updateState: SoftwareUpdateUiState = SoftwareUpdateUiState()
) {
    val activeVehicle: Vehicle?
        get() = vehicles.getOrNull(selectedIndex)
}

class GarageViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = GarageStorage(application)
    private val obdClient = Obd2BluetoothClient(application)
    private val smartcarClient = SmartcarApiClient()
    private val openpilotClient = OpenpilotClient()
    private val appUpdater = AppUpdater(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<GarageUiState> = _uiState.asStateFlow()

    private var obdStreamJob: Job? = null
    private var obdDemoDriveJob: Job? = null

    init {
        startLiveTelemetryLoop()
        checkForAppUpdates(silent = true)
        scanForLocalOpenpilot(silent = true)
    }

    private fun loadInitialState(): GarageUiState {
        val list = storage.loadVehicles()
        val savedId = storage.loadSelectedVehicleId()
        val idx = list.indexOfFirst { it.id == savedId }.coerceAtLeast(0)
        return GarageUiState(vehicles = list, selectedIndex = idx)
    }

    private fun startLiveTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                delay(4000)
                _uiState.update { ui ->
                    val updated = ui.vehicles.map { v ->
                        var st = v.state
                        // Simulate charging progress
                        if (v.capabilities.hasBatteryCharging && st.isCharging && st.batteryPercent < st.chargeLimitPercent) {
                            val nextPct = (st.batteryPercent + 1).coerceAtMost(st.chargeLimitPercent)
                            val maxRange = if (v.powertrain == PowertrainType.PLUG_IN_HYBRID) 42 else 360
                            st = st.copy(
                                batteryPercent = nextPct,
                                electricRangeMiles = (maxRange * nextPct / 100.0).roundToInt(),
                                timeToFullMinutes = ((st.chargeLimitPercent - nextPct) * 4).coerceAtLeast(0),
                                isCharging = nextPct < st.chargeLimitPercent,
                                statusSubtitle = if (nextPct < st.chargeLimitPercent) "Charging · ${st.chargeRateKw} kW" else "Charging Complete"
                            )
                        }
                        // Simulate cabin climate drifting toward target
                        if (v.capabilities.hasRemoteClimate && st.isClimateOn && st.cabinTempF != st.targetTempF) {
                            val step = if (st.cabinTempF < st.targetTempF) 1 else -1
                            st = st.copy(cabinTempF = st.cabinTempF + step)
                        }
                        // Simulate OBD-II engine idling micro-variation when not live streaming or in demo drive
                        if (v.capabilities.hasObdDiagnostics && !st.obdIsLiveStreaming && !st.obdIsDemoDrive &&
                            (st.isEngineRunning || v.connectionType == ConnectionType.OBD2_BLUETOOTH)
                        ) {
                            val idleRpm = 740 + Random.nextInt(-25, 35)
                            st = st.copy(obdRpm = idleRpm)
                        }
                        v.copy(state = st)
                    }
                    ui.copy(vehicles = updated)
                }
            }
        }
    }

    fun selectVehicle(index: Int) {
        _uiState.update { ui ->
            if (index !in ui.vehicles.indices) return@update ui
            storage.saveSelectedVehicleId(ui.vehicles[index].id)
            ui.copy(selectedIndex = index, activeSection = null)
        }
    }

    fun nextVehicle() {
        val size = _uiState.value.vehicles.size
        if (size > 1) selectVehicle((_uiState.value.selectedIndex + 1) % size)
    }

    fun previousVehicle() {
        val size = _uiState.value.vehicles.size
        if (size > 1) selectVehicle((_uiState.value.selectedIndex - 1 + size) % size)
    }

    fun openSection(section: MenuSection?) {
        _uiState.update { it.copy(activeSection = section) }
    }

    fun openAddVehicle(show: Boolean) {
        _uiState.update { it.copy(showAddVehicle = show) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
        viewModelScope.launch {
            delay(2800)
            _uiState.update { current ->
                if (current.bannerMessage == message) current.copy(bannerMessage = null) else current
            }
        }
    }

    private fun updateActiveVehicle(transform: (Vehicle) -> Vehicle) {
        _uiState.update { ui ->
            val current = ui.activeVehicle ?: return@update ui
            val updatedVehicle = transform(current)
            val newList = ui.vehicles.toMutableList().apply { set(ui.selectedIndex, updatedVehicle) }
            storage.saveVehicles(newList)
            ui.copy(vehicles = newList)
        }
    }

    fun handleQuickAction(action: QuickAction) {
        when (action) {
            QuickAction.LOCK -> toggleLock()
            QuickAction.CLIMATE -> toggleClimate()
            QuickAction.REMOTE_START -> toggleRemoteStart()
            QuickAction.CHARGE_PORT -> toggleChargePort()
            QuickAction.FRUNK -> toggleFrunk()
            QuickAction.TRUNK -> toggleTrunk()
            QuickAction.HONK_FLASH -> triggerHornAndFlash()
            QuickAction.SENTRY -> toggleSentryMode()
            QuickAction.OBD_SCAN -> openSection(MenuSection.OBD_DRIVE)
        }
    }

    fun toggleLock() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasRemoteLock) return
        val newLocked = !v.state.isLocked
        updateActiveVehicle {
            it.copy(state = it.state.copy(isLocked = newLocked, lastUpdatedLabel = "Just now"))
        }
        showBanner(if (newLocked) "Vehicle locked" else "Vehicle unlocked")

        if (v.connectionType == ConnectionType.SMARTCAR_API && v.smartcarVehicleId != null && v.smartcarAccessToken != null) {
            viewModelScope.launch {
                val res = smartcarClient.sendLockCommand(v.smartcarVehicleId, v.smartcarAccessToken, newLocked)
                if (res.isFailure) showBanner("Smartcar command failed: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun toggleRemoteStart() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasRemoteStart) return
        val next = !v.state.isEngineRunning
        updateActiveVehicle {
            it.copy(
                state = it.state.copy(
                    isEngineRunning = next,
                    obdRpm = if (next) 820 else 0,
                    statusSubtitle = if (next) "Engine Running · Remote Start" else "Parked · Engine Off",
                    lastUpdatedLabel = "Just now"
                )
            )
        }
        showBanner(if (next) "Remote engine start active (10 min timer)" else "Engine stopped")
    }

    fun toggleFrunk() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasFrunk) return
        val next = !v.state.isFrunkOpen
        updateActiveVehicle { it.copy(state = it.state.copy(isFrunkOpen = next)) }
        showBanner(if (next) "Front trunk opened" else "Front trunk closed")
    }

    fun toggleTrunk() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasPowerTrunk) return
        val next = !v.state.isTrunkOpen
        updateActiveVehicle { it.copy(state = it.state.copy(isTrunkOpen = next)) }
        showBanner(if (next) "Rear trunk opened" else "Rear trunk closed")
    }

    fun toggleWindowsVent() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasWindowVent) return
        val next = !v.state.areWindowsVented
        updateActiveVehicle { it.copy(state = it.state.copy(areWindowsVented = next)) }
        showBanner(if (next) "Windows vented" else "Windows closed")
    }

    fun toggleSunroof() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasSunroof) return
        val next = !v.state.isSunroofOpen
        updateActiveVehicle { it.copy(state = it.state.copy(isSunroofOpen = next)) }
        showBanner(if (next) "Sunroof tilted open" else "Sunroof closed")
    }

    fun toggleChargePort() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasChargePortControl) return
        val next = !v.state.isChargePortOpen
        updateActiveVehicle { it.copy(state = it.state.copy(isChargePortOpen = next)) }
        showBanner(if (next) "Charge port opened" else "Charge port closed")
    }

    fun triggerHornAndFlash() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasHornAndLights) return
        showBanner("Lights flashed & horn honked")
        viewModelScope.launch {
            _uiState.update { it.copy(isHeadlightsFlashing = true) }
            delay(900)
            _uiState.update { it.copy(isHeadlightsFlashing = false) }
        }
    }

    // Climate controls
    fun toggleClimate() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasRemoteClimate) return
        val next = !v.state.isClimateOn
        updateActiveVehicle {
            it.copy(
                state = it.state.copy(
                    isClimateOn = next,
                    isDefrostOn = if (!next) false else it.state.isDefrostOn,
                    statusSubtitle = if (next) "Climate On · ${it.state.targetTempF}°F" else "Parked"
                )
            )
        }
        showBanner(if (next) "Climate turned on (${v.state.targetTempF}°F)" else "Climate turned off")
    }

    fun adjustTargetTemp(delta: Int) {
        updateActiveVehicle {
            val next = (it.state.targetTempF + delta).coerceIn(60, 82)
            it.copy(
                state = it.state.copy(
                    targetTempF = next,
                    isClimateOn = true,
                    statusSubtitle = "Climate On · $next°F"
                )
            )
        }
    }

    fun setClimateKeeper(mode: ClimateKeeperMode) {
        updateActiveVehicle {
            it.copy(
                state = it.state.copy(
                    climateKeeperMode = mode,
                    isClimateOn = mode != ClimateKeeperMode.OFF || it.state.isClimateOn
                )
            )
        }
        showBanner("Climate Keeper: ${mode.label}")
    }

    fun cycleSeatHeat(isDriver: Boolean) {
        updateActiveVehicle {
            val cur = if (isDriver) it.state.frontLeftSeatHeat else it.state.frontRightSeatHeat
            val next = (cur + 1) % 4
            it.copy(
                state = if (isDriver) {
                    it.state.copy(frontLeftSeatHeat = next)
                } else {
                    it.state.copy(frontRightSeatHeat = next)
                }
            )
        }
    }

    fun toggleSteeringWheelHeat() {
        updateActiveVehicle {
            it.copy(state = it.state.copy(isSteeringWheelHeated = !it.state.isSteeringWheelHeated))
        }
    }

    fun toggleDefrost() {
        updateActiveVehicle {
            val next = !it.state.isDefrostOn
            it.copy(state = it.state.copy(isDefrostOn = next, isClimateOn = next || it.state.isClimateOn))
        }
        showBanner("Defrost updated")
    }

    fun toggleCabinOverheat() {
        updateActiveVehicle {
            it.copy(state = it.state.copy(cabinOverheatProtection = !it.state.cabinOverheatProtection))
        }
    }

    // Charging controls
    fun toggleCharging() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasBatteryCharging) return
        val next = !v.state.isCharging
        updateActiveVehicle {
            it.copy(
                state = it.state.copy(
                    isCharging = next,
                    isChargePortOpen = next || it.state.isChargePortOpen,
                    statusSubtitle = if (next) "Charging · ${it.state.chargeRateKw} kW" else "Parked"
                )
            )
        }
        showBanner(if (next) "Charging started" else "Charging stopped")
    }

    fun setChargeLimit(percent: Int) {
        updateActiveVehicle {
            it.copy(state = it.state.copy(chargeLimitPercent = percent.coerceIn(50, 100)))
        }
    }

    fun adjustChargeAmps(delta: Int) {
        updateActiveVehicle {
            val amps = (it.state.chargeAmps + delta).coerceIn(5, 48)
            val kw = ((amps * 240.0) / 1000.0 * 10).roundToInt() / 10.0
            it.copy(state = it.state.copy(chargeAmps = amps, chargeRateKw = kw))
        }
    }

    fun toggleBatteryPreconditioning() {
        updateActiveVehicle {
            val next = !it.state.isBatteryPreconditioning
            it.copy(state = it.state.copy(isBatteryPreconditioning = next))
        }
        showBanner("Battery preconditioning toggled")
    }

    // Security controls
    fun toggleSentryMode() {
        val v = _uiState.value.activeVehicle ?: return
        if (!v.capabilities.hasSentryMode) return
        val next = !v.state.isSentryActive
        updateActiveVehicle { it.copy(state = it.state.copy(isSentryActive = next)) }
        showBanner(if (next) "Sentry Mode armed" else "Sentry Mode disarmed")
    }

    fun toggleValetMode() {
        updateActiveVehicle { it.copy(state = it.state.copy(isValetMode = !it.state.isValetMode)) }
        showBanner("Valet Mode updated")
    }

    fun toggleSpeedLimitMode() {
        updateActiveVehicle {
            it.copy(state = it.state.copy(isSpeedLimitActive = !it.state.isSpeedLimitActive))
        }
        showBanner("Speed Limit Mode updated")
    }

    fun setSpeedLimitMph(mph: Int) {
        updateActiveVehicle {
            it.copy(state = it.state.copy(speedLimitMph = mph.coerceIn(50, 120)))
        }
    }

    fun triggerSummonMove(direction: String) {
        showBanner("Summon: Moving $direction slowly…")
    }

    // Schedule controls
    fun toggleScheduledPrecondition() {
        updateActiveVehicle {
            it.copy(state = it.state.copy(scheduledPrecondition = !it.state.scheduledPrecondition))
        }
    }

    fun toggleScheduledOffPeak() {
        updateActiveVehicle {
            it.copy(state = it.state.copy(scheduledOffPeakCharge = !it.state.scheduledOffPeakCharge))
        }
    }

    // Live Capability Customization — lets users toggle any hardware capability on/off
    // and immediately see the app adapt!
    fun updateCapabilities(newCaps: VehicleCapabilities) {
        updateActiveVehicle { it.copy(capabilities = newCaps) }
        showBanner("Vehicle capabilities updated (${newCaps.supportedFeatureCount} active)")
    }

    // OBD-II real Bluetooth scanning & reading
    fun scanPairedObdDevices() {
        val result = obdClient.getPairedDevices()
        result.onSuccess { devices ->
            _uiState.update { it.copy(pairedObdDevices = devices) }
            if (devices.isEmpty()) {
                showBanner("No paired Bluetooth adapters found — pair your ELM327 in Android settings first")
            }
        }.onFailure { err ->
            showBanner(err.message ?: "Bluetooth scan failed")
        }
    }

    fun connectObdDevice(device: PairedObdDevice) {
        obdDemoDriveJob?.cancel()
        obdStreamJob?.cancel()
        _uiState.update { it.copy(isConnectingExternal = true) }

        var firstPacketReceived = false
        obdStreamJob = viewModelScope.launch {
            obdClient.streamLiveTelemetry(device.address)
                .catch { err ->
                    _uiState.update { it.copy(isConnectingExternal = false) }
                    updateActiveVehicle { v ->
                        v.copy(
                            state = v.state.copy(
                                obdIsLiveStreaming = false,
                                statusSubtitle = "OBD-II Disconnected"
                            )
                        )
                    }
                    showBanner(err.message ?: "OBD-II Bluetooth connection lost")
                }
                .collect { snap ->
                    if (!firstPacketReceived) {
                        firstPacketReceived = true
                        _uiState.update { it.copy(isConnectingExternal = false) }
                        showBanner("Streaming live OBD-II from ${device.name}")
                    }
                    updateActiveVehicle { v ->
                        val st = v.state
                        val nextFuel = snap.fuelPercent ?: st.fuelPercent
                        val nextSpeed = snap.speedMph ?: st.obdSpeedMph
                        val nextRpm = snap.rpm ?: st.obdRpm
                        v.copy(
                            obdDeviceAddress = device.address,
                            capabilities = v.capabilities.copy(hasObdDiagnostics = true),
                            state = st.copy(
                                obdConnected = true,
                                obdConnectedDeviceName = device.name,
                                obdIsLiveStreaming = true,
                                obdIsDemoDrive = false,
                                obdRpm = nextRpm,
                                obdSpeedMph = nextSpeed,
                                obdThrottlePercent = snap.throttlePercent ?: st.obdThrottlePercent,
                                obdEngineLoadPercent = snap.engineLoadPercent ?: st.obdEngineLoadPercent,
                                obdBoostPsi = snap.boostPsi ?: st.obdBoostPsi,
                                obdCoolantTempF = snap.coolantTempF ?: st.obdCoolantTempF,
                                obdIntakeTempF = snap.intakeTempF ?: st.obdIntakeTempF,
                                fuelPercent = nextFuel,
                                fuelRangeMiles = (nextFuel * 3.8).roundToInt(),
                                obdBatteryVoltage = snap.batteryVoltage ?: st.obdBatteryVoltage,
                                obdInstantMpg = snap.instantMpg ?: st.obdInstantMpg,
                                dtcCodes = snap.dtcCodes ?: st.dtcCodes,
                                statusSubtitle = if (nextSpeed > 0) "Driving · $nextSpeed mph" else "OBD-II Live · ${device.name}",
                                lastUpdatedLabel = "Live"
                            )
                        )
                    }
                }
        }
    }

    fun disconnectObdStream() {
        obdStreamJob?.cancel()
        obdStreamJob = null
        obdClient.disconnect()
        updateActiveVehicle { v ->
            v.copy(
                state = v.state.copy(
                    obdIsLiveStreaming = false,
                    obdSpeedMph = 0,
                    obdThrottlePercent = 0,
                    obdInstantMpg = null,
                    statusSubtitle = "OBD-II Disconnected"
                )
            )
        }
        showBanner("Bluetooth OBD-II scanner disconnected")
    }

    /**
     * Smooth simulated live drive so users can preview the Tesla-style OBD-II display
     * before plugging an ELM327 scanner into their car.
     */
    fun toggleObdDemoDrive() {
        val active = _uiState.value.activeVehicle ?: return
        if (active.state.obdIsDemoDrive) {
            obdDemoDriveJob?.cancel()
            obdDemoDriveJob = null
            updateActiveVehicle { v ->
                v.copy(
                    state = v.state.copy(
                        obdIsDemoDrive = false,
                        obdSpeedMph = 0,
                        obdRpm = 760,
                        obdThrottlePercent = 0,
                        obdEngineLoadPercent = 18,
                        obdBoostPsi = -10.2,
                        obdInstantMpg = null,
                        statusSubtitle = "Parked"
                    )
                )
            }
            showBanner("Demo drive stopped")
            return
        }

        obdStreamJob?.cancel()
        obdClient.disconnect()
        showBanner("Live OBD-II Demo Drive started")

        obdDemoDriveJob = viewModelScope.launch {
            var phase = 0.0
            while (true) {
                phase += 0.09
                val wave = (sin(phase) + 1.0) / 2.0 // 0.0 .. 1.0
                val speed = (8 + wave * 64).roundToInt() // 8..72 mph
                val gearRatio = when {
                    speed < 20 -> 135
                    speed < 38 -> 88
                    speed < 55 -> 62
                    else -> 46
                }
                val rpm = (950 + speed * gearRatio + Random.nextInt(-60, 60)).coerceIn(850, 6400)
                val throttle = (14 + wave * 58).roundToInt().coerceIn(8, 92)
                val load = (24 + wave * 62).roundToInt().coerceIn(18, 96)
                val boost = ((-8.5 + wave * 17.5) * 10.0).roundToInt() / 10.0
                val instantMpg = ((38.0 - wave * 16.0) * 10.0).roundToInt() / 10.0

                updateActiveVehicle { v ->
                    v.copy(
                        capabilities = v.capabilities.copy(hasObdDiagnostics = true),
                        state = v.state.copy(
                            obdConnected = true,
                            obdIsLiveStreaming = false,
                            obdIsDemoDrive = true,
                            obdSpeedMph = speed,
                            obdRpm = rpm,
                            obdThrottlePercent = throttle,
                            obdEngineLoadPercent = load,
                            obdBoostPsi = boost,
                            obdCoolantTempF = 194,
                            obdIntakeTempF = 82,
                            obdBatteryVoltage = 14.2,
                            obdInstantMpg = instantMpg,
                            statusSubtitle = "Demo Drive · $speed mph",
                            lastUpdatedLabel = "Live"
                        )
                    )
                }
                delay(220L)
            }
        }
    }

    fun clearDtcCodes() {
        viewModelScope.launch {
            val active = _uiState.value.activeVehicle ?: return@launch
            if (active.state.obdIsLiveStreaming) {
                obdClient.clearDtcCodes()
            }
            updateActiveVehicle { it.copy(state = it.state.copy(dtcCodes = emptyList())) }
            showBanner("Diagnostic trouble codes cleared")
        }
    }

    fun clearSimulatedDtcCodes() = clearDtcCodes()

    // Smartcar live import
    fun importSmartcarVehicle(accessToken: String) {
        if (accessToken.isBlank()) {
            showBanner("Enter a Smartcar OAuth access token first")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isConnectingExternal = true) }
            val res = smartcarClient.fetchPrimaryVehicle(accessToken.trim())
            _uiState.update { it.copy(isConnectingExternal = false) }
            res.onSuccess { vehicle ->
                addVehicle(vehicle)
                showBanner("Imported ${vehicle.name} via Smartcar")
            }.onFailure { err ->
                showBanner("Smartcar error: ${err.message}")
            }
        }
    }

    fun addCompatibleCar(car: CompatibleCar) {
        addCustomVehicle(
            name = "${car.brand} ${car.model}",
            year = car.year,
            make = car.brand,
            model = car.model,
            bodyStyle = car.bodyStyle,
            paintHex = car.defaultPaintHex,
            powertrain = car.powertrain,
            connectionType = car.connectionType,
            capabilities = car.capabilities
        )
    }

    fun addCustomVehicle(
        name: String,
        year: Int,
        make: String,
        model: String,
        bodyStyle: BodyStyle,
        paintHex: Long,
        powertrain: PowertrainType,
        connectionType: ConnectionType,
        capabilities: VehicleCapabilities
    ) {
        val vehicle = Vehicle(
            id = "custom-${UUID.randomUUID().toString().take(8)}",
            name = name.ifBlank { "$make $model" },
            year = year,
            make = make.ifBlank { "Custom" },
            model = model.ifBlank { "Vehicle" },
            trim = powertrain.displayName,
            vin = "APEX${Random.nextInt(100000, 999999)}001",
            bodyStyle = bodyStyle,
            paintHex = paintHex,
            powertrain = powertrain,
            connectionType = connectionType,
            capabilities = capabilities,
            state = VehicleState(
                batteryPercent = 75,
                electricRangeMiles = if (powertrain == PowertrainType.PLUG_IN_HYBRID) 34 else 260,
                fuelPercent = 72,
                fuelRangeMiles = 290,
                oilLifePercent = 82,
                odometerMiles = 12500,
                statusSubtitle = when (connectionType) {
                    ConnectionType.OBD2_BLUETOOTH -> "Ready for OBD-II Bluetooth"
                    ConnectionType.SMARTCAR_API -> "Smartcar Cloud"
                    ConnectionType.SIMULATOR -> "Parked"
                }
            )
        )
        addVehicle(vehicle)
    }

    private fun addVehicle(vehicle: Vehicle) {
        _uiState.update { ui ->
            val updated = ui.vehicles + vehicle
            storage.saveVehicles(updated)
            storage.saveSelectedVehicleId(vehicle.id)
            ui.copy(
                vehicles = updated,
                selectedIndex = updated.lastIndex,
                showAddVehicle = false,
                activeSection = null
            )
        }
        showBanner("Added ${vehicle.name} to garage")
    }

    fun removeActiveVehicle() {
        _uiState.update { ui ->
            if (ui.vehicles.size <= 1) {
                showBanner("Garage must keep at least one vehicle")
                return@update ui
            }
            val updated = ui.vehicles.filterIndexed { i, _ -> i != ui.selectedIndex }
            val nextIdx = ui.selectedIndex.coerceAtMost(updated.lastIndex)
            storage.saveVehicles(updated)
            storage.saveSelectedVehicleId(updated[nextIdx].id)
            ui.copy(vehicles = updated, selectedIndex = nextIdx, activeSection = null)
        }
        showBanner("Vehicle removed")
    }

    fun resetDemoGarage() {
        val defaults = DemoGarageFactory.createDefaultGarage()
        storage.saveVehicles(defaults)
        storage.saveSelectedVehicleId(defaults.first().id)
        _uiState.update {
            it.copy(vehicles = defaults, selectedIndex = 0, activeSection = null)
        }
        showBanner("Demo garage restored")
    }

    // comma.ai openpilot auto-detection & real Params sync
    fun scanForLocalOpenpilot(customHost: String? = null, silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isConnectingExternal = true) }
            val detected = openpilotClient.detectLocalDevice(customHost)
            if (!silent) _uiState.update { it.copy(isConnectingExternal = false) }

            if (detected != null) {
                attachOpenpilotDevice(detected)
                showBanner("${detected.fork.displayName} detected: ${detected.deviceModel}")
            } else if (!silent) {
                showBanner("No openpilot / sunnypilot device found on local Wi-Fi")
            }
        }
    }

    fun connectOpenpilotViaCloud(jwtToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isConnectingExternal = true) }
            val res = openpilotClient.detectViaCommaCloud(jwtToken)
            _uiState.update { it.copy(isConnectingExternal = false) }
            res.onSuccess { device ->
                attachOpenpilotDevice(device)
                showBanner("Connected ${device.fork.displayName} (${device.deviceModel}) via comma.ai Cloud")
            }.onFailure { err ->
                showBanner("comma.ai error: ${err.message}")
            }
        }
    }

    fun simulateOpenpilotDevice(fork: OpenpilotFork = OpenpilotFork.STOCK_OPENPILOT) {
        val active = _uiState.value.activeVehicle ?: return
        val fingerprint = "${active.make.uppercase()}_${active.model.uppercase().replace(" ", "_")}_${active.year}"
        val isSunny = fork == OpenpilotFork.SUNNYPILOT
        val demoDevice = OpenpilotDeviceInfo(
            detected = true,
            fork = fork,
            connectionMode = OpenpilotConnectionMode.SIMULATED,
            dongleId = if (isSunny) "sp3x9d2b71c4a8f0" else "c3x8f4a29b10e7d4",
            deviceModel = "comma 3X",
            alias = "${active.name} ${fork.displayName}",
            openpilotVersion = if (isSunny) "0.9.8-sp" else "0.9.8",
            gitBranch = if (isSunny) "release-c3" else "release3",
            isOnline = true,
            carFingerprint = fingerprint
        )
        attachOpenpilotDevice(demoDevice)
        showBanner("Detected ${fork.displayName} on comma 3X — settings unlocked")
    }

    private fun attachOpenpilotDevice(device: OpenpilotDeviceInfo) {
        updateActiveVehicle { v ->
            v.copy(
                capabilities = v.capabilities.copy(hasOpenpilotDevice = true),
                state = v.state.copy(openpilotDevice = device)
            )
        }
    }

    fun disconnectOpenpilotDevice() {
        updateActiveVehicle { v ->
            v.copy(
                capabilities = v.capabilities.copy(hasOpenpilotDevice = false),
                state = v.state.copy(openpilotDevice = OpenpilotDeviceInfo())
            )
        }
        _uiState.update { it.copy(activeSection = null) }
        showBanner("openpilot device unpaired — menu hidden")
    }

    fun syncOpenpilotParams() {
        val vehicle = _uiState.value.activeVehicle ?: return
        val device = vehicle.state.openpilotDevice
        if (!device.detected) return

        viewModelScope.launch {
            _uiState.update { it.copy(isConnectingExternal = true) }
            when (device.connectionMode) {
                OpenpilotConnectionMode.COMMA_ATHENA -> {
                    val res = openpilotClient.fetchAthenaParams(device.dongleId, device.commaJwtToken)
                    res.onSuccess { map ->
                        if (map.isNotEmpty()) {
                            updateActiveVehicle { v ->
                                val curDev = v.state.openpilotDevice
                                val updatedSettings = OpenpilotSettings.fromParamMap(map, curDev.settings)
                                val updatedSunny = SunnypilotSettings.fromParamMap(map, curDev.sunnypilotSettings)
                                val detectedFork = OpenpilotClient.detectFork(
                                    gitBranch = curDev.gitBranch,
                                    version = curDev.openpilotVersion,
                                    params = map
                                )
                                v.copy(
                                    state = v.state.copy(
                                        openpilotDevice = curDev.copy(
                                            fork = detectedFork,
                                            settings = updatedSettings,
                                            sunnypilotSettings = updatedSunny
                                        )
                                    )
                                )
                            }
                        }
                        showBanner("Synced ${device.fork.displayName} params from comma.ai Cloud")
                    }.onFailure { err ->
                        showBanner("Sync failed: ${err.message}")
                    }
                }
                OpenpilotConnectionMode.LOCAL_WIFI -> {
                    val refreshed = openpilotClient.detectLocalDevice(
                        device.alias.ifBlank { null }
                    )
                    if (refreshed != null) {
                        attachOpenpilotDevice(refreshed)
                        showBanner("Synced params over local Wi-Fi")
                    } else {
                        showBanner("openpilot device unreachable on local Wi-Fi")
                    }
                }
                OpenpilotConnectionMode.SIMULATED -> {
                    delay(350)
                    showBanner("openpilot params synced (Demo comma 3X)")
                }
                OpenpilotConnectionMode.NONE -> Unit
            }
            _uiState.update { it.copy(isConnectingExternal = false) }
        }
    }

    fun updateOpenpilotToggle(paramKey: String, enabled: Boolean) {
        val vehicle = _uiState.value.activeVehicle ?: return
        val device = vehicle.state.openpilotDevice
        if (!device.detected) return

        updateActiveVehicle { v ->
            val cur = v.state.openpilotDevice.settings
            val next = when (paramKey) {
                OpenpilotParamKeys.OPENPILOT_ENABLED -> cur.copy(openpilotEnabled = enabled)
                OpenpilotParamKeys.EXPERIMENTAL_MODE -> cur.copy(experimentalMode = enabled)
                OpenpilotParamKeys.DISENGAGE_ON_ACCELERATOR -> cur.copy(disengageOnAccelerator = enabled)
                OpenpilotParamKeys.LANE_DEPARTURE_WARNING -> cur.copy(laneDepartureWarning = enabled)
                OpenpilotParamKeys.ALWAYS_ON_DM -> cur.copy(alwaysOnDriverMonitoring = enabled)
                OpenpilotParamKeys.RECORD_FRONT -> cur.copy(recordDriverCamera = enabled)
                OpenpilotParamKeys.IS_METRIC -> cur.copy(isMetric = enabled)
                OpenpilotParamKeys.ALPHA_LONGITUDINAL -> cur.copy(alphaLongitudinalEnabled = enabled)
                OpenpilotParamKeys.SSH_ENABLED -> cur.copy(sshEnabled = enabled)
                OpenpilotParamKeys.QUIET_DRIVE -> cur.copy(quietDrive = enabled)
                else -> cur
            }
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(settings = next)))
        }

        val paramValue = if (enabled) "1" else "0"
        viewModelScope.launch {
            val res = openpilotClient.pushParamUpdate(device, paramKey, paramValue)
            if (res.isSuccess) {
                showBanner("$paramKey = $paramValue")
            } else {
                showBanner("Saved locally; device sync failed: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun updateOpenpilotPersonality(personality: OpenpilotPersonality) {
        val vehicle = _uiState.value.activeVehicle ?: return
        val device = vehicle.state.openpilotDevice
        if (!device.detected) return

        updateActiveVehicle { v ->
            val next = v.state.openpilotDevice.settings.copy(personality = personality)
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(settings = next)))
        }
        viewModelScope.launch {
            val res = openpilotClient.pushParamUpdate(
                device,
                OpenpilotParamKeys.LONGITUDINAL_PERSONALITY,
                personality.paramValue.toString()
            )
            if (res.isSuccess) {
                showBanner("Driving Personality: ${personality.label}")
            } else {
                showBanner("Saved locally; device sync failed: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    // sunnypilot-specific live Params updates
    fun updateSunnypilotToggle(paramKey: String, enabled: Boolean) {
        val vehicle = _uiState.value.activeVehicle ?: return
        val device = vehicle.state.openpilotDevice
        if (!device.detected || !device.isSunnypilot) return

        updateActiveVehicle { v ->
            val cur = v.state.openpilotDevice.sunnypilotSettings
            val next = when (paramKey) {
                SunnypilotParamKeys.ENABLE_MADS -> cur.copy(enableMads = enabled)
                SunnypilotParamKeys.MADS_MAIN_ENABLED -> cur.copy(madsMainEnabled = enabled)
                SunnypilotParamKeys.MADS_LANE_CHANGE_ASSIST -> cur.copy(madsLaneChangeAssist = enabled)
                SunnypilotParamKeys.NEURAL_NETWORK_LATERAL -> cur.copy(neuralNetworkLateralControl = enabled)
                SunnypilotParamKeys.DYNAMIC_EXPERIMENTAL -> cur.copy(dynamicExperimentalControl = enabled)
                SunnypilotParamKeys.SPEED_LIMIT_CONTROL -> cur.copy(speedLimitControl = enabled)
                SunnypilotParamKeys.VISION_TURN_CONTROL -> cur.copy(visionTurnControl = enabled)
                SunnypilotParamKeys.MAP_TURN_CONTROL -> cur.copy(mapTurnControl = enabled)
                SunnypilotParamKeys.HANDS_ON_WHEEL_MONITOR -> cur.copy(handsOnWheelMonitoring = enabled)
                else -> cur
            }
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(sunnypilotSettings = next)))
        }

        val value = if (enabled) "1" else "0"
        viewModelScope.launch {
            val res = openpilotClient.pushParamUpdate(device, paramKey, value)
            if (res.isSuccess) {
                showBanner("sunnypilot · $paramKey = $value")
            } else {
                showBanner("Saved locally; sync failed: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun updateSunnypilotSlcPolicy(policy: SunnypilotSlcPolicy) {
        val device = _uiState.value.activeVehicle?.state?.openpilotDevice ?: return
        if (!device.detected || !device.isSunnypilot) return
        updateActiveVehicle { v ->
            val next = v.state.openpilotDevice.sunnypilotSettings.copy(speedLimitPolicy = policy)
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(sunnypilotSettings = next)))
        }
        viewModelScope.launch {
            openpilotClient.pushParamUpdate(device, SunnypilotParamKeys.SPEED_LIMIT_POLICY, policy.paramValue.toString())
            showBanner("Speed Limit Policy: ${policy.label}")
        }
    }

    fun updateSunnypilotSlcOffset(offsetMph: Int) {
        val clamped = offsetMph.coerceIn(-5, 15)
        val device = _uiState.value.activeVehicle?.state?.openpilotDevice ?: return
        if (!device.detected || !device.isSunnypilot) return
        updateActiveVehicle { v ->
            val next = v.state.openpilotDevice.sunnypilotSettings.copy(speedLimitOffsetMph = clamped)
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(sunnypilotSettings = next)))
        }
        viewModelScope.launch {
            openpilotClient.pushParamUpdate(device, SunnypilotParamKeys.SPEED_LIMIT_OFFSET, clamped.toString())
        }
    }

    fun updateSunnypilotLaneMode(mode: SunnypilotLaneMode) {
        val device = _uiState.value.activeVehicle?.state?.openpilotDevice ?: return
        if (!device.detected || !device.isSunnypilot) return
        updateActiveVehicle { v ->
            val next = v.state.openpilotDevice.sunnypilotSettings.copy(laneMode = mode)
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(sunnypilotSettings = next)))
        }
        viewModelScope.launch {
            openpilotClient.pushParamUpdate(device, SunnypilotParamKeys.DYNAMIC_LANE_PROFILE, mode.paramValue.toString())
            showBanner("Lane Mode: ${mode.label}")
        }
    }

    fun updateSunnypilotDrivingModel(modelName: String) {
        val device = _uiState.value.activeVehicle?.state?.openpilotDevice ?: return
        if (!device.detected || !device.isSunnypilot) return
        updateActiveVehicle { v ->
            val next = v.state.openpilotDevice.sunnypilotSettings.copy(customDrivingModel = modelName)
            v.copy(state = v.state.copy(openpilotDevice = v.state.openpilotDevice.copy(sunnypilotSettings = next)))
        }
        viewModelScope.launch {
            openpilotClient.pushParamUpdate(device, SunnypilotParamKeys.CUSTOM_DRIVING_MODEL, modelName)
            showBanner("Driving Model: $modelName")
        }
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = it.updateState.copy(
                        isChecking = true,
                        statusText = "Checking GitHub Releases…"
                    )
                )
            }
            val result = appUpdater.checkForUpdate(
                repoSlug = BuildConfig.GITHUB_REPO,
                currentVersion = BuildConfig.VERSION_NAME
            )
            result.onSuccess { check ->
                when (check) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        _uiState.update {
                            it.copy(
                                updateState = it.updateState.copy(
                                    isChecking = false,
                                    availableRelease = check.release,
                                    downloadedApk = null,
                                    statusText = "Update available · ${check.release.tagName}"
                                )
                            )
                        }
                        if (!silent) showBanner("Software update ${check.release.tagName} is ready")
                    }
                    is UpdateCheckResult.UpToDate -> {
                        _uiState.update {
                            it.copy(
                                updateState = it.updateState.copy(
                                    isChecking = false,
                                    availableRelease = null,
                                    statusText = "v${BuildConfig.VERSION_NAME} · Up to date"
                                )
                            )
                        }
                        if (!silent) showBanner("ApexDrive v${BuildConfig.VERSION_NAME} is up to date")
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateState = it.updateState.copy(
                            isChecking = false,
                            statusText = "v${BuildConfig.VERSION_NAME} · Tap to check"
                        )
                    )
                }
                if (!silent) showBanner("Update check failed: ${err.message}")
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _uiState.value.updateState
        val release = current.availableRelease ?: return

        // If already downloaded, launch Android installer immediately
        val cached = current.downloadedApk
        if (cached != null && cached.exists()) {
            launchInstaller(cached)
            return
        }
        if (current.isDownloading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = it.updateState.copy(
                        isDownloading = true,
                        downloadProgress = 0f,
                        statusText = "Downloading ${release.tagName}…"
                    )
                )
            }
            val downloadRes = appUpdater.downloadApk(release) { progress ->
                _uiState.update {
                    it.copy(
                        updateState = it.updateState.copy(
                            downloadProgress = progress,
                            statusText = "Downloading ${(progress * 100).roundToInt()}%"
                        )
                    )
                }
            }
            downloadRes.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        updateState = it.updateState.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadedApk = apkFile,
                            statusText = "Ready to install ${release.tagName}"
                        )
                    )
                }
                launchInstaller(apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateState = it.updateState.copy(
                            isDownloading = false,
                            statusText = "Download failed · Retry"
                        )
                    )
                }
                showBanner("Download failed: ${err.message}")
            }
        }
    }

    private fun launchInstaller(apkFile: File) {
        when (appUpdater.installApk(apkFile)) {
            InstallLaunchResult.LAUNCHED_INSTALLER -> {
                showBanner("Opening Android installer…")
            }
            InstallLaunchResult.OPENED_PERMISSION_SETTINGS -> {
                showBanner("Allow installs from ApexDrive, then tap Install Update again")
            }
            InstallLaunchResult.FAILED -> {
                showBanner("Could not start package installer")
            }
        }
    }

    override fun onCleared() {
        obdStreamJob?.cancel()
        obdDemoDriveJob?.cancel()
        obdClient.disconnect()
        super.onCleared()
    }
}
