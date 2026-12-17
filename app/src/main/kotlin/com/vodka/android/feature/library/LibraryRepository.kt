package com.vodka.android.feature.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.vodka.android.core.report.AppLog

data class LibraryFolder(
    val uri: String,
    val name: String,
    val entryCount: Int?,
    val accessible: Boolean,
)

/**
 * Remembers folders the user picked through the system folder picker (read-only access).
 * The app never copies, scans for known titles, or distributes the content of these folders.
 */
class LibraryRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun savedUris(): List<String> = prefs.getStringSet(KEY_FOLDERS, null)?.toList().orEmpty().sorted()

    fun add(uri: Uri) {
        try {
            appContext.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: SecurityException) {
            AppLog.w(TAG, "Không giữ được quyền đọc thư mục: ${e.message}")
        }
        val updated = (prefs.getStringSet(KEY_FOLDERS, null)?.toSet() ?: emptySet()) + uri.toString()
        prefs.edit().putStringSet(KEY_FOLDERS, updated).apply()
        AppLog.i(TAG, "Đã thêm một thư mục vào thư viện")
    }

    fun remove(uriString: String) {
        try {
            appContext.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (e: SecurityException) {
            AppLog.w(TAG, "Không thả được quyền đọc thư mục: ${e.message}")
        }
        val updated = (prefs.getStringSet(KEY_FOLDERS, null)?.toSet() ?: emptySet()) - uriString
        prefs.edit().putStringSet(KEY_FOLDERS, updated).apply()
        AppLog.i(TAG, "Đã gỡ một thư mục khỏi thư viện")
    }

    fun describe(uriString: String): LibraryFolder {
        val uri = Uri.parse(uriString)
        val fallbackName = uri.lastPathSegment ?: uriString
        val document = try {
            DocumentFile.fromTreeUri(appContext, uri)
        } catch (e: IllegalArgumentException) {
            null
        }
        if (document == null || !document.exists() || !document.canRead()) {
            return LibraryFolder(uriString, fallbackName, entryCount = null, accessible = false)
        }
        val count = try {
            document.listFiles().size
        } catch (e: SecurityException) {
            null
        }
        return LibraryFolder(uriString, document.name ?: fallbackName, entryCount = count, accessible = true)
    }

    private companion object {
        const val TAG = "Library"
        const val PREFS_NAME = "vodka_library"
        const val KEY_FOLDERS = "folders"
    }
}
