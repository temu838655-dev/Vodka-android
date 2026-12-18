package com.vodka.android.core.nav

enum class Route(val path: String) {
    Dashboard("dashboard"),
    Device("device"),
    Gpu("gpu"),
    Vulkan("vulkan"),
    CpuTranslator("cpu_translator"),
    Runtime("runtime"),
    Compat("compat"),
    Feasibility("feasibility"),
    Library("library"),
    Perf("perf"),
    Logs("logs"),
    Settings("settings"),
    ;

    companion object {
        /** Routes shown in the bottom bar. Every other route is a detail screen with a back arrow. */
        val tabs: List<Route> = listOf(Dashboard, Device, Compat, Library, Settings)
    }
}
