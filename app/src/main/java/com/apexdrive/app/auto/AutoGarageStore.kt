package com.apexdrive.app.auto

import android.content.Context
import com.apexdrive.app.data.repository.GarageStorage
import com.apexdrive.app.domain.model.Vehicle
import com.apexdrive.app.domain.model.VehicleCapabilities

enum class AutoDestination {
    OBD_LIVE,
    CONTROLS,
    CLIMATE,
    CHARGING,
    FUEL,
    OPENPILOT,
    STATIONS
}

/**
 * Pure capability resolver for Android Auto menus so unsupported features
 * are strictly omitted on the car display as well.
 */
object AutoMenuResolver {
    fun resolveDestinations(capabilities: VehicleCapabilities, hasStations: Boolean): List<AutoDestination> {
        return buildList {
            if (capabilities.hasObdDiagnostics) add(AutoDestination.OBD_LIVE)
            if (capabilities.hasAnyRemoteControls) add(AutoDestination.CONTROLS)
            if (capabilities.hasRemoteClimate) add(AutoDestination.CLIMATE)
            if (capabilities.hasBatteryCharging) add(AutoDestination.CHARGING)
            if (capabilities.hasFuelTank) add(AutoDestination.FUEL)
            if (capabilities.hasOpenpilotDevice) add(AutoDestination.OPENPILOT)
            if (capabilities.hasGpsLocation && hasStations) add(AutoDestination.STATIONS)
        }
    }
}

/**
 * Shared garage accessor used by Android Auto screens so phone and car displays
 * stay completely in sync.
 */
class AutoGarageStore(context: Context) {
    private val storage = GarageStorage(context.applicationContext)

    fun loadAllVehicles(): List<Vehicle> = storage.loadVehicles()

    fun getActiveVehicle(): Vehicle {
        val list = storage.loadVehicles()
        val savedId = storage.loadSelectedVehicleId()
        return list.firstOrNull { it.id == savedId } ?: list.first()
    }

    fun cycleActiveVehicle(): Vehicle {
        val list = storage.loadVehicles()
        if (list.size <= 1) return list.first()
        val currentId = storage.loadSelectedVehicleId()
        val currentIdx = list.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val next = list[(currentIdx + 1) % list.size]
        storage.saveSelectedVehicleId(next.id)
        return next
    }

    fun updateActiveVehicle(transform: (Vehicle) -> Vehicle): Vehicle {
        val list = storage.loadVehicles().toMutableList()
        val savedId = storage.loadSelectedVehicleId()
        val idx = list.indexOfFirst { it.id == savedId }.coerceAtLeast(0)
        val updated = transform(list[idx])
        list[idx] = updated
        storage.saveVehicles(list)
        storage.saveSelectedVehicleId(updated.id)
        return updated
    }
}
