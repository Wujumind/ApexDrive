package com.apexdrive.app.data.smartcar

import com.apexdrive.app.domain.model.BodyStyle
import com.apexdrive.app.domain.model.ConnectionType
import com.apexdrive.app.domain.model.PowertrainType
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.domain.model.VehicleCapabilities
import com.apexdrive.app.domain.model.VehicleState
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Smartcar REST API v2.0 client.
 * Connects to 35+ automakers (gas, hybrid, and EV) and dynamically builds a
 * [VehicleCapabilities] object directly from the car's granted Smartcar permissions
 * so unsupported features are automatically omitted from the UI.
 */
class SmartcarApiClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val BASE_URL = "https://api.smartcar.com/v2.0"
        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

        /**
         * Maps Smartcar permission strings (e.g. "read_fuel", "read_battery", "control_security")
         * directly into an exact VehicleCapabilities profile.
         */
        fun capabilitiesFromPermissions(permissions: Set<String>): VehicleCapabilities {
            val hasBattery = "read_battery" in permissions
            val hasFuel = "read_fuel" in permissions
            val hasChargeControl = "control_charge" in permissions
            val hasSecurity = "control_security" in permissions
            return VehicleCapabilities(
                hasBatteryCharging = hasBattery,
                hasChargeLimitControl = hasChargeControl,
                hasChargePortControl = false,
                hasBatteryPreconditioning = false,
                hasScheduledCharging = hasChargeControl,
                hasFuelTank = hasFuel,
                hasOilLifeMonitor = "read_engine_oil" in permissions,
                hasRemoteLock = hasSecurity,
                hasRemoteStart = false,
                hasPowerTrunk = false,
                hasFrunk = false,
                hasWindowVent = false,
                hasSunroof = false,
                hasHornAndLights = false,
                hasPhoneKey = false,
                hasRemoteClimate = false,
                hasGpsLocation = "read_location" in permissions,
                hasTirePressure = "read_tires" in permissions,
                hasObdDiagnostics = false
            )
        }
    }

    suspend fun fetchPrimaryVehicle(accessToken: String): Result<Vehicle> = withContext(Dispatchers.IO) {
        try {
            val vehiclesJson = get("$BASE_URL/vehicles", accessToken)
            val ids = JsonParser.parseString(vehiclesJson).asJsonObject.getAsJsonArray("vehicles")
            if (ids == null || ids.size() == 0) {
                return@withContext Result.failure(IllegalStateException("No vehicles found for this Smartcar token"))
            }
            val vehicleId = ids[0].asString
            val attrs = JsonParser.parseString(get("$BASE_URL/vehicles/$vehicleId", accessToken)).asJsonObject
            val make = attrs.get("make")?.asString ?: "Connected"
            val model = attrs.get("model")?.asString ?: "Vehicle"
            val year = attrs.get("year")?.asInt ?: 2024

            val permJson = JsonParser.parseString(get("$BASE_URL/vehicles/$vehicleId/permissions", accessToken)).asJsonObject
            val perms = permJson.getAsJsonArray("permissions")?.map { it.asString }?.toSet().orEmpty()
            val caps = capabilitiesFromPermissions(perms)

            val powertrain = when {
                caps.hasBatteryCharging && caps.hasFuelTank -> PowertrainType.PLUG_IN_HYBRID
                caps.hasBatteryCharging -> PowertrainType.ELECTRIC
                else -> PowertrainType.GASOLINE
            }

            var state = VehicleState(statusSubtitle = "Connected via Smartcar")

            if (caps.hasBatteryCharging) {
                runCatching {
                    val bat = JsonParser.parseString(get("$BASE_URL/vehicles/$vehicleId/battery", accessToken)).asJsonObject
                    val pct = ((bat.get("percentRemaining")?.asDouble ?: 0.5) * 100.0).roundToInt()
                    val km = bat.get("range")?.asDouble ?: 300.0
                    state = state.copy(
                        batteryPercent = pct.coerceIn(0, 100),
                        electricRangeMiles = (km * 0.621371).roundToInt()
                    )
                }
            }
            if (caps.hasFuelTank) {
                runCatching {
                    val fuel = JsonParser.parseString(get("$BASE_URL/vehicles/$vehicleId/fuel", accessToken)).asJsonObject
                    val pct = ((fuel.get("percentRemaining")?.asDouble ?: 0.5) * 100.0).roundToInt()
                    val km = fuel.get("range")?.asDouble ?: 400.0
                    state = state.copy(
                        fuelPercent = pct.coerceIn(0, 100),
                        fuelRangeMiles = (km * 0.621371).roundToInt()
                    )
                }
            }
            if (caps.hasGpsLocation) {
                runCatching {
                    val loc = JsonParser.parseString(get("$BASE_URL/vehicles/$vehicleId/location", accessToken)).asJsonObject
                    val lat = loc.get("latitude")?.asDouble ?: state.latitude
                    val lon = loc.get("longitude")?.asDouble ?: state.longitude
                    state = state.copy(
                        latitude = lat,
                        longitude = lon,
                        locationLabel = String.format("GPS · %.4f, %.4f", lat, lon)
                    )
                }
            }

            Result.success(
                Vehicle(
                    id = "smartcar-$vehicleId",
                    name = "$make $model",
                    year = year,
                    make = make,
                    model = model,
                    trim = "Connected",
                    vin = vehicleId.take(17).uppercase(),
                    bodyStyle = BodyStyle.SEDAN,
                    paintHex = 0xFFCBD5E1,
                    powertrain = powertrain,
                    connectionType = ConnectionType.SMARTCAR_API,
                    capabilities = caps,
                    state = state,
                    smartcarVehicleId = vehicleId,
                    smartcarAccessToken = accessToken
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendLockCommand(vehicleId: String, accessToken: String, lock: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val action = if (lock) "LOCK" else "UNLOCK"
                post("$BASE_URL/vehicles/$vehicleId/security", accessToken, """{"action":"$action"}""")
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun sendChargeCommand(vehicleId: String, accessToken: String, start: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val action = if (start) "START" else "STOP"
                post("$BASE_URL/vehicles/$vehicleId/charge", accessToken, """{"action":"$action"}""")
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun get(url: String, token: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Smartcar HTTP ${resp.code}: ${resp.message}")
            return resp.body?.string() ?: "{}"
        }
    }

    private fun post(url: String, token: String, bodyJson: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .post(bodyJson.toRequestBody(JSON_TYPE))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Smartcar HTTP ${resp.code}: ${resp.message}")
            return resp.body?.string() ?: "{}"
        }
    }
}
