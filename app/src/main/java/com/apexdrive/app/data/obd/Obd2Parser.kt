package com.apexdrive.app.data.obd

import com.apexdrive.app.domain.model.DtcCode
import kotlin.math.roundToInt

/**
 * Pure ELM327 / OBD-II response parser.
 * Handles Mode 01 live PIDs and Mode 03 Diagnostic Trouble Codes (DTCs).
 */
object Obd2Parser {

    /**
     * Strips whitespace, prompts ('>'), and echoes to isolate hex bytes.
     */
    fun cleanHexResponse(raw: String): String {
        return raw.uppercase()
            .replace("SEARCHING...", "")
            .replace(">", "")
            .replace("\r", "")
            .replace("\n", "")
            .replace(" ", "")
            .trim()
    }

    /**
     * Mode 01 PID 0C: Engine RPM = ((A * 256) + B) / 4
     * Expected response prefix: "410C" + 2 bytes (4 hex chars)
     */
    fun parseRpm(raw: String): Int? {
        val bytes = extractPidBytes(raw, "410C", 2) ?: return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    /**
     * Mode 01 PID 0D: Vehicle speed in km/h -> converted to mph
     */
    fun parseSpeedMph(raw: String): Int? {
        val bytes = extractPidBytes(raw, "410D", 1) ?: return null
        val kmh = bytes[0]
        return (kmh * 0.621371).roundToInt()
    }

    /**
     * Mode 01 PID 05: Engine coolant temperature = (A - 40) °C -> converted to °F
     */
    fun parseCoolantTempF(raw: String): Int? {
        val bytes = extractPidBytes(raw, "4105", 1) ?: return null
        val celsius = bytes[0] - 40
        return ((celsius * 9.0 / 5.0) + 32.0).roundToInt()
    }

    /**
     * Mode 01 PID 2F: Fuel tank level input = (A * 100) / 255
     */
    fun parseFuelLevelPercent(raw: String): Int? {
        val bytes = extractPidBytes(raw, "412F", 1) ?: return null
        return ((bytes[0] * 100.0) / 255.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * ELM327 command "ATRV" returns voltage string such as "14.1V"
     */
    fun parseBatteryVoltage(raw: String): Double? {
        val match = Regex("""(\d+\.\d+)\s*V?""", RegexOption.IGNORE_CASE).find(raw)
        return match?.groupValues?.get(1)?.toDoubleOrNull()
    }

    /**
     * Mode 03: Parse stored Diagnostic Trouble Codes (e.g. "43 01 33 03 00" -> P0133, P0300)
     */
    fun parseDtcCodes(raw: String): List<DtcCode> {
        val cleaned = cleanHexResponse(raw)
        val idx = cleaned.indexOf("43")
        if (idx == -1) return emptyList()
        val payload = cleaned.substring(idx + 2)
        val result = mutableListOf<DtcCode>()
        var i = 0
        while (i + 4 <= payload.length) {
            val chunk = payload.substring(i, i + 4)
            i += 4
            if (chunk == "0000") continue
            val firstNibble = chunk[0].digitToIntOrNull(16) ?: continue
            val prefix = when (firstNibble shr 2) {
                0 -> 'P'
                1 -> 'C'
                2 -> 'B'
                else -> 'U'
            }
            val secondDigit = firstNibble and 0x03
            val code = "$prefix$secondDigit${chunk.substring(1)}"
            result += DtcCode(
                code = code,
                description = lookupDtcDescription(code),
                severity = if (code.startsWith("P03") || code.startsWith("P02")) "High" else "Moderate"
            )
        }
        return result.distinctBy { it.code }
    }

    private fun extractPidBytes(raw: String, prefix: String, count: Int): List<Int>? {
        val cleaned = cleanHexResponse(raw)
        val idx = cleaned.indexOf(prefix)
        if (idx == -1) return null
        val start = idx + prefix.length
        if (cleaned.length < start + count * 2) return null
        val bytes = mutableListOf<Int>()
        for (i in 0 until count) {
            val hex = cleaned.substring(start + i * 2, start + i * 2 + 2)
            val value = hex.toIntOrNull(16) ?: return null
            bytes += value
        }
        return bytes
    }

    private fun lookupDtcDescription(code: String): String = when (code) {
        "P0133" -> "O2 Sensor Circuit Slow Response (Bank 1 Sensor 1)"
        "P0171" -> "System Too Lean (Bank 1)"
        "P0300" -> "Random / Multiple Cylinder Misfire Detected"
        "P0420" -> "Catalyst System Efficiency Below Threshold"
        "P0442" -> "EVAP Emission Control System Leak Detected (Small)"
        "P0455" -> "EVAP Emission Control System Leak Detected (Large)"
        "P0128" -> "Coolant Thermostat Below Regulating Temperature"
        else -> "Standard OBD-II Powertrain / Chassis Fault Code"
    }
}
