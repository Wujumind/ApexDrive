package com.apexdrive.app.domain.model

enum class PowertrainType(val displayName: String, val badge: String) {
    ELECTRIC("All-Electric", "EV"),
    GASOLINE("Gasoline", "GAS"),
    HYBRID("Hybrid", "HEV"),
    PLUG_IN_HYBRID("Plug-in Hybrid", "PHEV")
}

enum class BodyStyle(val displayName: String) {
    SEDAN("Sedan"),
    SUV("SUV"),
    COUPE("Coupe"),
    TRUCK("Truck"),
    HATCHBACK("Hatchback")
}

enum class ConnectionType(val displayName: String, val subtitle: String) {
    SIMULATOR("Live Simulator", "Interactive demo telemetry & controls"),
    SMARTCAR_API("Smartcar Cloud", "Connected car API (35+ brands)"),
    OBD2_BLUETOOTH("OBD-II Bluetooth", "ELM327 adapter for any 1996+ car")
}

enum class ClimateKeeperMode(val label: String, val description: String) {
    OFF("Off", "Climate turns off when you leave"),
    KEEP("Keep", "Maintains cabin temp while parked"),
    DOG("Dog", "Keeps pets comfortable and alerts passersby"),
    CAMP("Camp", "Keeps airflow, power outlets, and screen on")
}

/**
 * Granular capability profile for a vehicle.
 * The UI reads ONLY from this profile — if a capability is false,
 * its controls, cards, and sections are completely omitted (never dead or greyed out).
 */
data class VehicleCapabilities(
    // Energy & Powertrain
    val hasBatteryCharging: Boolean = false,
    val hasChargeLimitControl: Boolean = false,
    val hasChargePortControl: Boolean = false,
    val hasBatteryPreconditioning: Boolean = false,
    val hasScheduledCharging: Boolean = false,
    val hasFuelTank: Boolean = false,
    val hasOilLifeMonitor: Boolean = false,

    // Access & Physical Controls
    val hasRemoteLock: Boolean = false,
    val hasRemoteStart: Boolean = false,
    val hasPowerTrunk: Boolean = false,
    val hasFrunk: Boolean = false,
    val hasWindowVent: Boolean = false,
    val hasSunroof: Boolean = false,
    val hasHornAndLights: Boolean = false,
    val hasPhoneKey: Boolean = false,

    // Cabin Climate
    val hasRemoteClimate: Boolean = false,
    val hasHeatedSeats: Boolean = false,
    val hasHeatedSteeringWheel: Boolean = false,
    val hasDefrost: Boolean = false,
    val hasDogAndCampMode: Boolean = false,
    val hasCabinOverheatProtection: Boolean = false,

    // Security & Autonomy
    val hasSentryMode: Boolean = false,
    val hasLiveCameraFeed: Boolean = false,
    val hasSummon: Boolean = false,
    val hasSpeedLimitMode: Boolean = false,
    val hasValetMode: Boolean = false,

    // Telemetry & Diagnostics
    val hasGpsLocation: Boolean = false,
    val hasTirePressure: Boolean = false,
    val hasObdDiagnostics: Boolean = false,

    // Open-Source ADAS Hardware (comma.ai openpilot) — auto-enabled ONLY when detected
    val hasOpenpilotDevice: Boolean = false
) {
    val hasAnyRemoteControls: Boolean
        get() = hasRemoteLock || hasRemoteStart || hasPowerTrunk || hasFrunk ||
            hasWindowVent || hasSunroof || hasHornAndLights

    val hasAnySecurityFeatures: Boolean
        get() = hasSentryMode || hasSpeedLimitMode || hasValetMode || hasPhoneKey

    val hasAnyScheduleFeatures: Boolean
        get() = hasScheduledCharging || hasRemoteClimate

    val hasAnyDiagnostics: Boolean
        get() = hasObdDiagnostics || hasOilLifeMonitor || hasTirePressure

    val supportedFeatureCount: Int
        get() = listOf(
            hasBatteryCharging, hasChargeLimitControl, hasChargePortControl,
            hasBatteryPreconditioning, hasScheduledCharging, hasFuelTank, hasOilLifeMonitor,
            hasRemoteLock, hasRemoteStart, hasPowerTrunk, hasFrunk, hasWindowVent,
            hasSunroof, hasHornAndLights, hasPhoneKey, hasRemoteClimate, hasHeatedSeats,
            hasHeatedSteeringWheel, hasDefrost, hasDogAndCampMode, hasCabinOverheatProtection,
            hasSentryMode, hasLiveCameraFeed, hasSummon, hasSpeedLimitMode, hasValetMode,
            hasGpsLocation, hasTirePressure, hasObdDiagnostics, hasOpenpilotDevice
        ).count { it }

    companion object {
        fun fullElectric() = VehicleCapabilities(
            hasBatteryCharging = true,
            hasChargeLimitControl = true,
            hasChargePortControl = true,
            hasBatteryPreconditioning = true,
            hasScheduledCharging = true,
            hasFuelTank = false,
            hasOilLifeMonitor = false,
            hasRemoteLock = true,
            hasRemoteStart = false,
            hasPowerTrunk = true,
            hasFrunk = true,
            hasWindowVent = true,
            hasSunroof = false,
            hasHornAndLights = true,
            hasPhoneKey = true,
            hasRemoteClimate = true,
            hasHeatedSeats = true,
            hasHeatedSteeringWheel = true,
            hasDefrost = true,
            hasDogAndCampMode = true,
            hasCabinOverheatProtection = true,
            hasSentryMode = true,
            hasLiveCameraFeed = true,
            hasSummon = true,
            hasSpeedLimitMode = true,
            hasValetMode = true,
            hasGpsLocation = true,
            hasTirePressure = true,
            hasObdDiagnostics = false
        )

        fun modernGas() = VehicleCapabilities(
            hasBatteryCharging = false,
            hasChargeLimitControl = false,
            hasChargePortControl = false,
            hasBatteryPreconditioning = false,
            hasScheduledCharging = false,
            hasFuelTank = true,
            hasOilLifeMonitor = true,
            hasRemoteLock = true,
            hasRemoteStart = true,
            hasPowerTrunk = true,
            hasFrunk = false,
            hasWindowVent = false,
            hasSunroof = false,
            hasHornAndLights = true,
            hasPhoneKey = false,
            hasRemoteClimate = false,
            hasHeatedSeats = false,
            hasHeatedSteeringWheel = false,
            hasDefrost = false,
            hasDogAndCampMode = false,
            hasCabinOverheatProtection = false,
            hasSentryMode = false,
            hasLiveCameraFeed = false,
            hasSummon = false,
            hasSpeedLimitMode = true,
            hasValetMode = false,
            hasGpsLocation = true,
            hasTirePressure = true,
            hasObdDiagnostics = true
        )

        fun plugInHybrid() = VehicleCapabilities(
            hasBatteryCharging = true,
            hasChargeLimitControl = false,
            hasChargePortControl = false,
            hasBatteryPreconditioning = false,
            hasScheduledCharging = true,
            hasFuelTank = true,
            hasOilLifeMonitor = true,
            hasRemoteLock = true,
            hasRemoteStart = true,
            hasPowerTrunk = true,
            hasFrunk = false,
            hasWindowVent = false,
            hasSunroof = true,
            hasHornAndLights = true,
            hasPhoneKey = false,
            hasRemoteClimate = true,
            hasHeatedSeats = true,
            hasHeatedSteeringWheel = true,
            hasDefrost = true,
            hasDogAndCampMode = false,
            hasCabinOverheatProtection = false,
            hasSentryMode = false,
            hasLiveCameraFeed = false,
            hasSummon = false,
            hasSpeedLimitMode = false,
            hasValetMode = false,
            hasGpsLocation = true,
            hasTirePressure = true,
            hasObdDiagnostics = true
        )

        fun classicHybrid() = VehicleCapabilities(
            hasFuelTank = true,
            hasOilLifeMonitor = true,
            hasRemoteLock = true,
            hasRemoteStart = true,
            hasPowerTrunk = true,
            hasHornAndLights = true,
            hasGpsLocation = true,
            hasTirePressure = true,
            hasObdDiagnostics = true
        )

        fun obdOnlyGas() = VehicleCapabilities(
            hasFuelTank = true,
            hasOilLifeMonitor = true,
            hasObdDiagnostics = true
        )

        fun forPowertrain(powertrain: PowertrainType, connection: ConnectionType): VehicleCapabilities {
            if (connection == ConnectionType.OBD2_BLUETOOTH) {
                return when (powertrain) {
                    PowertrainType.ELECTRIC -> VehicleCapabilities(
                        hasBatteryCharging = true,
                        hasObdDiagnostics = true
                    )
                    PowertrainType.PLUG_IN_HYBRID -> VehicleCapabilities(
                        hasBatteryCharging = true,
                        hasFuelTank = true,
                        hasOilLifeMonitor = true,
                        hasObdDiagnostics = true
                    )
                    PowertrainType.GASOLINE, PowertrainType.HYBRID -> obdOnlyGas()
                }
            }
            return when (powertrain) {
                PowertrainType.ELECTRIC -> fullElectric()
                PowertrainType.GASOLINE -> modernGas()
                PowertrainType.PLUG_IN_HYBRID -> plugInHybrid()
                PowertrainType.HYBRID -> classicHybrid()
            }
        }
    }
}

data class NearbyStation(
    val name: String,
    val distanceMiles: Double,
    val detail: String,
    val isCharger: Boolean
)

data class SentryEvent(
    val id: String,
    val timestamp: String,
    val camera: String,
    val description: String
)

data class DtcCode(
    val code: String,
    val description: String,
    val severity: String
)

data class VehicleState(
    val isLocked: Boolean = true,
    val isEngineRunning: Boolean = false,
    val isFrunkOpen: Boolean = false,
    val isTrunkOpen: Boolean = false,
    val areWindowsVented: Boolean = false,
    val isSunroofOpen: Boolean = false,
    val isChargePortOpen: Boolean = false,

    // Electric Energy
    val batteryPercent: Int = 78,
    val electricRangeMiles: Int = 274,
    val isCharging: Boolean = false,
    val chargeLimitPercent: Int = 80,
    val chargeAmps: Int = 32,
    val chargeRateKw: Double = 7.4,
    val timeToFullMinutes: Int = 45,
    val isBatteryPreconditioning: Boolean = false,

    // Gasoline / Hybrid Energy
    val fuelPercent: Int = 68,
    val fuelRangeMiles: Int = 265,
    val oilLifePercent: Int = 74,

    // Climate
    val cabinTempF: Int = 72,
    val outsideTempF: Int = 64,
    val targetTempF: Int = 70,
    val isClimateOn: Boolean = false,
    val climateKeeperMode: ClimateKeeperMode = ClimateKeeperMode.OFF,
    val frontLeftSeatHeat: Int = 0,
    val frontRightSeatHeat: Int = 0,
    val isSteeringWheelHeated: Boolean = false,
    val isDefrostOn: Boolean = false,
    val cabinOverheatProtection: Boolean = true,

    // Security
    val isSentryActive: Boolean = false,
    val sentryEvents: List<SentryEvent> = emptyList(),
    val isValetMode: Boolean = false,
    val isSpeedLimitActive: Boolean = false,
    val speedLimitMph: Int = 75,
    val isPhoneKeyConnected: Boolean = true,

    // Telemetry & Location
    val odometerMiles: Int = 18420,
    val tirePsiFL: Double = 42.0,
    val tirePsiFR: Double = 42.0,
    val tirePsiRL: Double = 41.5,
    val tirePsiRR: Double = 42.0,
    val latitude: Double = 37.3861,
    val longitude: Double = -122.0839,
    val locationLabel: String = "Parked · 2400 El Camino Real",
    val nearbyStations: List<NearbyStation> = emptyList(),

    // Live OBD-II Telemetry
    val obdConnected: Boolean = false,
    val obdConnectedDeviceName: String = "",
    val obdIsLiveStreaming: Boolean = false,
    val obdIsDemoDrive: Boolean = false,
    val obdRpm: Int = 0,
    val obdSpeedMph: Int = 0,
    val obdThrottlePercent: Int = 0,
    val obdEngineLoadPercent: Int = 0,
    val obdBoostPsi: Double = -9.5,
    val obdCoolantTempF: Int = 192,
    val obdIntakeTempF: Int = 78,
    val obdBatteryVoltage: Double = 12.6,
    val obdAverageMpg: Double = 29.4,
    val obdInstantMpg: Double? = null,
    val dtcCodes: List<DtcCode> = emptyList(),

    // Schedule
    val scheduledDepartureTime: String = "07:45 AM",
    val scheduledPrecondition: Boolean = false,
    val scheduledOffPeakCharge: Boolean = true,

    // comma.ai openpilot hardware state & live Params
    val openpilotDevice: OpenpilotDeviceInfo = OpenpilotDeviceInfo(),

    val statusSubtitle: String = "Parked",
    val lastUpdatedLabel: String = "Just now"
)

data class Vehicle(
    val id: String,
    val name: String,
    val year: Int,
    val make: String,
    val model: String,
    val trim: String,
    val vin: String,
    val bodyStyle: BodyStyle,
    val paintHex: Long,
    val powertrain: PowertrainType,
    val connectionType: ConnectionType,
    val capabilities: VehicleCapabilities,
    val state: VehicleState,
    val smartcarVehicleId: String? = null,
    val smartcarAccessToken: String? = null,
    val obdDeviceAddress: String? = null
)
