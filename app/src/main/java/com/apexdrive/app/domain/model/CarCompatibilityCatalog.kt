package com.apexdrive.app.domain.model

/**
 * Represents a real-world vehicle model-year entry in ApexDrive's compatibility catalog.
 * Entries are strictly sorted by Brand (Make) -> Model -> Year.
 */
data class CompatibleCar(
    val brand: String,
    val model: String,
    val year: Int,
    val bodyStyle: BodyStyle,
    val powertrain: PowertrainType,
    val connectionType: ConnectionType,
    val connectionSummary: String,
    val defaultPaintHex: Long,
    val capabilities: VehicleCapabilities,
    val openpilotSupported: Boolean = false
) {
    val id: String
        get() = "${brand}_${model}_$year".lowercase().replace(" ", "_")

    /**
     * Exact human-readable list of features that work on this specific car.
     */
    fun workingFeatures(): List<String> = buildList {
        val c = capabilities
        if (c.hasBatteryCharging) add("EV Battery & Charging")
        if (c.hasChargeLimitControl) add("Charge Limit & Amps")
        if (c.hasChargePortControl) add("Charge Port Control")
        if (c.hasBatteryPreconditioning) add("Battery Preconditioning")
        if (c.hasScheduledCharging) add("Scheduled Charging")
        if (c.hasFuelTank) add("Fuel Level & Range")
        if (c.hasOilLifeMonitor) add("Engine Oil Life")
        if (c.hasRemoteLock) add("Remote Lock / Unlock")
        if (c.hasRemoteStart) add("Remote Engine Start")
        if (c.hasPowerTrunk) add("Power Trunk")
        if (c.hasFrunk) add("Front Trunk (Frunk)")
        if (c.hasWindowVent) add("Vent Windows")
        if (c.hasSunroof) add("Sunroof Control")
        if (c.hasHornAndLights) add("Flash Lights & Honk")
        if (c.hasPhoneKey) add("Phone Key (BLE)")
        if (c.hasRemoteClimate) add("Remote Climate")
        if (c.hasHeatedSeats) add("Heated Seats")
        if (c.hasHeatedSteeringWheel) add("Heated Steering Wheel")
        if (c.hasDefrost) add("Remote Defrost")
        if (c.hasDogAndCampMode) add("Dog & Camp Mode")
        if (c.hasCabinOverheatProtection) add("Cabin Overheat Protection")
        if (c.hasSentryMode) add("Sentry Mode")
        if (c.hasLiveCameraFeed) add("Live Camera Feed")
        if (c.hasSummon) add("Summon")
        if (c.hasSpeedLimitMode) add("Speed Limit Mode")
        if (c.hasValetMode) add("Valet Mode")
        if (c.hasGpsLocation) add(
            when {
                c.hasBatteryCharging && c.hasFuelTank -> "GPS + Chargers & Gas"
                c.hasBatteryCharging -> "GPS & Nearby Chargers"
                else -> "GPS & Nearby Gas"
            }
        )
        if (c.hasTirePressure) add("Tire Pressure (TPMS)")
        if (c.hasObdDiagnostics) add("OBD-II Live RPM & DTCs")
        if (openpilotSupported) add("openpilot / sunnypilot Ready (MADS)")
    }

    /**
     * Key unsupported features automatically hidden from the UI for this vehicle.
     */
    fun autoHiddenFeatures(): List<String> = buildList {
        val c = capabilities
        if (!c.hasBatteryCharging) add("EV Charging")
        if (!c.hasFuelTank) add("Gas Fuel Tank")
        if (!c.hasFrunk) add("Frunk")
        if (!c.hasRemoteClimate) add("Remote Climate")
        if (!c.hasDogAndCampMode) add("Dog/Camp Mode")
        if (!c.hasSentryMode) add("Sentry Mode")
        if (!c.hasSummon) add("Summon")
        if (!c.hasRemoteLock) add("Remote Lock")
    }
}

object CarCompatibilityCatalog {

    // Capability templates tailored to real automaker API + OBD-II support tiers
    private fun teslaFullEv() = VehicleCapabilities.fullElectric()

    private fun rivianLucidEv() = VehicleCapabilities(
        hasBatteryCharging = true,
        hasChargeLimitControl = true,
        hasChargePortControl = true,
        hasBatteryPreconditioning = true,
        hasScheduledCharging = true,
        hasRemoteLock = true,
        hasPowerTrunk = true,
        hasFrunk = true,
        hasWindowVent = true,
        hasHornAndLights = true,
        hasPhoneKey = true,
        hasRemoteClimate = true,
        hasHeatedSeats = true,
        hasHeatedSteeringWheel = true,
        hasDefrost = true,
        hasDogAndCampMode = true,
        hasCabinOverheatProtection = false,
        hasSentryMode = true,
        hasLiveCameraFeed = false,
        hasSummon = false,
        hasSpeedLimitMode = false,
        hasValetMode = false,
        hasGpsLocation = true,
        hasTirePressure = true,
        hasObdDiagnostics = false
    )

    private fun modernEvCloud(hasFrunk: Boolean = false) = VehicleCapabilities(
        hasBatteryCharging = true,
        hasChargeLimitControl = true,
        hasChargePortControl = false,
        hasBatteryPreconditioning = true,
        hasScheduledCharging = true,
        hasRemoteLock = true,
        hasPowerTrunk = true,
        hasFrunk = hasFrunk,
        hasHornAndLights = true,
        hasRemoteClimate = true,
        hasHeatedSeats = true,
        hasHeatedSteeringWheel = true,
        hasDefrost = true,
        hasGpsLocation = true,
        hasTirePressure = true,
        hasObdDiagnostics = true
    )

    private fun compactEvCloud() = VehicleCapabilities(
        hasBatteryCharging = true,
        hasChargeLimitControl = false,
        hasScheduledCharging = true,
        hasRemoteLock = true,
        hasHornAndLights = true,
        hasRemoteClimate = true,
        hasDefrost = true,
        hasGpsLocation = true,
        hasTirePressure = true,
        hasObdDiagnostics = true
    )

    private fun modernPhevCloud(hasSunroof: Boolean = false) = VehicleCapabilities(
        hasBatteryCharging = true,
        hasScheduledCharging = true,
        hasFuelTank = true,
        hasOilLifeMonitor = true,
        hasRemoteLock = true,
        hasRemoteStart = true,
        hasPowerTrunk = true,
        hasSunroof = hasSunroof,
        hasHornAndLights = true,
        hasRemoteClimate = true,
        hasHeatedSeats = true,
        hasDefrost = true,
        hasGpsLocation = true,
        hasTirePressure = true,
        hasObdDiagnostics = true
    )

    private fun modernConnectedGas(hasSunroof: Boolean = false, hasRemoteStart: Boolean = true) = VehicleCapabilities(
        hasFuelTank = true,
        hasOilLifeMonitor = true,
        hasRemoteLock = true,
        hasRemoteStart = hasRemoteStart,
        hasPowerTrunk = true,
        hasSunroof = hasSunroof,
        hasHornAndLights = true,
        hasGpsLocation = true,
        hasTirePressure = true,
        hasObdDiagnostics = true
    )

    private fun basicConnectedGas() = VehicleCapabilities(
        hasFuelTank = true,
        hasOilLifeMonitor = true,
        hasRemoteLock = true,
        hasGpsLocation = true,
        hasTirePressure = true,
        hasObdDiagnostics = true
    )

    private fun obdOnlyGas() = VehicleCapabilities.obdOnlyGas()

    private fun isOpenpilotSupported(brand: String, model: String, year: Int): Boolean {
        val m = model.lowercase()
        return when (brand) {
            "Audi" -> (m == "a4" || m == "q5") && year >= 2018
            "Chevrolet" -> (m == "bolt euv" || m == "silverado 1500") && year >= 2020
            "Ford" -> (m == "bronco" || m == "f-150" || m == "f-150 lightning" || m == "mustang mach-e") && year >= 2021
            "GMC" -> m == "sierra 1500" && year >= 2020
            "Honda" -> (m == "accord" || m == "civic" || m == "cr-v") && year >= 2017
            "Hyundai" -> (m == "elantra" || m == "ioniq 5" || m == "tucson") && year >= 2018
            "Jeep" -> m == "grand cherokee 4xe" && year >= 2022
            "Kia" -> (m == "ev6" || m == "ev9" || m == "telluride") && year >= 2020
            "Lexus" -> (m == "nx 450h+" || m == "rx 350") && year >= 2018
            "Mazda" -> m == "cx-5" && year >= 2017
            "Nissan" -> (m == "altima" || m == "leaf") && year >= 2018
            "Ram" -> m == "1500" && year >= 2019
            "Rivian" -> (m == "r1s" || m == "r1t") && year >= 2022
            "Subaru" -> (m == "crosstrek" || m == "outback" || m == "solterra") && year >= 2018
            "Tesla" -> (m == "model 3" || m == "model y") && year >= 2019
            "Toyota" -> (m == "camry" || m == "corolla" || m == "prius prime" || m == "rav4" || m == "rav4 prime" || m == "tacoma") && year >= 2017
            "Volkswagen" -> (m == "golf gti" || m == "id.4" || m == "tiguan") && year >= 2018
            else -> false
        }
    }

    private fun addModelYears(
        list: MutableList<CompatibleCar>,
        brand: String,
        model: String,
        years: List<Int>,
        bodyStyle: BodyStyle,
        powertrain: PowertrainType,
        paintHex: Long,
        specForYear: (Int) -> Triple<ConnectionType, String, VehicleCapabilities>
    ) {
        years.forEach { y ->
            val (conn, summary, caps) = specForYear(y)
            list += CompatibleCar(
                brand = brand,
                model = model,
                year = y,
                bodyStyle = bodyStyle,
                powertrain = powertrain,
                connectionType = conn,
                connectionSummary = summary,
                defaultPaintHex = paintHex,
                capabilities = caps,
                openpilotSupported = isOpenpilotSupported(brand, model, y)
            )
        }
    }

    /**
     * Full compatibility list strictly sorted by Brand (Make), then Model, then Year ascending.
     */
    val allCars: List<CompatibleCar> by lazy {
        val raw = mutableListOf<CompatibleCar>()

        // Audi
        addModelYears(raw, "Audi", "A4", listOf(2018, 2021, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true, hasRemoteStart = false))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Audi", "Q4 e-tron", listOf(2023, 2024), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF94A3B8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "Audi", "Q5", listOf(2019, 2022, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF475569) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true, hasRemoteStart = false))
            else Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
        }

        // BMW
        addModelYears(raw, "BMW", "3 Series", listOf(2017, 2020, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFF2563EB) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "BMW", "i4", listOf(2023, 2024, 2025), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFF1E3A8A) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "BMW", "X3", listOf(2019, 2022, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFFF1F5F9) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
        }
        addModelYears(raw, "BMW", "X5 xDrive50e", listOf(2024, 2025), BodyStyle.SUV, PowertrainType.PLUG_IN_HYBRID, 0xFF334155) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernPhevCloud(hasSunroof = true))
        }

        // Chevrolet
        addModelYears(raw, "Chevrolet", "Bolt EUV", listOf(2022, 2023), BodyStyle.HATCHBACK, PowertrainType.ELECTRIC, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", compactEvCloud())
        }
        addModelYears(raw, "Chevrolet", "Camaro", listOf(2016, 2020, 2024), BodyStyle.COUPE, PowertrainType.GASOLINE, 0xFFDC2626) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Chevrolet", "Equinox EV", listOf(2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFFCBD5E1) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "Chevrolet", "Silverado 1500", listOf(2018, 2021, 2024), BodyStyle.TRUCK, PowertrainType.GASOLINE, 0xFF475569) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Dodge
        addModelYears(raw, "Dodge", "Challenger", listOf(2016, 2020, 2023), BodyStyle.COUPE, PowertrainType.GASOLINE, 0xFFDC2626) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Dodge", "Charger", listOf(2017, 2021, 2023), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFF334155) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Ford
        addModelYears(raw, "Ford", "Bronco", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF10B981) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
        }
        addModelYears(raw, "Ford", "F-150", listOf(2017, 2021, 2024), BodyStyle.TRUCK, PowertrainType.GASOLINE, 0xFF94A3B8) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Ford", "F-150 Lightning", listOf(2022, 2024, 2025), BodyStyle.TRUCK, PowertrainType.ELECTRIC, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }
        addModelYears(raw, "Ford", "Mustang", listOf(2016, 2020, 2024), BodyStyle.COUPE, PowertrainType.GASOLINE, 0xFFDC2626) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", VehicleCapabilities.modernGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Ford", "Mustang Mach-E", listOf(2022, 2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF2563EB) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }

        // GMC
        addModelYears(raw, "GMC", "Sierra 1500", listOf(2019, 2022, 2024), BodyStyle.TRUCK, PowertrainType.GASOLINE, 0xFF334155) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Honda
        addModelYears(raw, "Honda", "Accord", listOf(2015, 2019, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            when {
                y >= 2024 -> Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
                y >= 2019 -> Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
                else -> Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
            }
        }
        addModelYears(raw, "Honda", "Civic", listOf(2014, 2018, 2022, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFF94A3B8) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Honda", "CR-V", listOf(2017, 2021, 2024), BodyStyle.SUV, PowertrainType.HYBRID, 0xFFF1F5F9) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", VehicleCapabilities.classicHybrid())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Honda", "Prologue", listOf(2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }

        // Hyundai
        addModelYears(raw, "Hyundai", "Elantra", listOf(2017, 2021, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Hyundai", "Ioniq 5", listOf(2022, 2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFFD4D8E0) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }
        addModelYears(raw, "Hyundai", "Tucson", listOf(2019, 2022, 2024), BodyStyle.SUV, PowertrainType.HYBRID, 0xFF475569) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", VehicleCapabilities.classicHybrid())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Jeep
        addModelYears(raw, "Jeep", "Grand Cherokee 4xe", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.PLUG_IN_HYBRID, 0xFF334155) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernPhevCloud(hasSunroof = true))
        }
        addModelYears(raw, "Jeep", "Wrangler", listOf(2016, 2020, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF10B981) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Kia
        addModelYears(raw, "Kia", "EV6", listOf(2022, 2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF2563EB) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }
        addModelYears(raw, "Kia", "EV9", listOf(2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }
        addModelYears(raw, "Kia", "Telluride", listOf(2020, 2023, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF10B981) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
        }

        // Lexus
        addModelYears(raw, "Lexus", "NX 450h+", listOf(2023, 2024), BodyStyle.SUV, PowertrainType.PLUG_IN_HYBRID, 0xFFF1F5F9) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernPhevCloud(hasSunroof = true))
        }
        addModelYears(raw, "Lexus", "RX 350", listOf(2018, 2022, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Lucid
        addModelYears(raw, "Lucid", "Air", listOf(2023, 2024, 2025), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFFD4D8E0) {
            Triple(ConnectionType.SMARTCAR_API, "Cloud API", rivianLucidEv())
        }

        // Mazda
        addModelYears(raw, "Mazda", "CX-5", listOf(2017, 2021, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFFDC2626) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Mazda", "Mazda3", listOf(2016, 2020, 2024), BodyStyle.HATCHBACK, PowertrainType.GASOLINE, 0xFF475569) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Mercedes-Benz
        addModelYears(raw, "Mercedes-Benz", "C-Class", listOf(2018, 2022, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Mercedes-Benz", "EQS", listOf(2023, 2024), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFFF1F5F9) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "Mercedes-Benz", "GLC", listOf(2019, 2023, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF334155) { y ->
            if (y >= 2023) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
        }

        // Nissan
        addModelYears(raw, "Nissan", "Altima", listOf(2016, 2020, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFF94A3B8) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Nissan", "Ariya", listOf(2023, 2024), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF475569) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "Nissan", "Leaf", listOf(2018, 2021, 2024), BodyStyle.HATCHBACK, PowertrainType.ELECTRIC, 0xFFF8FAFC) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", compactEvCloud())
        }

        // Polestar
        addModelYears(raw, "Polestar", "Polestar 2", listOf(2022, 2024), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFFD4D8E0) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }

        // Porsche
        addModelYears(raw, "Porsche", "911", listOf(2017, 2021, 2024), BodyStyle.COUPE, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Porsche", "Taycan", listOf(2021, 2023, 2025), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }

        // Ram
        addModelYears(raw, "Ram", "1500", listOf(2017, 2021, 2024), BodyStyle.TRUCK, PowertrainType.GASOLINE, 0xFF334155) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Rivian
        addModelYears(raw, "Rivian", "R1S", listOf(2023, 2024, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF10B981) {
            Triple(ConnectionType.SMARTCAR_API, "Cloud API", rivianLucidEv())
        }
        addModelYears(raw, "Rivian", "R1T", listOf(2022, 2024, 2025), BodyStyle.TRUCK, PowertrainType.ELECTRIC, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Cloud API", rivianLucidEv())
        }

        // Subaru
        addModelYears(raw, "Subaru", "Crosstrek", listOf(2016, 2020, 2024), BodyStyle.HATCHBACK, PowertrainType.GASOLINE, 0xFF38BDF8) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Subaru", "Outback", listOf(2017, 2021, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF10B981) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Subaru", "Solterra", listOf(2023, 2024), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF94A3B8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "Subaru", "WRX", listOf(2016, 2020, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFF2563EB) { y ->
            if (y >= 2024) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Tesla
        addModelYears(raw, "Tesla", "Cybertruck", listOf(2024, 2025), BodyStyle.TRUCK, PowertrainType.ELECTRIC, 0xFFCBD5E1) {
            Triple(ConnectionType.SMARTCAR_API, "Tesla Fleet / Smartcar API", teslaFullEv())
        }
        addModelYears(raw, "Tesla", "Model 3", listOf(2019, 2022, 2024), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFFF8FAFC) {
            Triple(ConnectionType.SMARTCAR_API, "Tesla Fleet / Smartcar API", teslaFullEv())
        }
        addModelYears(raw, "Tesla", "Model S", listOf(2021, 2023, 2025), BodyStyle.SEDAN, PowertrainType.ELECTRIC, 0xFFD4D8E0) {
            Triple(ConnectionType.SMARTCAR_API, "Tesla Fleet / Smartcar API", teslaFullEv())
        }
        addModelYears(raw, "Tesla", "Model X", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF334155) {
            Triple(ConnectionType.SMARTCAR_API, "Tesla Fleet / Smartcar API", teslaFullEv())
        }
        addModelYears(raw, "Tesla", "Model Y", listOf(2021, 2023, 2025), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFFDC2626) {
            Triple(ConnectionType.SMARTCAR_API, "Tesla Fleet / Smartcar API", teslaFullEv())
        }

        // Toyota
        addModelYears(raw, "Toyota", "Camry", listOf(2015, 2019, 2024), BodyStyle.SEDAN, PowertrainType.HYBRID, 0xFFF1F5F9) { y ->
            if (y >= 2019) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", VehicleCapabilities.classicHybrid())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Toyota", "Corolla", listOf(2015, 2020, 2024), BodyStyle.SEDAN, PowertrainType.GASOLINE, 0xFFCBD5E1) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Toyota", "Prius Prime", listOf(2021, 2024), BodyStyle.HATCHBACK, PowertrainType.PLUG_IN_HYBRID, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernPhevCloud())
        }
        addModelYears(raw, "Toyota", "RAV4", listOf(2017, 2021, 2024), BodyStyle.SUV, PowertrainType.HYBRID, 0xFF475569) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", VehicleCapabilities.classicHybrid())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Toyota", "RAV4 Prime", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.PLUG_IN_HYBRID, 0xFF38BDF8) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", VehicleCapabilities.plugInHybrid())
        }
        addModelYears(raw, "Toyota", "Tacoma", listOf(2016, 2021, 2024), BodyStyle.TRUCK, PowertrainType.GASOLINE, 0xFF10B981) { y ->
            if (y >= 2021) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Volkswagen
        addModelYears(raw, "Volkswagen", "Golf GTI", listOf(2016, 2020, 2024), BodyStyle.HATCHBACK, PowertrainType.GASOLINE, 0xFFDC2626) { y ->
            if (y >= 2020) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", basicConnectedGas())
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }
        addModelYears(raw, "Volkswagen", "ID.4", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFF2563EB) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = false))
        }
        addModelYears(raw, "Volkswagen", "Tiguan", listOf(2018, 2022, 2024), BodyStyle.SUV, PowertrainType.GASOLINE, 0xFF94A3B8) { y ->
            if (y >= 2022) Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernConnectedGas(hasSunroof = true))
            else Triple(ConnectionType.OBD2_BLUETOOTH, "OBD-II Bluetooth (ELM327)", obdOnlyGas())
        }

        // Volvo
        addModelYears(raw, "Volvo", "XC40 Recharge", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.ELECTRIC, 0xFFCBD5E1) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud", modernEvCloud(hasFrunk = true))
        }
        addModelYears(raw, "Volvo", "XC60 Recharge", listOf(2022, 2024), BodyStyle.SUV, PowertrainType.PLUG_IN_HYBRID, 0xFF334155) {
            Triple(ConnectionType.SMARTCAR_API, "Smartcar Cloud + OBD-II", modernPhevCloud(hasSunroof = true))
        }

        // Strictly enforce Brand -> Model -> Year sort order
        raw.sortedWith(
            compareBy<CompatibleCar>(
                { it.brand.lowercase() },
                { it.model.lowercase() },
                { it.year }
            )
        )
    }

    val allBrands: List<String> by lazy {
        allCars.map { it.brand }.distinct().sortedBy { it.lowercase() }
    }

    fun filter(
        query: String = "",
        brand: String? = null,
        powertrain: PowertrainType? = null
    ): List<CompatibleCar> {
        val q = query.trim().lowercase()
        return allCars.filter { car ->
            val brandOk = brand == null || car.brand.equals(brand, ignoreCase = true)
            val ptOk = powertrain == null || car.powertrain == powertrain
            val queryOk = q.isEmpty() ||
                car.brand.lowercase().contains(q) ||
                car.model.lowercase().contains(q) ||
                car.year.toString().contains(q) ||
                car.powertrain.displayName.lowercase().contains(q) ||
                car.powertrain.badge.lowercase().contains(q) ||
                car.connectionSummary.lowercase().contains(q) ||
                car.workingFeatures().any { it.lowercase().contains(q) }
            brandOk && ptOk && queryOk
        }
    }
}
