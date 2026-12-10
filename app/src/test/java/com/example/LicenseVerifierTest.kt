package com.example

import com.example.license.LicenseTier
import com.example.license.LicenseVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseVerifierTest {
    @Test
    fun normalizeShortKey_acceptsValidForms() {
        assertEquals("MZX-AB12-CD34", LicenseVerifier.normalizeShortKey("mzx-ab12-cd34"))
        assertEquals("MZX-AB12-CD34", LicenseVerifier.normalizeShortKey("  mzx ab12 cd34 "))
        assertTrue(LicenseVerifier.isShortKey("MZX-GB4V-Z2M7"))
    }

    @Test
    fun normalizeShortKey_rejectsInvalidForms() {
        assertNull(LicenseVerifier.normalizeShortKey(""))
        assertNull(LicenseVerifier.normalizeShortKey("MZX-123"))
        assertNull(LicenseVerifier.normalizeShortKey("MZX1-AAAAAA-BBBBBB"))
        assertFalse(LicenseVerifier.isShortKey("hello"))
    }

    @Test
    fun tierHierarchy_allowsExpectedFeatures() {
        assertTrue(LicenseTier.PRO.allows(LicenseTier.STANDARD))
        assertTrue(LicenseTier.PRO.allows(LicenseTier.FREE))
        assertTrue(LicenseTier.STANDARD.allows(LicenseTier.FREE))
        assertFalse(LicenseTier.FREE.allows(LicenseTier.STANDARD))
        assertFalse(LicenseTier.STANDARD.allows(LicenseTier.PRO))
    }
}
