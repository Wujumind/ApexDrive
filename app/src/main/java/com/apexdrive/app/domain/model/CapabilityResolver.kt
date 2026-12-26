package com.apexdrive.app.domain.model

enum class QuickAction {
    LOCK,
    CLIMATE,
    REMOTE_START,
    CHARGE_PORT,
    FRUNK,
    TRUNK,
    HONK_FLASH,
    SENTRY,
    OBD_SCAN
}

enum class MenuSection(val title: String) {
    CONTROLS("Controls"),
    CLIMATE("Climate"),
    CHARGING("Charging"),
    FUEL("Fuel & Range"),
    LOCATION("Location"),
    SECURITY("Security & Drivers"),
    OPENPILOT("openpilot"),
    SUMMON("Summon"),
    OBD_DRIVE("Live Drive Display"),
    DIAGNOSTICS("Diagnostics & OBD-II"),
    SCHEDULE("Schedule"),
    SPECS("Specs & Capabilities"),
    COMPATIBILITY("Car Compatibility"),
    SOFTWARE("Software")
}

/**
 * Pure capability resolver that computes the exact UI actions and sections
 * for any vehicle. Unsupported features are strictly excluded.
 */
object CapabilityResolver {

    /**
     * Returns up to 4 Tesla-style quick-action buttons tailored to this vehicle.
     * Returns an empty list if the vehicle has no remote/quick actions.
     */
    fun resolveQuickActions(capabilities: VehicleCapabilities): List<QuickAction> {
        val actions = mutableListOf<QuickAction>()
        if (capabilities.hasRemoteLock) actions += QuickAction.LOCK
        if (capabilities.hasRemoteClimate) {
            actions += QuickAction.CLIMATE
        } else if (capabilities.hasRemoteStart) {
            actions += QuickAction.REMOTE_START
        }
        if (capabilities.hasChargePortControl) {
            actions += QuickAction.CHARGE_PORT
        } else if (capabilities.hasFrunk) {
            actions += QuickAction.FRUNK
        } else if (capabilities.hasPowerTrunk) {
            actions += QuickAction.TRUNK
        }
        if (capabilities.hasFrunk && QuickAction.FRUNK !in actions) {
            actions += QuickAction.FRUNK
        } else if (capabilities.hasSentryMode && QuickAction.SENTRY !in actions) {
            actions += QuickAction.SENTRY
        } else if (capabilities.hasHornAndLights && QuickAction.HONK_FLASH !in actions) {
            actions += QuickAction.HONK_FLASH
        } else if (capabilities.hasPowerTrunk && QuickAction.TRUNK !in actions) {
            actions += QuickAction.TRUNK
        } else if (capabilities.hasObdDiagnostics && QuickAction.OBD_SCAN !in actions) {
            actions += QuickAction.OBD_SCAN
        }
        return actions.take(4)
    }

    /**
     * Returns the ordered list of Tesla-style menu sections supported by this vehicle.
     * Notice:
     * - Gas-only cars will NEVER see CHARGING, SUMMON, or EV-only menus.
     * - EV-only cars will NEVER see FUEL.
     * - Plug-in hybrids naturally see BOTH CHARGING and FUEL.
     * - OBD-II-only older cars omit CONTROLS, CLIMATE, LOCATION, SECURITY, SCHEDULE
     *   and surface FUEL + DIAGNOSTICS right at the top.
     */
    fun resolveMenuSections(capabilities: VehicleCapabilities): List<MenuSection> {
        val sections = mutableListOf<MenuSection>()
        if (capabilities.hasAnyRemoteControls) sections += MenuSection.CONTROLS
        if (capabilities.hasRemoteClimate) sections += MenuSection.CLIMATE
        if (capabilities.hasBatteryCharging) sections += MenuSection.CHARGING
        if (capabilities.hasFuelTank) sections += MenuSection.FUEL
        if (capabilities.hasGpsLocation) sections += MenuSection.LOCATION
        if (capabilities.hasAnySecurityFeatures) sections += MenuSection.SECURITY
        if (capabilities.hasOpenpilotDevice) sections += MenuSection.OPENPILOT
        if (capabilities.hasSummon) sections += MenuSection.SUMMON
        if (capabilities.hasObdDiagnostics) sections += MenuSection.OBD_DRIVE
        if (capabilities.hasAnyDiagnostics) sections += MenuSection.DIAGNOSTICS
        if (capabilities.hasAnyScheduleFeatures) sections += MenuSection.SCHEDULE
        sections += MenuSection.SPECS
        sections += MenuSection.COMPATIBILITY
        sections += MenuSection.SOFTWARE
        return sections
    }

    fun combinedRangeMiles(vehicle: Vehicle): Int {
        var total = 0
        if (vehicle.capabilities.hasBatteryCharging) total += vehicle.state.electricRangeMiles
        if (vehicle.capabilities.hasFuelTank) total += vehicle.state.fuelRangeMiles
        return total
    }
}
