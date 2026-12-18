package com.vodka.android.core.model

object VulkanVersion {
    fun major(packed: Long): Int = ((packed ushr 22) and 0x7FL).toInt()

    fun minor(packed: Long): Int = ((packed ushr 12) and 0x3FFL).toInt()

    fun patch(packed: Long): Int = (packed and 0xFFFL).toInt()

    fun format(packed: Long): String = "${major(packed)}.${minor(packed)}.${patch(packed)}"

    fun atLeast(packed: Long, wantMajor: Int, wantMinor: Int): Boolean {
        val m = major(packed)
        return m > wantMajor || (m == wantMajor && minor(packed) >= wantMinor)
    }

    fun pack(major: Int, minor: Int, patch: Int = 0): Long =
        (major.toLong() shl 22) or (minor.toLong() shl 12) or patch.toLong()
}

object VendorNames {
    fun lookup(vendorId: Long): String? = when (vendorId) {
        0x13B5L -> "ARM"
        0x5143L -> "Qualcomm"
        0x10DEL -> "NVIDIA"
        0x1002L -> "AMD"
        0x8086L -> "Intel"
        0x1010L -> "Imagination Technologies"
        0x1AE0L -> "Google"
        0x10005L -> "Mesa"
        else -> null
    }
}

object CpuNames {
    private const val IMPLEMENTER_ARM = 0x41

    /** ARM in-order cores: Cortex-A53, A35, A55, A510, A520. Unknown parts return false. */
    private val IN_ORDER_PARTS = setOf(0xd03, 0xd04, 0xd05, 0xd46, 0xd80)

    fun isInOrder(implementer: Int?, part: Int?): Boolean =
        implementer == IMPLEMENTER_ARM && part != null && part in IN_ORDER_PARTS

    /** Only ARM Ltd. part numbers that are well documented; anything else returns null. */
    fun lookup(implementer: Int?, part: Int?): String? {
        if (implementer != IMPLEMENTER_ARM || part == null) return null
        return when (part) {
            0xd03 -> "Cortex-A53"
            0xd04 -> "Cortex-A35"
            0xd05 -> "Cortex-A55"
            0xd07 -> "Cortex-A57"
            0xd08 -> "Cortex-A72"
            0xd09 -> "Cortex-A73"
            0xd0a -> "Cortex-A75"
            0xd0b -> "Cortex-A76"
            0xd0d -> "Cortex-A77"
            0xd41 -> "Cortex-A78"
            0xd44 -> "Cortex-X1"
            0xd46 -> "Cortex-A510"
            0xd47 -> "Cortex-A710"
            0xd48 -> "Cortex-X2"
            0xd4d -> "Cortex-A715"
            0xd4e -> "Cortex-X3"
            0xd80 -> "Cortex-A520"
            0xd81 -> "Cortex-A720"
            0xd82 -> "Cortex-X4"
            else -> null
        }
    }
}
