package com.vodka.android.core.hwprobe

/** JNI bridge to libvodka_probe.so (app/src/main/cpp/vulkan_probe.cpp). */
object NativeVulkan {
    val isLoaded: Boolean = try {
        System.loadLibrary("vodka_probe")
        true
    } catch (e: UnsatisfiedLinkError) {
        false
    }

    @JvmStatic
    external fun probe(): String
}
