package com.vodka.android.core.feasibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeasibilityAssessorTest {

    private val gib = FeasibilityThresholds.GIB

    private fun okExec() = ExecMemoryResult(
        mmapRw = true,
        mprotectRx = true,
        executed = true,
        returnValue = 42,
    )

    private fun space(largest: Int) = AddressSpaceResult(
        rlimitAsBytes = -1L,
        attempts = listOf(1, 2, 4, 8, 16, 32, 64).map { ReserveAttempt(it, it <= largest) },
        largestOkGiB = largest,
    )

    private fun makeProbe(
        exec: ExecMemoryResult = okExec(),
        addressSpace: AddressSpaceResult = space(256),
        status: String = "ok",
    ) = FeasibilityProbe(
        probeVersion = 1,
        status = status,
        arch = "arm64",
        pageSizeBytes = 4096L,
        execMemory = exec,
        addressSpace = addressSpace,
    )

    private fun report(probe: FeasibilityProbe = makeProbe(), totalRam: Long = 24L * gib) = FeasibilityReport(
        generatedAtEpochMs = 1_765_000_000_000L,
        appVersion = "test",
        totalRamBytes = totalRam,
        availableRamBytes = 8L * gib,
        probe = probe,
    )

    private fun FeasibilityAssessment.status(id: CheckId): CheckStatus = checks.first { it.id == id }.status

    @Test
    fun everythingPasses_isNoBlockerFound_notAPromise() {
        val result = FeasibilityAssessor.assess(report())
        assertEquals(GateVerdict.NO_BLOCKER_FOUND, result.verdict)
        assertTrue(result.checks.all { it.status == CheckStatus.PASS })
        assertEquals(3, result.checks.size)
    }

    @Test
    fun failedModeSwitchToExecutable_blocksTheGate() {
        val exec = ExecMemoryResult(mmapRw = true, mprotectRx = false, mprotectRxErrno = 13)
        val result = FeasibilityAssessor.assess(report(makeProbe(exec = exec)))
        assertEquals(CheckStatus.FAIL, result.status(CheckId.EXEC_MEMORY))
        assertEquals(GateVerdict.BLOCKED, result.verdict)
    }

    @Test
    fun failedMapping_blocksTheGate() {
        val exec = ExecMemoryResult(mmapRw = false, mmapRwErrno = 12)
        assertEquals(
            CheckStatus.FAIL,
            FeasibilityAssessor.assess(report(makeProbe(exec = exec))).status(CheckId.EXEC_MEMORY),
        )
    }

    @Test
    fun wrongReturnValue_isAFailure() {
        val exec = okExec().copy(returnValue = 7)
        assertEquals(CheckStatus.FAIL, FeasibilityAssessor.execStatus(makeProbe(exec = exec)))
    }

    @Test
    fun unsupportedArchitecture_isUnknownNotFailed() {
        val exec = ExecMemoryResult(supportedArch = false)
        val result = FeasibilityAssessor.assess(report(makeProbe(exec = exec)))
        assertEquals(CheckStatus.UNKNOWN, result.status(CheckId.EXEC_MEMORY))
        assertEquals(GateVerdict.INCONCLUSIVE, result.verdict)
    }

    @Test
    fun probeError_makesNativeChecksUnknown() {
        val result = FeasibilityAssessor.assess(report(makeProbe(status = "error")))
        assertEquals(CheckStatus.UNKNOWN, result.status(CheckId.EXEC_MEMORY))
        assertEquals(CheckStatus.UNKNOWN, result.status(CheckId.ADDRESS_SPACE))
        assertEquals(CheckStatus.PASS, result.status(CheckId.RAM_REFERENCE))
        assertEquals(GateVerdict.INCONCLUSIVE, result.verdict)
    }

    @Test
    fun addressSpaceThreshold_isInclusive() {
        assertEquals(CheckStatus.PASS, FeasibilityAssessor.addressSpaceStatus(makeProbe(addressSpace = space(32))))
        assertEquals(CheckStatus.FAIL, FeasibilityAssessor.addressSpaceStatus(makeProbe(addressSpace = space(16))))
        assertEquals(CheckStatus.FAIL, FeasibilityAssessor.addressSpaceStatus(makeProbe(addressSpace = space(0))))
    }

    @Test
    fun addressSpaceWithoutAttempts_isUnknown() {
        val empty = AddressSpaceResult()
        assertEquals(CheckStatus.UNKNOWN, FeasibilityAssessor.addressSpaceStatus(makeProbe(addressSpace = empty)))
    }

    @Test
    fun ramBelowReference_fails() {
        assertEquals(CheckStatus.FAIL, FeasibilityAssessor.ramStatus(4L * gib))
        assertEquals(CheckStatus.FAIL, FeasibilityAssessor.ramStatus(18L * gib - 1L))
        assertEquals(CheckStatus.PASS, FeasibilityAssessor.ramStatus(18L * gib))
        assertEquals(CheckStatus.UNKNOWN, FeasibilityAssessor.ramStatus(0L))
    }

    @Test
    fun smallRamPhone_isBlockedEvenWhenTheOsChecksPass() {
        val result = FeasibilityAssessor.assess(report(totalRam = 4L * gib))
        assertEquals(CheckStatus.PASS, result.status(CheckId.EXEC_MEMORY))
        assertEquals(CheckStatus.PASS, result.status(CheckId.ADDRESS_SPACE))
        assertEquals(CheckStatus.FAIL, result.status(CheckId.RAM_REFERENCE))
        assertEquals(GateVerdict.BLOCKED, result.verdict)
    }

    @Test
    fun failBeatsUnknownInTheVerdict() {
        val result = FeasibilityAssessor.assess(report(makeProbe(status = "error"), totalRam = 4L * gib))
        assertEquals(GateVerdict.BLOCKED, result.verdict)
    }

    @Test
    fun ramFraction_isRelativeToTheReference() {
        assertEquals(0.5, FeasibilityAssessor.ramFractionOfReference(9L * gib), 1e-9)
        assertEquals(0.0, FeasibilityAssessor.ramFractionOfReference(0L), 1e-9)
        assertTrue(FeasibilityAssessor.ramFractionOfReference(4L * gib) < 0.25)
    }

    @Test
    fun isOk_followsTheStatusString() {
        assertTrue(makeProbe().isOk)
        assertFalse(makeProbe(status = "error").isOk)
    }
}
