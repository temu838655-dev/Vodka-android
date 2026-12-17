package com.vodka.android.core.report

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.IOException

object ReportIo {

    fun write(context: Context, uri: Uri, text: String) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Cannot open output stream for $uri")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    fun share(context: Context, chooserTitle: String, subject: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }
}
