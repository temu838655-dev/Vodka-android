package com.vodka.android.core.feasibility

enum class CheckId { EXEC_MEMORY, ADDRESS_SPACE, RAM_REFERENCE }

enum class CheckStatus { PASS, FAIL, UNKNOWN }

/**
 * BLOCKED: at least one check failed. INCONCLUSIVE: nothing failed but something could not be measured.
 * NO_BLOCKER_FOUND: every check passed. That is NOT a promise that anything runs: it only means these
 * three hardware/OS checks found no blocker, and a real translator trial is still required.
 */
enum class GateVerdict { BLOCKED, INCONCLUSIVE, NO_BLOCKER_FOUND }

data class CheckResult(val id: CheckId, val status: CheckStatus)

data class FeasibilityAssessment(
    val checks: List<CheckResult>,
    val verdict: GateVerdict,
)

/** Research thresholds. They are NOT calibrated against real translator or game tests. */
object FeasibilityThresholds {
    const val GIB: Long = 1024L * 1024L * 1024L

    /** Expected return value of the generated ARM64 function (mov w0, #42; ret). */
    const val EXEC_EXPECTED_RETURN: Int = 42

    /** Virtual address space one process should be able to reserve for a large x86-64 guest. */
    const val ADDRESS_SPACE_MIN_GIB: Int = 32

    /**
     * Lower end of the 18-22 GiB peak resident memory that the VODKA changelog reports for a PC
     * diagnostic run. Unverified here: used only as a reference to compare physical RAM against.
     */
    const val RAM_REFERENCE_BYTES: Long = 18L * GIB
}

object FeasibilityAssessor {

    fun assess(report: FeasibilityReport): FeasibilityAssessment {
        val checks = listOf(
            CheckResult(CheckId.EXEC_MEMORY, execStatus(report.probe)),
            CheckResult(CheckId.ADDRESS_SPACE, addressSpaceStatus(report.probe)),
            CheckResult(CheckId.RAM_REFERENCE, ramStatus(report.totalRamBytes)),
        )
        val verdict = when {
            checks.any { it.status == CheckStatus.FAIL } -> GateVerdict.BLOCKED
            checks.any { it.status == CheckStatus.UNKNOWN } -> GateVerdict.INCONCLUSIVE
            else -> GateVerdict.NO_BLOCKER_FOUND
        }
        return FeasibilityAssessment(checks, verdict)
    }

    /** Physical RAM as a fraction of the PC reference. Swap and zram are not counted. */
    fun ramFractionOfReference(totalRamBytes: Long): Double =
        if (totalRamBytes <= 0L) 0.0 else totalRamBytes.toDouble() / FeasibilityThresholds.RAM_REFERENCE_BYTES.toDouble()

    internal fun execStatus(probe: FeasibilityProbe): CheckStatus {
        if (!probe.isOk || !probe.execMemory.supportedArch) return CheckStatus.UNKNOWN
        val exec = probe.execMemory
        return if (exec.executed && exec.returnValue == FeasibilityThresholds.EXEC_EXPECTED_RETURN) {
            CheckStatus.PASS
        } else {
            CheckStatus.FAIL
        }
    }

    internal fun addressSpaceStatus(probe: FeasibilityProbe): CheckStatus {
        if (!probe.isOk || probe.addressSpace.attempts.isEmpty()) return CheckStatus.UNKNOWN
        return if (probe.addressSpace.largestOkGiB >= FeasibilityThresholds.ADDRESS_SPACE_MIN_GIB) {
            CheckStatus.PASS
        } else {
            CheckStatus.FAIL
        }
    }

    internal fun ramStatus(totalRamBytes: Long): CheckStatus = when {
        totalRamBytes <= 0L -> CheckStatus.UNKNOWN
        totalRamBytes >= FeasibilityThresholds.RAM_REFERENCE_BYTES -> CheckStatus.PASS
        else -> CheckStatus.FAIL
    }
}
