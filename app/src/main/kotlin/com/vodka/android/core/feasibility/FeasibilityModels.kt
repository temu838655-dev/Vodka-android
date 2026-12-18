package com.vodka.android.core.feasibility

import kotlinx.serialization.Serializable

const val FEASIBILITY_NOTICE: String =
    "Ket qua do thuc te tren thiet bi nay cho cong kha thi nghien cuu. Day khong phai ket qua " +
        "thu nghiem tro choi, khong du doan FPS va khong chung minh game chay duoc."

@Serializable
data class ExecMemoryResult(
    val supportedArch: Boolean = true,
    val mmapRw: Boolean = false,
    val mmapRwErrno: Int = 0,
    val mprotectRx: Boolean = false,
    val mprotectRxErrno: Int = 0,
    val executed: Boolean = false,
    val returnValue: Int = 0,
    val rwxMapped: Boolean = false,
    val rwxErrno: Int = 0,
)

@Serializable
data class ReserveAttempt(
    val gib: Int,
    val ok: Boolean,
)

@Serializable
data class AddressSpaceResult(
    val rlimitAsBytes: Long = -1L,
    val attempts: List<ReserveAttempt> = emptyList(),
    val largestOkGiB: Int = 0,
)

@Serializable
data class MemcpyResult(
    val ok: Boolean = false,
    val bufferBytes: Long = 0L,
    val passes: Int = 0,
    val mibPerSec: Double = 0.0,
)

@Serializable
data class ScalarResult(
    val iterations: Long = 0L,
    val millis: Double = 0.0,
    val checksum: Long = 0L,
)

/** Raw result of the native feasibility probe (JSON from feasibility_probe.cpp). */
@Serializable
data class FeasibilityProbe(
    val probeVersion: Int = 0,
    val status: String = "error",
    val error: String? = null,
    val arch: String = "",
    val pageSizeBytes: Long = 0L,
    val execMemory: ExecMemoryResult = ExecMemoryResult(),
    val addressSpace: AddressSpaceResult = AddressSpaceResult(),
    val memcpy: MemcpyResult = MemcpyResult(),
    val scalar: ScalarResult = ScalarResult(),
) {
    val isOk: Boolean
        get() = status == STATUS_OK

    companion object {
        const val STATUS_OK: String = "ok"
    }
}

@Serializable
data class FeasibilityReport(
    val schemaVersion: Int = SCHEMA_VERSION,
    val generatedAtEpochMs: Long,
    val appVersion: String,
    val notice: String = FEASIBILITY_NOTICE,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val probe: FeasibilityProbe,
) {
    companion object {
        const val SCHEMA_VERSION: Int = 1
    }
}
