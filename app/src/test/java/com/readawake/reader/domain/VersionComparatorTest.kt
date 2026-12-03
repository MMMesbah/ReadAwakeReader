package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun stripsLeadingVAndComparesNumericSegments() {
        assertEquals(0, VersionComparator.compareVersions("v1.0.0", "1.0.0"))
        assertEquals(0, VersionComparator.compareVersions("V1.2", "1.2.0"))
        assertTrue(VersionComparator.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewerVersion("v1.2.0", "1.1.9"))
        assertTrue(VersionComparator.isNewerVersion("v2.0", "1.9.9"))
        assertFalse(VersionComparator.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("v0.9.9", "1.0.0"))
    }

    @Test
    fun treatsStableReleaseAsNewerThanPreReleaseWithSameBase() {
        assertTrue(VersionComparator.isNewerVersion("v1.2.0", "1.2.0-beta.1"))
        assertFalse(VersionComparator.isNewerVersion("v1.2.0-rc.1", "1.2.0"))
        assertTrue(VersionComparator.isNewerVersion("v1.2.1-alpha.1", "1.2.0"))
    }
}
