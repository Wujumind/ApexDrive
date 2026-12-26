package com.apexdrive.app.data.obd

import com.apexdrive.app.domain.model.DtcCode
import kotlin.math.roundToInt

/**
 * Pure ELM327 / OBD-II response parser.
 * Supports Mode 01 live driving PIDs, Mode 03 Diagnostic Trouble Codes (DTCs),
 * and ELM327 AT voltage responses.
 */
object Obd2Parser {

    /**
     * Strips whitespace, prompts ('>'), and search banners to isolate hex bytes.
     */
    fun cleanHexResponse(raw: String): String {
        return raw.uppercase()
            .replace("SEARCHING...", "")
            .replace("NO DATA", "")
            .replace(">", "")
            .replace("\r", "")
            .replace("\n", "")
            .replace(" ", "")
            .trim()
    }

    /** Mode 01 PID 0C: Engine RPM = ((A * 256) + B) / 4 */
    fun parseRpm(raw: String): Int? {
        val bytes = extractPidBytes(raw, "410C", 2) ?: return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    /** Mode 01 PID 0D: Vehicle speed in km/h -> mph */
    fun parseSpeedMph(raw: String): Int? {
        val bytes = extractPidBytes(raw, "410D", 1) ?: return null
        return (bytes[0] * 0.621371).roundToInt()
    }

    /** Mode 01 PID 05: Engine coolant temp = (A - 40) °C -> °F */
    fun parseCoolantTempF(raw: String): Int? {
        val bytes = extractPidBytes(raw, "4105", 1) ?: return null
        val celsius = bytes[0] - 40
        return ((celsius * 9.0 / 5.0) + 32.0).roundToInt()
    }

    /** Mode 01 PID 0F: Intake air temp = (A - 40) °C -> °F */
    fun parseIntakeTempF(raw: String): Int? {
        val bytes = extractPidBytes(raw, "410F", 1) ?: return null
        val celsius = bytes[0] - 40
        return ((celsius * 9.0 / 5.0) + 32.0).roundToInt()
    }

    /** Mode 01 PID 11: Throttle position = (A * 100) / 255 */
    fun parseThrottlePercent(raw: String): Int? {
        val bytes = extractPidBytes(raw, "4111", 1) ?: return null
        return ((bytes[0] * 100.0) / 255.0).roundToInt().coerceIn(0, 100)
    }

    /** Mode 01 PID 04: Calculated engine load = (A * 100) / 255 */
    fun parseEngineLoadPercent(raw: String): Int? {
        val bytes = extractPidBytes(raw, "4104", 1) ?: return null
        return ((bytes[0] * 100.0) / 255.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * Mode 01 PID 0B: Intake manifold absolute pressure (kPa).
     * Converted to boost/vacuum gauge PSI relative to atmospheric ~101.3 kPa.
     */
    fun parseBoostPsi(raw: String): Double? {
        val bytes = extractPidBytes(raw, "410B", 1) ?: return null
        val kpaGauge = bytes[0] - 101.325
        val psi = kpaGauge * 0.145038
        return (psi * 10.0).roundToInt() / 10.0
    }

    /** Mode 01 PID 10: MAF air flow rate (g/s) = ((A * 256) + B) / 100 */
    fun parseMafGramsPerSec(raw: String): Double? {
        val bytes = extractPidBytes(raw, "4110", 2) ?: return null
        return ((bytes[0] * 256) + bytes[1]) / 100.0
    }

    /**
     * Estimates instantaneous MPG from live speed (mph) and MAF airflow (g/s)
     * assuming stoichiometric 14.7:1 gasoline air-fuel ratio (~7.107 * mph / maf).
     */
    fun estimateInstantMpg(speedMph: Int, mafGramsPerSec: Double?): Double? {
        if (speedMph <= 1 || mafGramsPerSec == null || mafGramsPerSec <= 0.4) return null
        val mpg = (7.107 * speedMph) / mafGramsPerSec
        return (mpg.coerceIn(2.0, 99.9) * 10.0).roundToInt() / 10.0
    }

    /** Mode 01 PID 2F: Fuel tank level input = (A * 100) / 255 */
    fun parseFuelLevelPercent(raw: String): Int? {
        val bytes = extractPidBytes(raw, "412F", 1) ?: return null
        return ((bytes[0] * 100.0) / 255.0).roundToInt().coerceIn(0, 100)
    }

    /** ELM327 command "ATRV" returns voltage string such as "14.1V" */
    fun parseBatteryVoltage(raw: String): Double? {
        val match = Regex("""(\d+\.\d+)\s*V?""", RegexOption.IGNORE_CASE).find(raw)
        return match?.groupValues?.get(1)?.toDoubleOrNull()
    }

    /** Mode 03: Parse stored Diagnostic Trouble Codes (e.g. "43 01 33 03 00" -> P0133, P0300) */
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
        "P0174" -> "System Too Lean (Bank 2)"
        "P0300" -> "Random / Multiple Cylinder Misfire Detected"
        "P0301" -> "Cylinder 1 Misfire Detected"
        "P0302" -> "Cylinder 2 Misfire Detected"
        "P0420" -> "Catalyst System Efficiency Below Threshold"
        "P0442" -> "EVAP Emission Control System Leak Detected (Small)"
        "P0455" -> "EVAP Emission Control System Leak Detected (Large)"
        "P0128" -> "Coolant Thermostat Below Regulating Temperature"
        else -> "Standard OBD-II Powertrain / Chassis Fault Code"
    }
}
