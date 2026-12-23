package com.apexdrive.app.data.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.apexdrive.app.domain.model.DtcCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

data class PairedObdDevice(
    val name: String,
    val address: String
)

data class ObdSnapshot(
    val rpm: Int?,
    val speedMph: Int?,
    val coolantTempF: Int?,
    val fuelPercent: Int?,
    val batteryVoltage: Double?,
    val dtcCodes: List<DtcCode>
)

/**
 * Real Android Bluetooth Classic (SPP) client for standard ELM327 OBD-II adapters.
 * Works with virtually any gasoline, hybrid, or EV built since 1996.
 */
class Obd2BluetoothClient(private val context: Context) {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var socket: BluetoothSocket? = null

    private fun adapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): Result<List<PairedObdDevice>> {
        return try {
            val bt = adapter() ?: return Result.failure(IllegalStateException("Bluetooth is unavailable on this device"))
            if (!bt.isEnabled) {
                return Result.failure(IllegalStateException("Turn on Bluetooth to scan for OBD-II adapters"))
            }
            val bonded = bt.bondedDevices.orEmpty().map { device: BluetoothDevice ->
                PairedObdDevice(
                    name = device.name ?: "Unknown Bluetooth Device",
                    address = device.address
                )
            }.sortedByDescending {
                val lower = it.name.lowercase()
                lower.contains("obd") || lower.contains("elm") || lower.contains("veepeak") || lower.contains("vgate")
            }
            Result.success(bonded)
        } catch (se: SecurityException) {
            Result.failure(IllegalStateException("Grant Nearby Devices / Bluetooth permission to connect OBD-II"))
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectAndReadSnapshot(deviceAddress: String): Result<ObdSnapshot> = withContext(Dispatchers.IO) {
        try {
            disconnect()
            val bt = adapter() ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable"))
            val device = bt.getRemoteDevice(deviceAddress)
            val rfcomm = device.createRfcommSocketToServiceRecord(SPP_UUID)
            bt.cancelDiscovery()
            rfcomm.connect()
            socket = rfcomm

            // Standard ELM327 initialization
            sendCommand(rfcomm, "ATZ")
            sendCommand(rfcomm, "ATE0")
            sendCommand(rfcomm, "ATL0")
            sendCommand(rfcomm, "ATSP0")

            val rpm = Obd2Parser.parseRpm(sendCommand(rfcomm, "010C"))
            val speed = Obd2Parser.parseSpeedMph(sendCommand(rfcomm, "010D"))
            val coolant = Obd2Parser.parseCoolantTempF(sendCommand(rfcomm, "0105"))
            val fuel = Obd2Parser.parseFuelLevelPercent(sendCommand(rfcomm, "012F"))
            val voltage = Obd2Parser.parseBatteryVoltage(sendCommand(rfcomm, "ATRV"))
            val dtcs = Obd2Parser.parseDtcCodes(sendCommand(rfcomm, "03"))

            Result.success(
                ObdSnapshot(
                    rpm = rpm,
                    speedMph = speed,
                    coolantTempF = coolant,
                    fuelPercent = fuel,
                    batteryVoltage = voltage,
                    dtcCodes = dtcs
                )
            )
        } catch (se: SecurityException) {
            Result.failure(IllegalStateException("Bluetooth Connect permission required"))
        } catch (io: IOException) {
            disconnect()
            Result.failure(IllegalStateException("Could not reach OBD-II adapter: ${io.message}"))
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

    private fun sendCommand(sock: BluetoothSocket, cmd: String): String {
        val output = sock.outputStream
        val input = sock.inputStream
        output.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        output.flush()

        val buffer = StringBuilder()
        val deadline = System.currentTimeMillis() + 2500L
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val ch = input.read()
                if (ch == -1) break
                val c = ch.toChar()
                buffer.append(c)
                if (c == '>') break
            } else {
                Thread.sleep(25)
            }
        }
        return buffer.toString()
    }
}
