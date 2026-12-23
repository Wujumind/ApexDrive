package com.apexdrive.app.data.repository

import android.content.Context
import com.apexdrive.app.domain.model.BodyStyle
import com.apexdrive.app.domain.model.ConnectionType
import com.apexdrive.app.domain.model.DtcCode
import com.apexdrive.app.domain.model.NearbyStation
import com.apexdrive.app.domain.model.PowertrainType
import com.apexdrive.app.domain.model.SentryEvent
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.domain.model.VehicleCapabilities
import com.apexdrive.app.domain.model.VehicleState
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object DemoGarageFactory {

    fun createDefaultGarage(): List<Vehicle> = listOf(
        // 1. Full Electric Vehicle — showcases the complete Tesla-style feature suite
        Vehicle(
            id = "demo-ev-sedan",
            name = "Midnight S",
            year = 2025,
            make = "Apex",
            model = "Model S",
            trim = "Plaid AWD",
            vin = "5YJSA1E68SF410923",
            bodyStyle = BodyStyle.SEDAN,
            paintHex = 0xFFD4D8E0, // Quicksilver
            powertrain = PowertrainType.ELECTRIC,
            connectionType = ConnectionType.SIMULATOR,
            capabilities = VehicleCapabilities.fullElectric(),
            state = VehicleState(
                isLocked = true,
                batteryPercent = 82,
                electricRangeMiles = 296,
                isCharging = true,
                chargeLimitPercent = 90,
                chargeAmps = 48,
                chargeRateKw = 11.5,
                timeToFullMinutes = 34,
                cabinTempF = 71,
                outsideTempF = 63,
                targetTempF = 70,
                isClimateOn = false,
                isSentryActive = true,
                sentryEvents = listOf(
                    SentryEvent("se-1", "Today · 2:14 PM", "Left Repeater", "Person walked close to driver door"),
                    SentryEvent("se-2", "Yesterday · 6:42 PM", "Front Wide", "Vehicle parked in adjacent stall")
                ),
                odometerMiles = 14280,
                tirePsiFL = 42.0,
                tirePsiFR = 42.0,
                tirePsiRL = 42.5,
                tirePsiRR = 42.0,
                locationLabel = "Home Garage · Palo Alto, CA",
                nearbyStations = listOf(
                    NearbyStation("Supercharger · Town & Country", 1.4, "12 of 16 stalls · 250 kW", true),
                    NearbyStation("Supercharger · Stanford Center", 2.8, "9 of 20 stalls · 250 kW", true),
                    NearbyStation("Electrify America · Mountain View", 4.1, "5 of 8 stalls · 350 kW", true)
                ),
                statusSubtitle = "Charging · 11.5 kW"
            )
        ),

        // 2. Modern Gasoline Coupe — EV-only features (Charging, Frunk, Sentry, Dog Mode, Summon)
        // are completely absent; gas features (Fuel Tank, Oil Life, Remote Engine Start, Gas Stations) appear instead.
        Vehicle(
            id = "demo-gas-coupe",
            name = "Mustang GT",
            year = 2024,
            make = "Ford",
            model = "Mustang GT",
            trim = "5.0L V8 Fastback",
            vin = "1FA6P8CF9R5104821",
            bodyStyle = BodyStyle.COUPE,
            paintHex = 0xFFDC2626, // Race Red
            powertrain = PowertrainType.GASOLINE,
            connectionType = ConnectionType.SIMULATOR,
            capabilities = VehicleCapabilities.modernGas(),
            state = VehicleState(
                isLocked = true,
                isEngineRunning = false,
                fuelPercent = 64,
                fuelRangeMiles = 238,
                oilLifePercent = 78,
                odometerMiles = 9410,
                tirePsiFL = 35.0,
                tirePsiFR = 35.5,
                tirePsiRL = 35.0,
                tirePsiRR = 34.5,
                locationLabel = "Parked · Downtown Garage Level 3",
                nearbyStations = listOf(
                    NearbyStation("Shell V-Power · University Ave", 0.7, "91 Octane · $4.89/gal", false),
                    NearbyStation("Chevron Techron · El Camino", 1.3, "91 Octane · $4.95/gal", false),
                    NearbyStation("Costco Gas · Mountain View", 3.6, "91 Octane · $4.45/gal", false)
                ),
                obdConnected = true,
                obdRpm = 0,
                obdSpeedMph = 0,
                obdCoolantTempF = 112,
                obdBatteryVoltage = 12.6,
                obdAverageMpg = 19.8,
                dtcCodes = emptyList(),
                statusSubtitle = "Parked · Engine Off"
            )
        ),

        // 3. Plug-in Hybrid SUV — seamlessly displays BOTH Electric Charging AND Gas Tank Range
        Vehicle(
            id = "demo-phev-suv",
            name = "RAV4 Prime",
            year = 2024,
            make = "Toyota",
            model = "RAV4 Prime",
            trim = "XSE AWD",
            vin = "JTMFB3FV5RD184920",
            bodyStyle = BodyStyle.SUV,
            paintHex = 0xFF38BDF8, // Supersonic Blue
            powertrain = PowertrainType.PLUG_IN_HYBRID,
            connectionType = ConnectionType.SIMULATOR,
            capabilities = VehicleCapabilities.plugInHybrid(),
            state = VehicleState(
                isLocked = true,
                batteryPercent = 91,
                electricRangeMiles = 38,
                isCharging = false,
                chargeLimitPercent = 100,
                chargeRateKw = 6.6,
                fuelPercent = 76,
                fuelRangeMiles = 425,
                oilLifePercent = 85,
                cabinTempF = 69,
                outsideTempF = 63,
                targetTempF = 70,
                odometerMiles = 21340,
                tirePsiFL = 36.0,
                tirePsiFR = 36.0,
                tirePsiRL = 36.0,
                tirePsiRR = 36.0,
                locationLabel = "Driveway · Mountain View, CA",
                nearbyStations = listOf(
                    NearbyStation("ChargePoint J1772 · Castro St", 0.9, "4 of 6 ports · 7.2 kW", true),
                    NearbyStation("Shell · Shoreline Blvd", 1.1, "87 Regular · $4.49/gal", false)
                ),
                obdConnected = true,
                obdBatteryVoltage = 12.8,
                obdAverageMpg = 41.2,
                statusSubtitle = "Parked · EV + Gas Ready"
            )
        ),

        // 4. Older Gas Car connected via OBD-II Bluetooth ONLY —
        // hides all remote lock/climate/GPS controls and shows Fuel + Live Engine Diagnostics cleanly.
        Vehicle(
            id = "demo-obd-civic",
            name = "Daily Civic",
            year = 2015,
            make = "Honda",
            model = "Civic",
            trim = "EX-L (OBD-II)",
            vin = "2HGFB2F87FH529014",
            bodyStyle = BodyStyle.SEDAN,
            paintHex = 0xFF94A3B8, // Modern Steel
            powertrain = PowertrainType.GASOLINE,
            connectionType = ConnectionType.OBD2_BLUETOOTH,
            capabilities = VehicleCapabilities.obdOnlyGas(),
            state = VehicleState(
                fuelPercent = 47,
                fuelRangeMiles = 178,
                oilLifePercent = 52,
                odometerMiles = 108450,
                obdConnected = true,
                obdRpm = 780,
                obdSpeedMph = 0,
                obdCoolantTempF = 194,
                obdBatteryVoltage = 14.1,
                obdAverageMpg = 33.6,
                dtcCodes = listOf(
                    DtcCode("P0442", "EVAP Emission Control System Leak Detected (Small)", "Moderate")
                ),
                statusSubtitle = "OBD-II Connected · Idling"
            )
        )
    )
}

class GarageStorage(context: Context) {
    private val prefs = context.getSharedPreferences("apexdrive_garage_v1", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadVehicles(): List<Vehicle> {
        val raw = prefs.getString("vehicles_json", null) ?: return DemoGarageFactory.createDefaultGarage()
        return try {
            val type = object : TypeToken<List<Vehicle>>() {}.type
            val parsed: List<Vehicle>? = gson.fromJson(raw, type)
            if (parsed.isNullOrEmpty()) DemoGarageFactory.createDefaultGarage() else parsed
        } catch (_: Exception) {
            DemoGarageFactory.createDefaultGarage()
        }
    }

    fun saveVehicles(vehicles: List<Vehicle>) {
        prefs.edit().putString("vehicles_json", gson.toJson(vehicles)).apply()
    }

    fun loadSelectedVehicleId(): String? = prefs.getString("selected_vehicle_id", null)

    fun saveSelectedVehicleId(id: String) {
        prefs.edit().putString("selected_vehicle_id", id).apply()
    }
}
