package com.apexdrive.app.auto

import com.apexdrive.app.domain.model.VehicleCapabilities
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoMenuResolverTest {

    @Test
    fun `android auto hides EV charging and openpilot on gas car without comma hardware`() {
        val gas = VehicleCapabilities.modernGas()
        val dests = AutoMenuResolver.resolveDestinations(gas, hasStations = true)

        assertTrue(AutoDestination.OBD_LIVE in dests)
        assertTrue(AutoDestination.CONTROLS in dests)
        assertTrue(AutoDestination.FUEL in dests)
        assertTrue(AutoDestination.STATIONS in dests)

        assertFalse(AutoDestination.CHARGING in dests)
        assertFalse(AutoDestination.CLIMATE in dests)
        assertFalse(AutoDestination.OPENPILOT in dests)
    }

    @Test
    fun `android auto reveals openpilot destination only when comma device is detected`() {
        val gasWithOpenpilot = VehicleCapabilities.modernGas().copy(hasOpenpilotDevice = true)
        val dests = AutoMenuResolver.resolveDestinations(gasWithOpenpilot, hasStations = false)

        assertTrue(AutoDestination.OPENPILOT in dests)
        assertFalse(AutoDestination.STATIONS in dests)
    }

    @Test
    fun `android auto shows both charging and fuel for plug-in hybrids`() {
        val phev = VehicleCapabilities.plugInHybrid()
        val dests = AutoMenuResolver.resolveDestinations(phev, hasStations = true)

        assertTrue(AutoDestination.CHARGING in dests)
        assertTrue(AutoDestination.FUEL in dests)
        assertTrue(AutoDestination.CLIMATE in dests)
    }
}
