package org.rag.documentsummarizer.home.ui

import androidx.compose.runtime.Composable
import com.rag.core.db.Document

/**
 * Returns a [FilePickerLauncher] that, when [FilePickerLauncher.launch] is called, opens the
 * platform-native file chooser filtered to document types (PDF, DOCX, TXT).
 *
 * [onFilePicked] is invoked on the main thread with a [Document] once the user
 * confirms a selection, or not called at all if the user cancels.
 */
@Composable
expect fun rememberFilePicker(onFilePicked: (document: Document) -> Unit): FilePickerLauncher

/** Platform-agnostic handle returned by [rememberFilePicker]. */
expect class FilePickerLauncher {
    fun launch()
}
