package com.vodka.android.core.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.vodka.android.R
import com.vodka.android.core.model.DeviceTier
import com.vodka.android.core.model.Factor
import com.vodka.android.core.model.FactorLevel
import com.vodka.android.core.model.RequirementId
import com.vodka.android.core.model.ThermalStatus
import com.vodka.android.core.model.VerificationState
import com.vodka.android.core.model.VulkanProbeStatus
import com.vodka.android.core.theme.VodkaColors

@StringRes
fun DeviceTier.labelRes(): Int = when (this) {
    DeviceTier.LOW_END -> R.string.tier_low_end
    DeviceTier.MID_RANGE -> R.string.tier_mid_range
    DeviceTier.HIGH_END -> R.string.tier_high_end
    DeviceTier.UNDETERMINED -> R.string.tier_undetermined
}

fun DeviceTier.color(): Color = when (this) {
    DeviceTier.LOW_END -> VodkaColors.Warn
    DeviceTier.MID_RANGE -> VodkaColors.Accent
    DeviceTier.HIGH_END -> VodkaColors.Ok
    DeviceTier.UNDETERMINED -> VodkaColors.Neutral
}

@StringRes
fun VerificationState.labelRes(): Int = when (this) {
    VerificationState.UNVERIFIED -> R.string.verif_unverified
    VerificationState.MEETS_APP_REQUIREMENTS -> R.string.verif_meets_app
    VerificationState.EXPERIMENTAL_RUNTIME_CAPABLE -> R.string.verif_experimental
    VerificationState.PASSED_GAME_TESTS -> R.string.verif_passed_tests
}

@StringRes
fun VerificationState.descriptionRes(): Int = when (this) {
    VerificationState.UNVERIFIED -> R.string.verif_unverified_desc
    VerificationState.MEETS_APP_REQUIREMENTS -> R.string.verif_meets_app_desc
    VerificationState.EXPERIMENTAL_RUNTIME_CAPABLE -> R.string.verif_experimental_desc
    VerificationState.PASSED_GAME_TESTS -> R.string.verif_passed_tests_desc
}

fun VerificationState.color(): Color = when (this) {
    VerificationState.UNVERIFIED -> VodkaColors.Neutral
    VerificationState.MEETS_APP_REQUIREMENTS -> VodkaColors.Ok
    VerificationState.EXPERIMENTAL_RUNTIME_CAPABLE -> VodkaColors.Accent
    VerificationState.PASSED_GAME_TESTS -> VodkaColors.Violet
}

@StringRes
fun Factor.labelRes(): Int = when (this) {
    Factor.CPU -> R.string.factor_cpu
    Factor.GPU -> R.string.factor_gpu
    Factor.RAM -> R.string.factor_ram
    Factor.VULKAN -> R.string.factor_vulkan
    Factor.DRIVER_STABILITY -> R.string.factor_driver_stability
    Factor.MEMORY_BUDGET -> R.string.factor_memory_budget
    Factor.THERMAL -> R.string.factor_thermal
    Factor.SUSTAINED_PERFORMANCE -> R.string.factor_sustained
}

@StringRes
fun FactorLevel.labelRes(): Int = when (this) {
    FactorLevel.LOW -> R.string.level_low
    FactorLevel.MID -> R.string.level_mid
    FactorLevel.HIGH -> R.string.level_high
    FactorLevel.UNMEASURED -> R.string.level_unmeasured
}

fun FactorLevel.color(): Color = when (this) {
    FactorLevel.LOW -> VodkaColors.Warn
    FactorLevel.MID -> VodkaColors.Accent
    FactorLevel.HIGH -> VodkaColors.Ok
    FactorLevel.UNMEASURED -> VodkaColors.Neutral
}

@StringRes
fun RequirementId.labelRes(): Int = when (this) {
    RequirementId.ARM64_ABI -> R.string.req_arm64
    RequirementId.VULKAN_AVAILABLE -> R.string.req_vulkan_available
    RequirementId.VULKAN_1_1 -> R.string.req_vulkan_11
    RequirementId.HARDWARE_GPU -> R.string.req_hardware_gpu
    RequirementId.RAM_MINIMUM -> R.string.req_ram_min
}

@StringRes
fun ThermalStatus.labelRes(): Int = when (this) {
    ThermalStatus.NONE -> R.string.thermal_none
    ThermalStatus.LIGHT -> R.string.thermal_light
    ThermalStatus.MODERATE -> R.string.thermal_moderate
    ThermalStatus.SEVERE -> R.string.thermal_severe
    ThermalStatus.CRITICAL -> R.string.thermal_critical
    ThermalStatus.EMERGENCY -> R.string.thermal_emergency
    ThermalStatus.SHUTDOWN -> R.string.thermal_shutdown
    ThermalStatus.UNKNOWN -> R.string.thermal_unknown
}

fun ThermalStatus.color(): Color = when (this) {
    ThermalStatus.NONE, ThermalStatus.LIGHT -> VodkaColors.Ok
    ThermalStatus.MODERATE -> VodkaColors.Warn
    ThermalStatus.SEVERE, ThermalStatus.CRITICAL, ThermalStatus.EMERGENCY, ThermalStatus.SHUTDOWN -> VodkaColors.Error
    ThermalStatus.UNKNOWN -> VodkaColors.Neutral
}

@StringRes
fun VulkanProbeStatus.labelRes(): Int = when (this) {
    VulkanProbeStatus.OK -> R.string.probe_ok
    VulkanProbeStatus.UNAVAILABLE -> R.string.probe_unavailable
    VulkanProbeStatus.ERROR -> R.string.probe_error
    VulkanProbeStatus.SKIPPED_PREVIOUS_CRASH -> R.string.probe_skipped
}

fun VulkanProbeStatus.color(): Color = when (this) {
    VulkanProbeStatus.OK -> VodkaColors.Ok
    VulkanProbeStatus.UNAVAILABLE -> VodkaColors.Warn
    VulkanProbeStatus.ERROR -> VodkaColors.Error
    VulkanProbeStatus.SKIPPED_PREVIOUS_CRASH -> VodkaColors.Warn
}

@StringRes
fun vulkanDeviceTypeRes(deviceType: Int): Int = when (deviceType) {
    1 -> R.string.vk_type_integrated
    2 -> R.string.vk_type_discrete
    3 -> R.string.vk_type_virtual
    4 -> R.string.vk_type_cpu
    else -> R.string.vk_type_other
}
