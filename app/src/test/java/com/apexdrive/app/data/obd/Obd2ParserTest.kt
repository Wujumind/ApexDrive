package com.apexdrive.app.data.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Obd2ParserTest {

    @Test
    fun `parses engine RPM from ELM327 hex response`() {
        // 0x0C80 = 3200 -> 3200 / 4 = 800 RPM
        assertEquals(800, Obd2Parser.parseRpm("41 0C 0C 80 \r\n>"))
    }

    @Test
    fun `parses vehicle speed in mph`() {
        // 0x64 = 100 km/h -> 62 mph
        assertEquals(62, Obd2Parser.parseSpeedMph("41 0D 64>"))
    }

    @Test
    fun `parses coolant and intake air temperatures in Fahrenheit`() {
        // 0x82 = 130 -> 90 C -> 194 F
        assertEquals(194, Obd2Parser.parseCoolantTempF("41 05 82>"))
        // 0x41 = 65 -> 25 C -> 77 F
        assertEquals(77, Obd2Parser.parseIntakeTempF("41 0F 41>"))
    }

    @Test
    fun `parses throttle position, engine load, and manifold boost PSI`() {
        // 0x80 = 128 -> ~50%
        assertEquals(50, Obd2Parser.parseThrottlePercent("41 11 80>"))
        assertEquals(50, Obd2Parser.parseEngineLoadPercent("41 04 80>"))
        // 0x96 = 150 kPa -> +48.675 kPa gauge -> ~7.1 PSI boost
        assertEquals(7.1, Obd2Parser.parseBoostPsi("41 0B 96>")!!, 0.2)
    }

    @Test
    fun `parses MAF airflow and computes instant MPG`() {
        // 0x05DC = 1500 -> 15.0 g/s
        val maf = Obd2Parser.parseMafGramsPerSec("41 10 05 DC>")
        assertEquals(15.0, maf!!, 0.01)
        // 60 mph at 15.0 g/s -> 28.4 mpg
        assertEquals(28.4, Obd2Parser.estimateInstantMpg(60, maf)!!, 0.2)
        assertNull(Obd2Parser.estimateInstantMpg(0, maf))
    }

    @Test
    fun `parses fuel tank level percentage and 12v battery voltage`() {
        assertEquals(50, Obd2Parser.parseFuelLevelPercent("41 2F 80>"))
        assertEquals(14.1, Obd2Parser.parseBatteryVoltage("14.1V\r>")!!, 0.01)
    }

    @Test
    fun `parses Mode 03 diagnostic trouble codes`() {
        val codes = Obd2Parser.parseDtcCodes("43 04 42 01 71 00 00>")
        assertEquals(2, codes.size)
        assertEquals("P0442", codes[0].code)
        assertEquals("P0171", codes[1].code)
        assertTrue(codes[0].description.contains("EVAP"))
    }
}
