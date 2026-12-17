package com.vodka.android.core.hwprobe

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import com.vodka.android.core.model.GpuReport
import com.vodka.android.core.model.VulkanVersion

class GpuProbe(private val context: Context) {
    private val vulkanProbe = VulkanProbe(context)

    val previousProbeCrashed: Boolean
        get() = vulkanProbe.previousProbeCrashed

    fun clearCrashFlag() = vulkanProbe.clearCrashFlag()

    fun read(ignoreCrashFlag: Boolean): GpuReport {
        val outcome = vulkanProbe.run(ignoreCrashFlag)
        val pm = context.packageManager
        return GpuReport(
            glEsVersion = readGlEsVersion(),
            systemVulkanVersion = systemVulkanVersion(pm),
            systemVulkanLevel = systemVulkanLevel(pm),
            systemVulkanCompute = pm.hasSystemFeature(FEATURE_VULKAN_COMPUTE),
            probeStatus = outcome.status,
            probeError = outcome.error,
            vulkan = outcome.report,
        )
    }

    private fun readGlEsVersion(): String? = try {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        manager.deviceConfigurationInfo.glEsVersion
    } catch (e: RuntimeException) {
        null
    }

    private fun systemVulkanVersion(pm: PackageManager): Long? {
        val candidates = listOf(
            VulkanVersion.pack(1, 3),
            VulkanVersion.pack(1, 2),
            VulkanVersion.pack(1, 1),
            VulkanVersion.pack(1, 0),
        )
        return candidates.firstOrNull { pm.hasSystemFeature(FEATURE_VULKAN_VERSION, it.toInt()) }
    }

    private fun systemVulkanLevel(pm: PackageManager): Int? = when {
        pm.hasSystemFeature(FEATURE_VULKAN_LEVEL, 1) -> 1
        pm.hasSystemFeature(FEATURE_VULKAN_LEVEL, 0) -> 0
        else -> null
    }

    private companion object {
        const val FEATURE_VULKAN_VERSION = "android.hardware.vulkan.version"
        const val FEATURE_VULKAN_LEVEL = "android.hardware.vulkan.level"
        const val FEATURE_VULKAN_COMPUTE = "android.hardware.vulkan.compute"
    }
}
