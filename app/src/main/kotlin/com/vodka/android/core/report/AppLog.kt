package com.vodka.android.core.report

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

data class LogEntry(
    val timeMs: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
)

/** In-memory log for the current app session (max 500 lines). Nothing is written to disk or sent anywhere. */
object AppLog {
    private const val MAX_ENTRIES = 500

    private val mutableEntries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = mutableEntries.asStateFlow()

    fun d(tag: String, message: String) = add(LogLevel.DEBUG, tag, message)

    fun i(tag: String, message: String) = add(LogLevel.INFO, tag, message)

    fun w(tag: String, message: String) = add(LogLevel.WARN, tag, message)

    fun e(tag: String, message: String) = add(LogLevel.ERROR, tag, message)

    fun clear() {
        mutableEntries.value = emptyList()
    }

    fun asText(): String {
        val format = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return mutableEntries.value.joinToString(separator = "\n") { entry ->
            "${format.format(Date(entry.timeMs))} ${entry.level.name.first()}/${entry.tag}: ${entry.message}"
        }
    }

    private fun add(level: LogLevel, tag: String, message: String) {
        val priority = when (level) {
            LogLevel.DEBUG -> Log.DEBUG
            LogLevel.INFO -> Log.INFO
            LogLevel.WARN -> Log.WARN
            LogLevel.ERROR -> Log.ERROR
        }
        Log.println(priority, tag, message)
        val entry = LogEntry(System.currentTimeMillis(), level, tag, message)
        mutableEntries.update { (it + entry).takeLast(MAX_ENTRIES) }
    }
}
