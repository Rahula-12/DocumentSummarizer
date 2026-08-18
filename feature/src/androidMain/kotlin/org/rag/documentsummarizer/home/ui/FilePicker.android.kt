package org.rag.documentsummarizer.home.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Resolve a content:// URI to a display-friendly absolute path string. */
private fun resolveDisplayPath(context: Context, uri: Uri): String {
    // Try to get the real display name from MediaStore / ContentProvider
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    val displayName = cursor?.use {
        val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (it.moveToFirst() && nameIndex >= 0) it.getString(nameIndex) else null
    }
    // Return the content URI string as the canonical path — apps targeting API 29+
    // cannot resolve content:// to a filesystem path without copying the file,
    // so the URI itself is the correct reference to pass to downstream processing.
    return displayName?.let { "$uri  ($it)" } ?: uri.toString()
}

@Composable
actual fun rememberFilePicker(onFilePicked: (path: String) -> Unit): FilePickerLauncher {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val path = resolveDisplayPath(context, it)
            println("FilePicker: selected file → $path")
            onFilePicked(path)
        }
    }

    return remember(launcher) {
        FilePickerLauncher(
            onLaunch = {
                launcher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "text/plain"
                    )
                )
            }
        )
    }
}

actual class FilePickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
