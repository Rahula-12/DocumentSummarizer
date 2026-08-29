package org.rag.documentsummarizer.settings.ui

import androidx.compose.runtime.Composable

/**
 * Returns a [ModelPickerLauncher] that, when [ModelPickerLauncher.launch] is called, opens the
 * platform-native file chooser filtered to .gguf model files.
 *
 * [onModelPicked] is invoked on the main thread with the absolute file path once the user
 * confirms a selection, or not called at all if the user cancels.
 */
@Composable
expect fun rememberModelPicker(onModelPicked: (path: String) -> Unit): ModelPickerLauncher

/** Platform-agnostic handle returned by [rememberModelPicker]. */
expect class ModelPickerLauncher {
    fun launch()
}
