package com.apexdrive.app.domain.model

import com.apexdrive.app.data.smartcar.SmartcarApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityResolverTest {

    @Test
    fun `gas car completely hides EV charging, summon, frunk, and remote climate when unsupported`() {
        val gasCaps = VehicleCapabilities.modernGas()
        val sections = CapabilityResolver.resolveMenuSections(gasCaps)
        val quickActions = CapabilityResolver.resolveQuickActions(gasCaps)

        assertTrue(MenuSection.FUEL in sections)
        assertTrue(MenuSection.CONTROLS in sections)
        assertTrue(MenuSection.DIAGNOSTICS in sections)

        assertFalse(MenuSection.CHARGING in sections)
        assertFalse(MenuSection.SUMMON in sections)
        assertFalse(MenuSection.CLIMATE in sections)
        assertFalse(QuickAction.CHARGE_PORT in quickActions)
        assertFalse(QuickAction.FRUNK in quickActions)
        assertTrue(QuickAction.REMOTE_START in quickActions)
    }

    @Test
    fun `full electric vehicle exposes charging and summon while hiding gas fuel tank`() {
        val evCaps = VehicleCapabilities.fullElectric()
        val sections = CapabilityResolver.resolveMenuSections(evCaps)

        assertTrue(MenuSection.CHARGING in sections)
        assertTrue(MenuSection.CLIMATE in sections)
        assertTrue(MenuSection.SUMMON in sections)
        assertTrue(MenuSection.SECURITY in sections)
        assertFalse(MenuSection.FUEL in sections)
    }

    @Test
    fun `plug-in hybrid exposes both electric charging and gas fuel tank`() {
        val phevCaps = VehicleCapabilities.plugInHybrid()
        val sections = CapabilityResolver.resolveMenuSections(phevCaps)

        assertTrue(MenuSection.CHARGING in sections)
        assertTrue(MenuSection.FUEL in sections)
        assertTrue(MenuSection.CLIMATE in sections)
        assertFalse(MenuSection.SUMMON in sections)
    }

    @Test
    fun `obd-only older gas car hides all remote controls, climate, security, and location`() {
        val obdCaps = VehicleCapabilities.obdOnlyGas()
        val sections = CapabilityResolver.resolveMenuSections(obdCaps)

        assertEquals(
            listOf(
                MenuSection.FUEL,
                MenuSection.OBD_DRIVE,
                MenuSection.DIAGNOSTICS,
                MenuSection.SPECS,
                MenuSection.COMPATIBILITY,
                MenuSection.SOFTWARE
            ),
            sections
        )
    }

    @Test
    fun `smartcar permissions map accurately to adaptive capabilities`() {
        val gasPerms = setOf("read_fuel", "read_location", "control_security", "read_tires")
        val caps = SmartcarApiClient.capabilitiesFromPermissions(gasPerms)

        assertTrue(caps.hasFuelTank)
        assertTrue(caps.hasGpsLocation)
        assertTrue(caps.hasRemoteLock)
        assertTrue(caps.hasTirePressure)
        assertFalse(caps.hasBatteryCharging)
        assertFalse(caps.hasFrunk)
        assertFalse(caps.hasSentryMode)
    }

    @Test
    fun `openpilot menu is hidden unless an openpilot device is detected`() {
        val withoutDevice = VehicleCapabilities.modernGas().copy(hasOpenpilotDevice = false)
        assertFalse(MenuSection.OPENPILOT in CapabilityResolver.resolveMenuSections(withoutDevice))

        val withDevice = withoutDevice.copy(hasOpenpilotDevice = true)
        assertTrue(MenuSection.OPENPILOT in CapabilityResolver.resolveMenuSections(withDevice))
    }
}
