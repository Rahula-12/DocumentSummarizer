package org.rag.documentsummarizer.home.ui

import androidx.compose.runtime.Composable

/**
 * Returns a [FilePickerLauncher] that, when [FilePickerLauncher.launch] is called, opens the
 * platform-native file chooser filtered to document types (PDF, DOCX, TXT).
 *
 * [onFilePicked] is invoked on the main thread with the absolute file path once the user
 * confirms a selection, or not called at all if the user cancels.
 */
@Composable
expect fun rememberFilePicker(onFilePicked: (path: String) -> Unit): FilePickerLauncher

/** Platform-agnostic handle returned by [rememberFilePicker]. */
expect class FilePickerLauncher {
    fun launch()
}
