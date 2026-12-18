package com.vodka.android.core.feasibility

/** JNI bridge to libvodka_probe.so (app/src/main/cpp/feasibility_probe.cpp). */
object NativeFeasibility {
    val isLoaded: Boolean = try {
        System.loadLibrary("vodka_probe")
        true
    } catch (e: UnsatisfiedLinkError) {
        false
    }

    @JvmStatic
    external fun runChecks(): String
}
