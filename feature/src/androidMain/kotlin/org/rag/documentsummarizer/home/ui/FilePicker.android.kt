package org.rag.documentsummarizer.home.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.rag.core.db.Document
import java.util.UUID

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

/** Extract just the display name from a content:// URI. */
private fun getFileName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0) it.getString(nameIndex) else null
        } else null
    }
}

@Composable
actual fun rememberFilePicker(onFilePicked: (Document) -> Unit): FilePickerLauncher {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val path = resolveDisplayPath(context, it)
            val fileName = getFileName(context, it) ?: it.lastPathSegment ?: "unknown"
            println("FilePicker: selected file → $path")
            val fileType = when {
                fileName.lowercase().endsWith(".pdf") -> "PDF"
                fileName.lowercase().endsWith(".docx") -> "DOCX"
                fileName.lowercase().endsWith(".txt") -> "TXT"
                else -> "UNKNOWN"
            }
            val fileSize = getFileSize(context, it) ?: 0L
            
            val document = Document(
                id = UUID.randomUUID().toString(),
                name = fileName,
                path = path,
                type = fileType,
                sizeBytes = fileSize,
                pageCount = null,
                createdAt = System.currentTimeMillis()
            )
            onFilePicked(document)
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

private fun getFileSize(context: Context, uri: Uri): Long? {
    return try {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0) it.getLong(sizeIndex) else null
            } else null
        }
    } catch (e: Exception) {
        null
    }
}

actual class FilePickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
