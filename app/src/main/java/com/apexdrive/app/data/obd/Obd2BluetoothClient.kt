package com.apexdrive.app.data.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.apexdrive.app.domain.model.DtcCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

data class PairedObdDevice(
    val name: String,
    val address: String,
    val isLikelyObdAdapter: Boolean = false
)

data class ObdSnapshot(
    val rpm: Int? = null,
    val speedMph: Int? = null,
    val throttlePercent: Int? = null,
    val engineLoadPercent: Int? = null,
    val boostPsi: Double? = null,
    val coolantTempF: Int? = null,
    val intakeTempF: Int? = null,
    val fuelPercent: Int? = null,
    val batteryVoltage: Double? = null,
    val instantMpg: Double? = null,
    val dtcCodes: List<DtcCode>? = null
)

/**
 * Real Android Bluetooth Classic (RFCOMM SPP) streaming client for ELM327 OBD-II scanners
 * (Veepeak, OBDLink, Vgate, BAFX, Carista, generic ELM327 v1.5/v2.1).
 *
 * Keeps the RFCOMM socket open and continuously streams fast driving PIDs (RPM, Speed,
 * Throttle, Engine Load, Boost) + periodic slow PIDs (Coolant, Intake, Fuel, 12V, DTCs)
 * directly to the Tesla-style Live Drive Display.
 */
class Obd2BluetoothClient(private val context: Context) {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private val OBD_NAME_HINTS = listOf(
            "obd", "elm", "veepeak", "vgate", "bafx", "carista", "bluedriver", "obdlink", "vlink", "konnwei", "scantool"
        )
    }

    @Volatile
    private var socket: BluetoothSocket? = null

    private fun adapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): Result<List<PairedObdDevice>> {
        return try {
            val bt = adapter() ?: return Result.failure(IllegalStateException("Bluetooth is unavailable on this Android device"))
            if (!bt.isEnabled) {
                return Result.failure(IllegalStateException("Turn on Bluetooth to connect your OBD-II scanner"))
            }
            val bonded = bt.bondedDevices.orEmpty().map { device: BluetoothDevice ->
                val displayName = device.name ?: "Bluetooth Device"
                val lower = displayName.lowercase()
                val likelyObd = OBD_NAME_HINTS.any { hint -> lower.contains(hint) }
                PairedObdDevice(
                    name = displayName,
                    address = device.address,
                    isLikelyObdAdapter = likelyObd
                )
            }.sortedWith(
                compareByDescending<PairedObdDevice> { it.isLikelyObdAdapter }
                    .thenBy { it.name.lowercase() }
            )
            Result.success(bonded)
        } catch (_: SecurityException) {
            Result.failure(IllegalStateException("Grant Nearby Devices / Bluetooth permission to connect OBD-II"))
        }
    }

    /**
     * Connects to the specified Bluetooth OBD-II scanner, initializes ELM327,
     * and emits continuous live [ObdSnapshot] frames until cancelled or disconnected.
     */
    @SuppressLint("MissingPermission")
    fun streamLiveTelemetry(deviceAddress: String): Flow<ObdSnapshot> = flow {
        disconnect()
        val bt = adapter() ?: throw IllegalStateException("Bluetooth unavailable")
        val device = bt.getRemoteDevice(deviceAddress)
        val rfcomm = device.createRfcommSocketToServiceRecord(SPP_UUID)
        bt.cancelDiscovery()
        rfcomm.connect()
        socket = rfcomm

        // Standard fast ELM327 initialization sequence
        sendCommand(rfcomm, "ATZ", timeoutMs = 2500L)
        sendCommand(rfcomm, "ATE0")
        sendCommand(rfcomm, "ATL0")
        sendCommand(rfcomm, "ATS0")
        sendCommand(rfcomm, "ATH0")
        sendCommand(rfcomm, "ATSP0", timeoutMs = 3000L)

        // Initial full read including slow sensors and DTC fault codes
        var coolant = Obd2Parser.parseCoolantTempF(sendCommand(rfcomm, "0105"))
        var intake = Obd2Parser.parseIntakeTempF(sendCommand(rfcomm, "010F"))
        var fuel = Obd2Parser.parseFuelLevelPercent(sendCommand(rfcomm, "012F"))
        var voltage = Obd2Parser.parseBatteryVoltage(sendCommand(rfcomm, "ATRV"))
        val initialDtcs = Obd2Parser.parseDtcCodes(sendCommand(rfcomm, "03", timeoutMs = 2500L))

        var tick = 0
        while (currentCoroutineContext().isActive && rfcomm.isConnected) {
            val speed = Obd2Parser.parseSpeedMph(sendCommand(rfcomm, "010D"))
            val rpm = Obd2Parser.parseRpm(sendCommand(rfcomm, "010C"))
            val throttle = Obd2Parser.parseThrottlePercent(sendCommand(rfcomm, "0111"))
            val load = Obd2Parser.parseEngineLoadPercent(sendCommand(rfcomm, "0104"))
            val boost = Obd2Parser.parseBoostPsi(sendCommand(rfcomm, "010B"))
            val maf = Obd2Parser.parseMafGramsPerSec(sendCommand(rfcomm, "0110"))
            val instantMpg = if (speed != null) Obd2Parser.estimateInstantMpg(speed, maf) else null

            // Refresh slow-changing sensors every 8 cycles to keep speedometer & RPM ultra-responsive
            if (tick > 0 && tick % 8 == 0) {
                Obd2Parser.parseCoolantTempF(sendCommand(rfcomm, "0105"))?.let { coolant = it }
                Obd2Parser.parseIntakeTempF(sendCommand(rfcomm, "010F"))?.let { intake = it }
                Obd2Parser.parseFuelLevelPercent(sendCommand(rfcomm, "012F"))?.let { fuel = it }
                Obd2Parser.parseBatteryVoltage(sendCommand(rfcomm, "ATRV"))?.let { voltage = it }
            }

            emit(
                ObdSnapshot(
                    rpm = rpm,
                    speedMph = speed,
                    throttlePercent = throttle,
                    engineLoadPercent = load,
                    boostPsi = boost,
                    coolantTempF = coolant,
                    intakeTempF = intake,
                    fuelPercent = fuel,
                    batteryVoltage = voltage,
                    instantMpg = instantMpg,
                    dtcCodes = if (tick == 0) initialDtcs else null
                )
            )
            tick++
            delay(180L)
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Sends Mode 04 ("04") to clear stored Check-Engine DTCs if an adapter is connected.
     */
    suspend fun clearDtcCodes(): Result<Unit> = withContext(Dispatchers.IO) {
        val sock = socket ?: return@withContext Result.failure(IllegalStateException("No active OBD-II connection"))
        try {
            sendCommand(sock, "04", timeoutMs = 2500L)
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    /**
     * Reads current Mode 03 DTCs on demand while connected.
     */
    suspend fun readDtcCodesNow(): Result<List<DtcCode>> = withContext(Dispatchers.IO) {
        val sock = socket ?: return@withContext Result.failure(IllegalStateException("No active OBD-II connection"))
        try {
            val raw = sendCommand(sock, "03", timeoutMs = 2500L)
            Result.success(Obd2Parser.parseDtcCodes(raw))
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    fun disconnect() {
        try {
            socket?.close()
        } catch (_: IOException) {
        } finally {
            socket = null
        }
    }

    private fun sendCommand(sock: BluetoothSocket, cmd: String, timeoutMs: Long = 1400L): String {
        val output = sock.outputStream
        val input = sock.inputStream
        output.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        output.flush()

        val buffer = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val ch = input.read()
                if (ch == -1) break
                val c = ch.toChar()
                buffer.append(c)
                if (c == '>') break
            } else {
                Thread.sleep(15)
            }
        }
        return buffer.toString()
    }
}
