package com.apexdrive.app.auto

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.apexdrive.app.R
import com.apexdrive.app.data.obd.Obd2BluetoothClient
import com.apexdrive.app.data.openpilot.OpenpilotClient
import com.apexdrive.app.domain.model.OpenpilotParamKeys
import com.apexdrive.app.domain.model.OpenpilotPersonality
import com.apexdrive.app.domain.model.SunnypilotParamKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Adaptive Android Auto Controls Grid — displays ONLY controls supported by this vehicle.
 */
class AutoControlsScreen(carContext: CarContext) : Screen(carContext) {
    private val store = AutoGarageStore(carContext)

    override fun onGetTemplate(): Template {
        val v = store.getActiveVehicle()
        val caps = v.capabilities
        val st = v.state
        val grid = ItemList.Builder()

        if (caps.hasRemoteLock) {
            grid.addItem(
                GridItem.Builder()
                    .setTitle(if (st.isLocked) "Unlock Doors" else "Lock Doors")
                    .setText(if (st.isLocked) "Locked" else "Unlocked")
                    .setImage(icon(R.drawable.ic_auto_lock))
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            cur.copy(state = cur.state.copy(isLocked = !cur.state.isLocked))
                        }
                        toast(if (updated.state.isLocked) "Doors locked" else "Doors unlocked")
                        invalidate()
                    }
                    .build()
            )
        }

        if (caps.hasRemoteStart) {
            grid.addItem(
                GridItem.Builder()
                    .setTitle(if (st.isEngineRunning) "Stop Engine" else "Remote Start")
                    .setText(if (st.isEngineRunning) "Running" else "Off")
                    .setImage(icon(R.drawable.ic_auto_speed))
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            val next = !cur.state.isEngineRunning
                            cur.copy(state = cur.state.copy(isEngineRunning = next, obdRpm = if (next) 800 else 0))
                        }
                        toast(if (updated.state.isEngineRunning) "Remote engine start active" else "Engine stopped")
                        invalidate()
                    }
                    .build()
            )
        }

        if (caps.hasFrunk) {
            grid.addItem(
                GridItem.Builder()
                    .setTitle("Frunk")
                    .setText(if (st.isFrunkOpen) "Open" else "Closed")
                    .setImage(icon(R.drawable.ic_auto_car))
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            cur.copy(state = cur.state.copy(isFrunkOpen = !cur.state.isFrunkOpen))
                        }
                        toast(if (updated.state.isFrunkOpen) "Frunk opened" else "Frunk closed")
                        invalidate()
                    }
                    .build()
            )
        }

        if (caps.hasPowerTrunk) {
            grid.addItem(
                GridItem.Builder()
                    .setTitle("Trunk")
                    .setText(if (st.isTrunkOpen) "Open" else "Closed")
                    .setImage(icon(R.drawable.ic_auto_car))
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            cur.copy(state = cur.state.copy(isTrunkOpen = !cur.state.isTrunkOpen))
                        }
                        toast(if (updated.state.isTrunkOpen) "Trunk opened" else "Trunk closed")
                        invalidate()
                    }
                    .build()
            )
        }

        if (caps.hasWindowVent) {
            grid.addItem(
                GridItem.Builder()
                    .setTitle("Vent Windows")
                    .setText(if (st.areWindowsVented) "Vented" else "Closed")
                    .setImage(icon(R.drawable.ic_auto_climate))
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            cur.copy(state = cur.state.copy(areWindowsVented = !cur.state.areWindowsVented))
                        }
                        toast(if (updated.state.areWindowsVented) "Windows vented" else "Windows closed")
                        invalidate()
                    }
                    .build()
            )
        }

        if (caps.hasHornAndLights) {
            grid.addItem(
                GridItem.Builder()
                    .setTitle("Flash & Honk")
                    .setText("Locate car")
                    .setImage(icon(R.drawable.ic_auto_bolt))
                    .setOnClickListener {
                        toast("Lights flashed & horn honked")
                    }
                    .build()
            )
        }

        return GridTemplate.Builder()
            .setTitle("${v.name} · Controls")
            .setHeaderAction(Action.BACK)
            .setSingleList(grid.build())
            .build()
    }

    private fun icon(resId: Int) = CarIcon.Builder(IconCompat.createWithResource(carContext, resId)).build()
    private fun toast(msg: String) = CarToast.makeText(carContext, msg, CarToast.LENGTH_SHORT).show()
}

/**
 * Android Auto Climate Screen (PaneTemplate).
 */
class AutoClimateScreen(carContext: CarContext) : Screen(carContext) {
    private val store = AutoGarageStore(carContext)

    override fun onGetTemplate(): Template {
        val v = store.getActiveVehicle()
        val st = v.state

        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle(if (st.isClimateOn) "Climate On · Target ${st.targetTempF}°F" else "Climate Off")
                    .addText("Interior ${st.cabinTempF}°F · Exterior ${st.outsideTempF}°F")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Defrost & Mode")
                    .addText("Defrost: ${if (st.isDefrostOn) "On" else "Off"} · Keeper: ${st.climateKeeperMode.label}")
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(if (st.isClimateOn) "Turn Off" else "Turn On")
                    .setBackgroundColor(if (st.isClimateOn) CarColor.BLUE else CarColor.DEFAULT)
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            cur.copy(state = cur.state.copy(isClimateOn = !cur.state.isClimateOn))
                        }
                        CarToast.makeText(
                            carContext,
                            if (updated.state.isClimateOn) "Climate turned on" else "Climate turned off",
                            CarToast.LENGTH_SHORT
                        ).show()
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Warmer (+2°)")
                    .setOnClickListener {
                        store.updateActiveVehicle { cur ->
                            val next = (cur.state.targetTempF + 2).coerceAtMost(82)
                            cur.copy(state = cur.state.copy(targetTempF = next, isClimateOn = true))
                        }
                        invalidate()
                    }
                    .build()
            )
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle("${v.name} · Climate")
            .setHeaderAction(Action.BACK)
            .build()
    }
}

/**
 * Android Auto EV Charging / Gas Fuel Screen.
 */
class AutoEnergyScreen(
    carContext: CarContext,
    private val showElectric: Boolean
) : Screen(carContext) {
    private val store = AutoGarageStore(carContext)

    override fun onGetTemplate(): Template {
        val v = store.getActiveVehicle()
        val st = v.state
        val paneBuilder = Pane.Builder()

        if (showElectric) {
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle("${st.batteryPercent}% Battery · ${st.electricRangeMiles} mi")
                    .addText(
                        if (st.isCharging) "Charging at ${st.chargeRateKw} kW (${st.timeToFullMinutes} min left)"
                        else "Charge Limit: ${st.chargeLimitPercent}% · ${st.chargeAmps} A"
                    )
                    .build()
            )
            paneBuilder.addAction(
                Action.Builder()
                    .setTitle(if (st.isCharging) "Stop Charging" else "Start Charging")
                    .setBackgroundColor(if (st.isCharging) CarColor.DEFAULT else CarColor.GREEN)
                    .setOnClickListener {
                        val updated = store.updateActiveVehicle { cur ->
                            cur.copy(state = cur.state.copy(isCharging = !cur.state.isCharging))
                        }
                        CarToast.makeText(
                            carContext,
                            if (updated.state.isCharging) "Charging started" else "Charging stopped",
                            CarToast.LENGTH_SHORT
                        ).show()
                        invalidate()
                    }
                    .build()
            )
        } else {
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle("${st.fuelPercent}% Fuel · ${st.fuelRangeMiles} mi to empty")
                    .addText("Average Economy: ${String.format("%.1f", st.obdAverageMpg)} MPG")
                    .build()
            )
            if (v.capabilities.hasOilLifeMonitor) {
                paneBuilder.addRow(
                    Row.Builder()
                        .setTitle("Engine Oil Life: ${st.oilLifePercent}%")
                        .addText("Odometer: ${"%,d".format(st.odometerMiles)} mi")
                        .build()
                )
            }
        }

        return PaneTemplate.Builder(paneBuilder.build())
            .setTitle(if (showElectric) "${v.name} · Charging" else "${v.name} · Fuel & Range")
            .setHeaderAction(Action.BACK)
            .build()
    }
}

/**
 * Live Bluetooth OBD-II Telemetry right on the car's Android Auto screen!
 * Streams real ELM327 data (Speed, RPM, Throttle, Boost PSI, Coolant, 12V, Fuel, DTCs)
 * or runs a live Demo Drive preview.
 */
class AutoObdTelemetryScreen(carContext: CarContext) : Screen(carContext) {
    private val store = AutoGarageStore(carContext)
    private val obdClient = Obd2BluetoothClient(carContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var streamJob: Job? = null

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                stopAllStreams()
                scope.cancel()
            }
        })
    }

    override fun onGetTemplate(): Template {
        val v = store.getActiveVehicle()
        val st = v.state

        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("${st.obdSpeedMph} MPH · ${"%,d".format(st.obdRpm)} RPM")
                    .addText("Throttle ${st.obdThrottlePercent}% · Load ${st.obdEngineLoadPercent}% · Boost ${String.format("%+.1f", st.obdBoostPsi)} psi")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Coolant ${st.obdCoolantTempF}°F · 12V ${String.format("%.1f", st.obdBatteryVoltage)}V")
                    .addText("Fuel ${st.fuelPercent}% · MPG ${String.format("%.1f", st.obdInstantMpg ?: st.obdAverageMpg)} · DTCs: ${st.dtcCodes.size}")
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(if (st.obdIsLiveStreaming) "Disconnect OBD" else "Connect OBD-II")
                    .setBackgroundColor(if (st.obdIsLiveStreaming) CarColor.RED else CarColor.BLUE)
                    .setOnClickListener {
                        if (st.obdIsLiveStreaming) {
                            stopAllStreams()
                            store.updateActiveVehicle { cur ->
                                cur.copy(state = cur.state.copy(obdIsLiveStreaming = false))
                            }
                            CarToast.makeText(carContext, "OBD-II scanner disconnected", CarToast.LENGTH_SHORT).show()
                            invalidate()
                        } else {
                            connectFirstPairedObd()
                        }
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(if (st.obdIsDemoDrive) "Stop Demo" else "Demo Drive")
                    .setOnClickListener { toggleDemoDrive() }
                    .build()
            )
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle("${v.name} · OBD-II Live")
            .setHeaderAction(Action.BACK)
            .build()
    }

    private fun connectFirstPairedObd() {
        val res = obdClient.getPairedDevices()
        res.onFailure { err ->
            CarToast.makeText(carContext, err.message ?: "Enable Bluetooth on phone", CarToast.LENGTH_LONG).show()
            return
        }
        val devices = res.getOrDefault(emptyList())
        val v = store.getActiveVehicle()
        val chosen = devices.firstOrNull { it.address == v.obdDeviceAddress }
            ?: devices.firstOrNull { it.isLikelyObdAdapter }
            ?: devices.firstOrNull()

        if (chosen == null) {
            CarToast.makeText(carContext, "Pair your ELM327 scanner in phone Bluetooth settings first", CarToast.LENGTH_LONG).show()
            return
        }

        stopAllStreams()
        CarToast.makeText(carContext, "Connecting to ${chosen.name}…", CarToast.LENGTH_SHORT).show()

        streamJob = scope.launch {
            obdClient.streamLiveTelemetry(chosen.address)
                .catch { err ->
                    store.updateActiveVehicle { cur ->
                        cur.copy(state = cur.state.copy(obdIsLiveStreaming = false))
                    }
                    CarToast.makeText(carContext, err.message ?: "OBD-II disconnected", CarToast.LENGTH_SHORT).show()
                    invalidate()
                }
                .collect { snap ->
                    store.updateActiveVehicle { cur ->
                        val s = cur.state
                        cur.copy(
                            obdDeviceAddress = chosen.address,
                            state = s.copy(
                                obdConnected = true,
                                obdConnectedDeviceName = chosen.name,
                                obdIsLiveStreaming = true,
                                obdIsDemoDrive = false,
                                obdRpm = snap.rpm ?: s.obdRpm,
                                obdSpeedMph = snap.speedMph ?: s.obdSpeedMph,
                                obdThrottlePercent = snap.throttlePercent ?: s.obdThrottlePercent,
                                obdEngineLoadPercent = snap.engineLoadPercent ?: s.obdEngineLoadPercent,
                                obdBoostPsi = snap.boostPsi ?: s.obdBoostPsi,
                                obdCoolantTempF = snap.coolantTempF ?: s.obdCoolantTempF,
                                fuelPercent = snap.fuelPercent ?: s.fuelPercent,
                                obdBatteryVoltage = snap.batteryVoltage ?: s.obdBatteryVoltage,
                                obdInstantMpg = snap.instantMpg ?: s.obdInstantMpg,
                                dtcCodes = snap.dtcCodes ?: s.dtcCodes
                            )
                        )
                    }
                    invalidate()
                }
        }
    }

    private fun toggleDemoDrive() {
        val current = store.getActiveVehicle()
        if (current.state.obdIsDemoDrive) {
            stopAllStreams()
            store.updateActiveVehicle { cur ->
                cur.copy(state = cur.state.copy(obdIsDemoDrive = false, obdSpeedMph = 0, obdRpm = 760))
            }
            invalidate()
            return
        }
        stopAllStreams()
        streamJob = scope.launch {
            var phase = 0.0
            while (true) {
                phase += 0.25
                val wave = (sin(phase) + 1.0) / 2.0
                val speed = (10 + wave * 60).roundToInt()
                val rpm = (1100 + speed * 58 + Random.nextInt(-50, 50)).coerceIn(900, 6200)
                val throttle = (18 + wave * 52).roundToInt()
                val boost = ((-7.5 + wave * 15.0) * 10.0).roundToInt() / 10.0
                store.updateActiveVehicle { cur ->
                    cur.copy(
                        state = cur.state.copy(
                            obdIsDemoDrive = true,
                            obdIsLiveStreaming = false,
                            obdSpeedMph = speed,
                            obdRpm = rpm,
                            obdThrottlePercent = throttle,
                            obdBoostPsi = boost,
                            obdBatteryVoltage = 14.2
                        )
                    )
                }
                invalidate()
                delay(1200L)
            }
        }
    }

    private fun stopAllStreams() {
        streamJob?.cancel()
        streamJob = null
        obdClient.disconnect()
    }
}

/**
 * Android Auto openpilot / sunnypilot live settings controller.
 * Only reachable when an openpilot or sunnypilot device is detected.
 */
class AutoOpenpilotScreen(carContext: CarContext) : Screen(carContext) {
    private val store = AutoGarageStore(carContext)
    private val client = OpenpilotClient()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                scope.cancel()
            }
        })
    }

    override fun onGetTemplate(): Template {
        val v = store.getActiveVehicle()
        val dev = v.state.openpilotDevice
        val op = dev.settings
        val sp = dev.sunnypilotSettings
        val list = ItemList.Builder()

        list.addItem(
            Row.Builder()
                .setTitle("Enable ${dev.fork.displayName}")
                .addText(if (op.openpilotEnabled) "Enabled · Tap to disable" else "Dashcam Only · Tap to enable")
                .setOnClickListener {
                    val next = !op.openpilotEnabled
                    store.updateActiveVehicle { cur ->
                        val d = cur.state.openpilotDevice
                        cur.copy(state = cur.state.copy(openpilotDevice = d.copy(settings = d.settings.copy(openpilotEnabled = next))))
                    }
                    pushParam(OpenpilotParamKeys.OPENPILOT_ENABLED, if (next) "1" else "0", "${dev.fork.displayName}: ${if (next) "On" else "Off"}")
                }
                .build()
        )

        list.addItem(
            Row.Builder()
                .setTitle("Driving Personality: ${op.personality.label}")
                .addText("${op.personality.followDesc} · Tap to cycle")
                .setOnClickListener {
                    val entries = OpenpilotPersonality.entries
                    val next = entries[(entries.indexOf(op.personality) + 1) % entries.size]
                    store.updateActiveVehicle { cur ->
                        val d = cur.state.openpilotDevice
                        cur.copy(state = cur.state.copy(openpilotDevice = d.copy(settings = d.settings.copy(personality = next))))
                    }
                    pushParam(OpenpilotParamKeys.LONGITUDINAL_PERSONALITY, next.paramValue.toString(), "Personality: ${next.label}")
                }
                .build()
        )

        list.addItem(
            Row.Builder()
                .setTitle("Experimental Mode")
                .addText(if (op.experimentalMode) "Active (E2E Alpha) · Tap to turn off" else "Off · Tap to enable")
                .setOnClickListener {
                    val next = !op.experimentalMode
                    store.updateActiveVehicle { cur ->
                        val d = cur.state.openpilotDevice
                        cur.copy(state = cur.state.copy(openpilotDevice = d.copy(settings = d.settings.copy(experimentalMode = next))))
                    }
                    pushParam(OpenpilotParamKeys.EXPERIMENTAL_MODE, if (next) "1" else "0", "Experimental Mode: ${if (next) "On" else "Off"}")
                }
                .build()
        )

        // sunnypilot-exclusive Android Auto rows (omitted automatically on stock openpilot)
        if (dev.isSunnypilot) {
            list.addItem(
                Row.Builder()
                    .setTitle("MADS (Always-On Steering)")
                    .addText(if (sp.enableMads) "Enabled · Tap to disable" else "Off · Tap to enable")
                    .setOnClickListener {
                        val next = !sp.enableMads
                        store.updateActiveVehicle { cur ->
                            val d = cur.state.openpilotDevice
                            cur.copy(state = cur.state.copy(openpilotDevice = d.copy(sunnypilotSettings = d.sunnypilotSettings.copy(enableMads = next))))
                        }
                        pushParam(SunnypilotParamKeys.ENABLE_MADS, if (next) "1" else "0", "MADS: ${if (next) "On" else "Off"}")
                    }
                    .build()
            )

            list.addItem(
                Row.Builder()
                    .setTitle("NNLC & Vision Turn Control")
                    .addText("NNLC: ${if (sp.neuralNetworkLateralControl) "On" else "Off"} · V-TSC: ${if (sp.visionTurnControl) "On" else "Off"}")
                    .setOnClickListener {
                        val next = !sp.neuralNetworkLateralControl
                        store.updateActiveVehicle { cur ->
                            val d = cur.state.openpilotDevice
                            cur.copy(state = cur.state.copy(openpilotDevice = d.copy(sunnypilotSettings = d.sunnypilotSettings.copy(neuralNetworkLateralControl = next))))
                        }
                        pushParam(SunnypilotParamKeys.NEURAL_NETWORK_LATERAL, if (next) "1" else "0", "NNLC: ${if (next) "On" else "Off"}")
                    }
                    .build()
            )

            list.addItem(
                Row.Builder()
                    .setTitle("Speed Limit Control (SLC)")
                    .addText(if (sp.speedLimitControl) "On (${sp.speedLimitPolicy.label}, +${sp.speedLimitOffsetMph} mph)" else "Off · Tap to enable")
                    .setOnClickListener {
                        val next = !sp.speedLimitControl
                        store.updateActiveVehicle { cur ->
                            val d = cur.state.openpilotDevice
                            cur.copy(state = cur.state.copy(openpilotDevice = d.copy(sunnypilotSettings = d.sunnypilotSettings.copy(speedLimitControl = next))))
                        }
                        pushParam(SunnypilotParamKeys.SPEED_LIMIT_CONTROL, if (next) "1" else "0", "Speed Limit Control: ${if (next) "On" else "Off"}")
                    }
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle("${dev.fork.displayName} · ${dev.deviceModel}")
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }

    private fun pushParam(key: String, value: String, toastMsg: String) {
        val dev = store.getActiveVehicle().state.openpilotDevice
        CarToast.makeText(carContext, toastMsg, CarToast.LENGTH_SHORT).show()
        invalidate()
        scope.launch {
            client.pushParamUpdate(dev, key, value)
        }
    }
}

/**
 * Nearby Chargers / Gas Stations list in Android Auto.
 */
class AutoStationsScreen(carContext: CarContext) : Screen(carContext) {
    private val store = AutoGarageStore(carContext)

    override fun onGetTemplate(): Template {
        val v = store.getActiveVehicle()
        val list = ItemList.Builder()
        v.state.nearbyStations.take(6).forEach { station ->
            list.addItem(
                Row.Builder()
                    .setTitle(station.name)
                    .addText("${station.distanceMiles} mi · ${station.detail}")
                    .setImage(
                        CarIcon.Builder(
                            IconCompat.createWithResource(
                                carContext,
                                if (station.isCharger) R.drawable.ic_auto_bolt else R.drawable.ic_auto_gas
                            )
                        ).build()
                    )
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle(if (v.capabilities.hasBatteryCharging && !v.capabilities.hasFuelTank) "Nearby Chargers" else "Nearby Stations")
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }
}
