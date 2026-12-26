package com.apexdrive.app.auto

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.apexdrive.app.R
import com.apexdrive.app.domain.model.Vehicle

/**
 * Main Android Auto home dashboard for ApexDrive.
 * Dynamically adapts its menu items to the active vehicle's capabilities:
 * - Gas cars hide EV Charging
 * - EVs hide Gas Fuel Tank
 * - openpilot / sunnypilot only appears when a comma device is detected
 */
class AutoHomeScreen(carContext: CarContext) : Screen(carContext) {

    private val store = AutoGarageStore(carContext)

    override fun onGetTemplate(): Template {
        val vehicles = store.loadAllVehicles()
        val vehicle = store.getActiveVehicle()
        val caps = vehicle.capabilities
        val st = vehicle.state

        val destinations = AutoMenuResolver.resolveDestinations(
            capabilities = caps,
            hasStations = st.nearbyStations.isNotEmpty()
        )

        val listBuilder = ItemList.Builder()

        destinations.forEach { dest ->
            when (dest) {
                AutoDestination.OBD_LIVE -> {
                    val subtitle = when {
                        st.obdIsLiveStreaming -> "Live Bluetooth · ${st.obdSpeedMph} mph · ${st.obdRpm} RPM"
                        st.obdIsDemoDrive -> "Demo Drive · ${st.obdSpeedMph} mph · ${st.obdRpm} RPM"
                        else -> "${st.obdRpm} RPM · ${st.obdCoolantTempF}°F · Tap to stream OBD-II"
                    }
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle("Live OBD-II Telemetry")
                            .addText(subtitle)
                            .setImage(carIcon(R.drawable.ic_auto_speed))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoObdTelemetryScreen(carContext))
                            }
                            .build()
                    )
                }

                AutoDestination.CONTROLS -> {
                    val lockStr = if (caps.hasRemoteLock) {
                        if (st.isLocked) "Locked" else "Unlocked"
                    } else "Vehicle Hardware"
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle("Vehicle Controls")
                            .addText("$lockStr · ${st.statusSubtitle}")
                            .setImage(carIcon(R.drawable.ic_auto_car))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoControlsScreen(carContext))
                            }
                            .build()
                    )
                }

                AutoDestination.CLIMATE -> {
                    val climateStr = if (st.isClimateOn) {
                        "On · Target ${st.targetTempF}°F (Interior ${st.cabinTempF}°F)"
                    } else {
                        "Off · Interior ${st.cabinTempF}°F"
                    }
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle("Climate")
                            .addText(climateStr)
                            .setImage(carIcon(R.drawable.ic_auto_climate))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoClimateScreen(carContext))
                            }
                            .build()
                    )
                }

                AutoDestination.CHARGING -> {
                    val chargeStr = if (st.isCharging) {
                        "Charging ${st.batteryPercent}% · ${st.electricRangeMiles} mi (${st.chargeRateKw} kW)"
                    } else {
                        "${st.batteryPercent}% · ${st.electricRangeMiles} mi · Limit ${st.chargeLimitPercent}%"
                    }
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle("EV Charging")
                            .addText(chargeStr)
                            .setImage(carIcon(R.drawable.ic_auto_bolt))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoEnergyScreen(carContext, showElectric = true))
                            }
                            .build()
                    )
                }

                AutoDestination.FUEL -> {
                    val fuelStr = "${st.fuelPercent}% · ${st.fuelRangeMiles} mi to empty · Oil ${st.oilLifePercent}%"
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle("Fuel & Range")
                            .addText(fuelStr)
                            .setImage(carIcon(R.drawable.ic_auto_gas))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoEnergyScreen(carContext, showElectric = false))
                            }
                            .build()
                    )
                }

                AutoDestination.OPENPILOT -> {
                    val op = st.openpilotDevice
                    val summary = if (op.isSunnypilot) {
                        "MADS ${if (op.sunnypilotSettings.enableMads) "On" else "Off"} · ${op.settings.personality.label}"
                    } else {
                        "${if (op.settings.openpilotEnabled) "Enabled" else "Dashcam Only"} · ${op.settings.personality.label}"
                    }
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle(op.fork.displayName)
                            .addText("${op.deviceModel} · $summary")
                            .setImage(carIcon(R.drawable.ic_auto_autopilot))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoOpenpilotScreen(carContext))
                            }
                            .build()
                    )
                }

                AutoDestination.STATIONS -> {
                    val label = when {
                        caps.hasBatteryCharging && caps.hasFuelTank -> "Nearby Chargers & Gas"
                        caps.hasBatteryCharging -> "Nearby Chargers"
                        else -> "Nearby Gas Stations"
                    }
                    val top = st.nearbyStations.firstOrNull()
                    val sub = top?.let { "${it.name} (${it.distanceMiles} mi)" } ?: st.locationLabel
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle(label)
                            .addText(sub)
                            .setImage(carIcon(R.drawable.ic_auto_location))
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(AutoStationsScreen(carContext))
                            }
                            .build()
                    )
                }
            }
        }

        val actionStripBuilder = ActionStrip.Builder()
        if (vehicles.size > 1) {
            actionStripBuilder.addAction(
                Action.Builder()
                    .setTitle("Switch Car")
                    .setOnClickListener {
                        val next = store.cycleActiveVehicle()
                        CarToast.makeText(carContext, "Switched to ${next.name}", CarToast.LENGTH_SHORT).show()
                        invalidate()
                    }
                    .build()
            )
        }
        actionStripBuilder.addAction(
            Action.Builder()
                .setTitle("Refresh")
                .setOnClickListener { invalidate() }
                .build()
        )

        return ListTemplate.Builder()
            .setTitle(buildHeaderTitle(vehicle))
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStripBuilder.build())
            .setSingleList(listBuilder.build())
            .build()
    }

    private fun buildHeaderTitle(vehicle: Vehicle): String {
        return "${vehicle.name} · ${vehicle.powertrain.badge}"
    }

    private fun carIcon(resId: Int): CarIcon {
        return CarIcon.Builder(IconCompat.createWithResource(carContext, resId)).build()
    }
}
