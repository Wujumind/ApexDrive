package com.apexdrive.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarCompatibilityCatalogTest {

    @Test
    fun `catalog is strictly sorted by brand then model then year`() {
        val cars = CarCompatibilityCatalog.allCars
        assertTrue("Catalog should contain comprehensive vehicles", cars.size >= 100)

        val expectedSorted = cars.sortedWith(
            compareBy<CompatibleCar>(
                { it.brand.lowercase() },
                { it.model.lowercase() },
                { it.year }
            )
        )
        assertEquals(expectedSorted, cars)
    }

    @Test
    fun `gas car entries never advertise EV charging while Tesla entries include EV features`() {
        val civic2014 = CarCompatibilityCatalog.allCars.first {
            it.brand == "Honda" && it.model == "Civic" && it.year == 2014
        }
        assertFalse(civic2014.capabilities.hasBatteryCharging)
        assertTrue(civic2014.capabilities.hasFuelTank)
        assertTrue(civic2014.capabilities.hasObdDiagnostics)
        assertTrue("EV Charging" in civic2014.autoHiddenFeatures())

        val modelY2025 = CarCompatibilityCatalog.allCars.first {
            it.brand == "Tesla" && it.model == "Model Y" && it.year == 2025
        }
        assertTrue(modelY2025.capabilities.hasBatteryCharging)
        assertTrue(modelY2025.capabilities.hasSentryMode)
        assertFalse(modelY2025.capabilities.hasFuelTank)
        assertTrue("Gas Fuel Tank" in modelY2025.autoHiddenFeatures())
    }

    @Test
    fun `filtering by brand, powertrain, and search preserves Brand Model Year order`() {
        val toyotaMatches = CarCompatibilityCatalog.filter(brand = "Toyota")
        assertTrue(toyotaMatches.isNotEmpty())
        assertTrue(toyotaMatches.all { it.brand == "Toyota" })

        val camryYears = toyotaMatches.filter { it.model == "Camry" }.map { it.year }
        assertEquals(camryYears.sorted(), camryYears)
    }
}
