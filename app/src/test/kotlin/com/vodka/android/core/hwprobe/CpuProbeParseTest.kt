package com.vodka.android.core.hwprobe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuProbeParseTest {

    private val sample = """
        processor	: 0
        BogoMIPS	: 38.40
        Features	: fp asimd evtstrm aes pmull sha1 sha2 crc32 atomics fphp asimdhp cpuid asimdrdm lrcpc dcpop asimddp
        CPU implementer	: 0x41
        CPU architecture: 8
        CPU variant	: 0x0
        CPU part	: 0xd05
        CPU revision	: 0

        processor	: 1
        BogoMIPS	: 38.40
        Features	: fp asimd evtstrm aes pmull sha1 sha2 crc32 atomics fphp asimdhp cpuid asimdrdm lrcpc dcpop asimddp
        CPU implementer	: 0x41
        CPU architecture: 8
        CPU variant	: 0x1
        CPU part	: 0xd82
        CPU revision	: 0

        Hardware	: Test Platform
    """.trimIndent()

    @Test
    fun parsesEachProcessorBlock() {
        val cores = CpuProbe.parseCpuInfo(sample)
        assertEquals(2, cores.size)
        assertEquals(0, cores[0].index)
        assertEquals(1, cores[1].index)
    }

    @Test
    fun parsesImplementerAndPartAsHex() {
        val cores = CpuProbe.parseCpuInfo(sample)
        assertEquals(0x41, cores[0].implementer)
        assertEquals(0xd05, cores[0].part)
        assertEquals(0xd82, cores[1].part)
    }

    @Test
    fun parsesFeatureList() {
        val core = CpuProbe.parseCpuInfo(sample).first()
        assertTrue(core.features.contains("asimd"))
        assertTrue(core.features.contains("asimddp"))
        assertEquals("fp", core.features.first())
    }

    @Test
    fun emptyInputGivesNoCores() {
        assertTrue(CpuProbe.parseCpuInfo("").isEmpty())
        assertTrue(CpuProbe.parseCpuInfo("\n\n").isEmpty())
    }

    @Test
    fun blocksWithoutAProcessorLineAreDropped() {
        val cores = CpuProbe.parseCpuInfo("Hardware\t: Test Platform\nRevision\t: 0000\n")
        assertTrue(cores.isEmpty())
    }

    @Test
    fun missingFieldsStayNull() {
        val core = CpuProbe.parseCpuInfo("processor\t: 3\nBogoMIPS\t: 1.0\n").single()
        assertEquals(3, core.index)
        assertNull(core.implementer)
        assertNull(core.part)
        assertTrue(core.features.isEmpty())
    }

    @Test
    fun consecutiveProcessorLinesWithoutBlankSeparatorStillSplit() {
        val text = "processor : 0\nCPU part : 0xd03\nprocessor : 1\nCPU part : 0xd04\n"
        val cores = CpuProbe.parseCpuInfo(text)
        assertEquals(2, cores.size)
        assertEquals(0xd03, cores[0].part)
        assertEquals(0xd04, cores[1].part)
    }

    @Test
    fun invalidHexIsIgnoredInsteadOfCrashing() {
        val core = CpuProbe.parseCpuInfo("processor : 0\nCPU part : zzz\n").single()
        assertNull(core.part)
    }

    @Test
    fun keysAreMatchedCaseInsensitively() {
        val core = CpuProbe.parseCpuInfo("PROCESSOR : 0\nfeatures : fp asimd\ncpu part : 0xd05\n").single()
        assertEquals(0xd05, core.part)
        assertEquals(listOf("fp", "asimd"), core.features)
    }
}
