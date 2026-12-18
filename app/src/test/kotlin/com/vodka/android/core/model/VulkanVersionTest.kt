package com.vodka.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VulkanVersionTest {

    @Test
    fun pack_andUnpack_roundTrip() {
        val packed = VulkanVersion.pack(1, 3, 296)
        assertEquals(1, VulkanVersion.major(packed))
        assertEquals(3, VulkanVersion.minor(packed))
        assertEquals(296, VulkanVersion.patch(packed))
        assertEquals("1.3.296", VulkanVersion.format(packed))
    }

    @Test
    fun knownVulkanConstants_decodeCorrectly() {
        val api10 = 0x00400000L
        val api11 = 0x00401000L
        val api13 = 0x00403000L
        assertEquals("1.0.0", VulkanVersion.format(api10))
        assertEquals("1.1.0", VulkanVersion.format(api11))
        assertEquals("1.3.0", VulkanVersion.format(api13))
    }

    @Test
    fun atLeast_comparesMajorThenMinor() {
        val v12 = VulkanVersion.pack(1, 2, 0)
        assertTrue(VulkanVersion.atLeast(v12, 1, 1))
        assertTrue(VulkanVersion.atLeast(v12, 1, 2))
        assertFalse(VulkanVersion.atLeast(v12, 1, 3))
        assertFalse(VulkanVersion.atLeast(v12, 2, 0))
        assertTrue(VulkanVersion.atLeast(VulkanVersion.pack(2, 0, 0), 1, 3))
    }

    @Test
    fun atLeast_ignoresPatch() {
        assertTrue(VulkanVersion.atLeast(VulkanVersion.pack(1, 1, 0), 1, 1))
        assertTrue(VulkanVersion.atLeast(VulkanVersion.pack(1, 1, 999), 1, 1))
    }

    @Test
    fun vendorNames_knownAndUnknown() {
        assertEquals("ARM", VendorNames.lookup(0x13B5L))
        assertEquals("Qualcomm", VendorNames.lookup(0x5143L))
        assertNull(VendorNames.lookup(0xDEADL))
    }

    @Test
    fun cpuNames_onlyForDocumentedArmParts() {
        assertEquals("Cortex-A55", CpuNames.lookup(0x41, 0xd05))
        assertEquals("Cortex-X4", CpuNames.lookup(0x41, 0xd82))
        assertNull(CpuNames.lookup(0x51, 0xd05))
        assertNull(CpuNames.lookup(0x41, 0xfff))
        assertNull(CpuNames.lookup(null, 0xd05))
        assertNull(CpuNames.lookup(0x41, null))
    }

    @Test
    fun cpuNames_inOrderOnlyForKnownLittleCores() {
        assertTrue(CpuNames.isInOrder(0x41, 0xd03))
        assertTrue(CpuNames.isInOrder(0x41, 0xd05))
        assertFalse(CpuNames.isInOrder(0x41, 0xd0b))
        assertFalse(CpuNames.isInOrder(0x51, 0xd03))
        assertFalse(CpuNames.isInOrder(null, null))
    }
}
