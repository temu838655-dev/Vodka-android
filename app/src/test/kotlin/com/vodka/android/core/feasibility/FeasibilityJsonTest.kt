package com.vodka.android.core.feasibility

import com.vodka.android.core.report.ReportJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeasibilityJsonTest {

    private val nativeOutput = """
        {"probeVersion":1,"status":"ok","arch":"arm64","pageSizeBytes":4096,
         "execMemory":{"supportedArch":true,"mmapRw":true,"mmapRwErrno":0,"mprotectRx":true,"mprotectRxErrno":0,
                       "executed":true,"returnValue":42,"rwxMapped":false,"rwxErrno":13},
         "addressSpace":{"rlimitAsBytes":-1,"attempts":[{"gib":1,"ok":true},{"gib":2,"ok":true},{"gib":512,"ok":false}],
                         "largestOkGiB":2},
         "memcpy":{"ok":true,"bufferBytes":16777216,"passes":16,"mibPerSec":2345.678},
         "scalar":{"iterations":100000000,"millis":512.25,"checksum":1346531605}}
    """.trimIndent()

    @Test
    fun parsesTheNativeOutput() {
        val probe = ReportJson.parseFeasibility(nativeOutput)
        assertTrue(probe.isOk)
        assertEquals("arm64", probe.arch)
        assertEquals(4096L, probe.pageSizeBytes)
        assertTrue(probe.execMemory.executed)
        assertEquals(42, probe.execMemory.returnValue)
        assertFalse(probe.execMemory.rwxMapped)
        assertEquals(13, probe.execMemory.rwxErrno)
        assertEquals(-1L, probe.addressSpace.rlimitAsBytes)
        assertEquals(3, probe.addressSpace.attempts.size)
        assertEquals(2, probe.addressSpace.largestOkGiB)
        assertEquals(2345.678, probe.memcpy.mibPerSec, 1e-6)
        assertEquals(512.25, probe.scalar.millis, 1e-6)
    }

    @Test
    fun parsesAnErrorDocumentWithDefaults() {
        val probe = ReportJson.parseFeasibility("""{"probeVersion":1,"status":"error","error":"native exception"}""")
        assertFalse(probe.isOk)
        assertEquals("native exception", probe.error)
        assertFalse(probe.execMemory.executed)
        assertTrue(probe.addressSpace.attempts.isEmpty())
    }

    @Test
    fun okProbeHasNoError() {
        assertNull(ReportJson.parseFeasibility(nativeOutput).error)
    }

    @Test
    fun ignoresUnknownKeysFromANewerProbe() {
        val text = nativeOutput.replaceFirst("{", "{\"futureField\":1,")
        assertTrue(ReportJson.parseFeasibility(text).isOk)
    }

    @Test
    fun reportRoundTrips() {
        val report = FeasibilityReport(
            generatedAtEpochMs = 1_765_000_000_000L,
            appVersion = "0.1.0-research",
            totalRamBytes = 4_000_000_000L,
            availableRamBytes = 900_000_000L,
            probe = ReportJson.parseFeasibility(nativeOutput),
        )
        val decoded = ReportJson.decodeFeasibility(ReportJson.encodeFeasibility(report))
        assertEquals(report, decoded)
    }

    @Test
    fun encodedReportCarriesTheHonestyNotice() {
        val report = FeasibilityReport(
            generatedAtEpochMs = 0L,
            appVersion = "x",
            totalRamBytes = 1L,
            availableRamBytes = 1L,
            probe = FeasibilityProbe(),
        )
        val text = ReportJson.encodeFeasibility(report)
        assertTrue(text.contains("\"notice\""))
        assertTrue(text.contains("\"schemaVersion\": 1"))
    }

    @Test
    fun fileNameHasAStableShape() {
        assertTrue(
            Regex("""vodka-android-feasibility-\d{8}-\d{6}\.json""").matches(ReportJson.feasibilityFileName(0L)),
        )
    }
}
