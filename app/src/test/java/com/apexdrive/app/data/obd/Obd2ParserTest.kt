package com.apexdrive.app.data.obd

import org.junit.Assert.assertEquals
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
    fun `parses coolant temperature in Fahrenheit`() {
        // 0x82 = 130 -> 130 - 40 = 90 C -> 194 F
        assertEquals(194, Obd2Parser.parseCoolantTempF("41 05 82>"))
    }

    @Test
    fun `parses fuel tank level percentage`() {
        // 0x80 = 128 -> ~50%
        assertEquals(50, Obd2Parser.parseFuelLevelPercent("41 2F 80>"))
    }

    @Test
    fun `parses 12v battery voltage`() {
        assertEquals(14.1, Obd2Parser.parseBatteryVoltage("14.1V\r>"))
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
