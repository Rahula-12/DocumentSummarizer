package org.rag.documentsummarizer.home.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.rag.core.db.Document
import com.rag.core.extraction.platform.Context as PlatformContext
import java.util.UUID

/** Extract just the display name from a content:// URI. */
private fun getFileName(context: Context, uri: Uri): String? {
    val cursor = context.contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
    ) ?: return null
    return try {
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
        } else null
    } finally {
        cursor.close()
    }
}

@Composable
actual fun rememberFilePicker(onFilePicked: (Document, PlatformContext?) -> Unit): FilePickerLauncher {
    val currentContext by rememberUpdatedState(LocalContext.current)
    val currentOnFilePicked by rememberUpdatedState(onFilePicked)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val ctx = currentContext
            val fileName = getFileName(ctx, it) ?: it.lastPathSegment ?: "unknown"
            println("FilePicker: selected file → $it")
            val fileType = when {
                fileName.lowercase().endsWith(".pdf") -> "PDF"
                fileName.lowercase().endsWith(".docx") -> "DOCX"
                fileName.lowercase().endsWith(".txt") -> "TXT"
                else -> "UNKNOWN"
            }
            val fileSize = getFileSize(ctx, it) ?: 0L

            val document = Document(
                id = UUID.randomUUID().toString(),
                name = fileName,
                path = it.toString(),  // content:// URI — needs Context to open
                type = fileType,
                sizeBytes = fileSize,
                pageCount = null,
                createdAt = System.currentTimeMillis()
            )
            currentOnFilePicked(document, PlatformContext.wrap(ctx))
        }
    }

    return remember {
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
    val cursor = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
    } catch (e: Exception) {
        return null
    } ?: return null
    return try {
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (idx >= 0) cursor.getLong(idx) else null
        } else null
    } finally {
        cursor.close()
    }
}

actual class FilePickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
