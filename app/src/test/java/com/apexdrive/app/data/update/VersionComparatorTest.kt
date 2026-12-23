package com.apexdrive.app.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun `detects newer patch, minor, and major versions`() {
        assertTrue(VersionComparator.isNewer("v1.0.2", "1.0.1"))
        assertTrue(VersionComparator.isNewer("v1.0.10", "1.0.2"))
        assertTrue(VersionComparator.isNewer("1.1.0", "1.0.9"))
        assertTrue(VersionComparator.isNewer("v2.0.0", "1.9.9"))
    }

    @Test
    fun `returns false for identical or older versions`() {
        assertFalse(VersionComparator.isNewer("v1.0.1", "1.0.1"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.1"))
        assertFalse(VersionComparator.isNewer("v0.9.9", "1.0.0"))
    }
}
