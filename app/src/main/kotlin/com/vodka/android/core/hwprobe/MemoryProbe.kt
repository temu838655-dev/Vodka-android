package com.vodka.android.core.hwprobe

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import com.vodka.android.core.model.MemoryReport
import java.io.File
import java.io.IOException

object MemoryProbe {

    fun read(context: Context): MemoryReport {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        val swapTotal = readMeminfoBytes("SwapTotal")
        val swapFree = readMeminfoBytes("SwapFree")
        return MemoryReport(
            totalBytes = info.totalMem,
            availableBytes = info.availMem,
            lowMemoryThresholdBytes = info.threshold,
            isLowMemory = info.lowMemory,
            memoryClassMb = manager.memoryClass,
            largeMemoryClassMb = manager.largeMemoryClass,
            isLowRamDevice = manager.isLowRamDevice,
            maxHeapBytes = Runtime.getRuntime().maxMemory(),
            swapTotalBytes = swapTotal,
            swapFreeBytes = swapFree,
        )
    }

    fun availableBytes(context: Context): Long {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return info.availMem
    }

    /** Free space of the app-private storage volume; null when it cannot be read. */
    fun freeInternalBytes(context: Context): Long? = try {
        StatFs(context.filesDir.absolutePath).availableBytes
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun readMeminfoBytes(key: String): Long? = try {
        File("/proc/meminfo").useLines { lines ->
            lines.firstOrNull { it.startsWith("$key:") }
                ?.substringAfter(':')
                ?.trim()
                ?.substringBefore(' ')
                ?.toLongOrNull()
                ?.times(1024L)
        }
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }
}
