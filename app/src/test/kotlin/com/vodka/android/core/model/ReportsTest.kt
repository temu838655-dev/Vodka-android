package com.vodka.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportsTest {

    @Test
    fun cpuReport_maxFrequencyIsTheHighestCore() {
        val cpu = fixtureCpu().copy(
            cores = listOf(
                CpuCore(0, maxFreqKHz = 1_800_000L),
                CpuCore(1, maxFreqKHz = 3_200_000L),
                CpuCore(2, maxFreqKHz = null),
            ),
        )
        assertEquals(3_200_000L, cpu.maxFreqKHz)
    }

    @Test
    fun cpuReport_maxFrequencyIsNullWhenHidden() {
        val cpu = fixtureCpu().copy(cores = listOf(CpuCore(0), CpuCore(1)))
        assertNull(cpu.maxFreqKHz)
    }

    @Test
    fun cpuReport_hasFeatureIgnoresCase() {
        val cpu = fixtureCpu(features = listOf("asimd", "AES"))
        assertTrue(cpu.hasFeature("ASIMD"))
        assertTrue(cpu.hasFeature("aes"))
        assertFalse(cpu.hasFeature("sve"))
    }

    @Test
    fun memoryReport_usedFractionIsClamped() {
        assertEquals(0.5f, fixtureMemory(totalBytes = 10L * GIB, availableBytes = 5L * GIB).usedFraction, 0.0001f)
        assertEquals(0f, fixtureMemory(totalBytes = 10L * GIB, availableBytes = 12L * GIB).usedFraction, 0.0001f)
        assertEquals(0L, fixtureMemory(totalBytes = 10L * GIB, availableBytes = 12L * GIB).usedBytes)
        assertEquals(0f, fixtureMemory(totalBytes = 0L, availableBytes = 0L).usedFraction, 0.0001f)
    }

    @Test
    fun vulkanDevice_largestDeviceLocalHeapIgnoresHostHeaps() {
        val device = fixtureDevice(
            heaps = listOf(
                VulkanHeap(9L * GIB, deviceLocal = false),
                VulkanHeap(2L * GIB, deviceLocal = true),
                VulkanHeap(5L * GIB, deviceLocal = true),
            ),
        )
        assertEquals(5L * GIB, device.largestDeviceLocalHeapBytes)
    }

    @Test
    fun vulkanDevice_withoutHeapsHasNoLargestHeap() {
        assertNull(fixtureDevice(heaps = emptyList()).largestDeviceLocalHeapBytes)
    }

    @Test
    fun vulkanReport_primaryDeviceIsTheFirst() {
        val report = VulkanReport(devices = listOf(fixtureDevice(name = "A"), fixtureDevice(name = "B")))
        assertEquals("A", report.primaryDevice?.name)
        assertNull(VulkanReport().primaryDevice)
    }

    @Test
    fun thermalStatus_severityFlags() {
        assertFalse(ThermalStatus.NONE.isSevereOrWorse)
        assertFalse(ThermalStatus.MODERATE.isSevereOrWorse)
        assertFalse(ThermalStatus.UNKNOWN.isSevereOrWorse)
        assertTrue(ThermalStatus.SEVERE.isSevereOrWorse)
        assertTrue(ThermalStatus.CRITICAL.isSevereOrWorse)
        assertTrue(ThermalStatus.EMERGENCY.isSevereOrWorse)
        assertTrue(ThermalStatus.SHUTDOWN.isSevereOrWorse)
    }
}
