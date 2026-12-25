package org.rag.documentsummarizer.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
actual fun rememberModelPicker(onModelPicked: (path: String) -> Unit): ModelPickerLauncher {
    val scope = rememberCoroutineScope()
    // rememberUpdatedState ensures the launcher always calls the latest lambda,
    // even if onModelPicked changes between recompositions.
    val currentOnModelPicked = rememberUpdatedState(onModelPicked)

    return remember {
        ModelPickerLauncher(
            onLaunch = {
                scope.launch(Dispatchers.Main) {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Select a GGUF model file"
                        isAcceptAllFileFilterUsed = false
                        addChoosableFileFilter(
                            FileNameExtensionFilter("GGUF Model Files (*.gguf)", "gguf")
                        )
                    }

                    val result = withContext(Dispatchers.Main) {
                        chooser.showOpenDialog(null)
                    }

                    if (result == JFileChooser.APPROVE_OPTION) {
                        val path = chooser.selectedFile.absolutePath
                        println("ModelPicker: selected model → $path")
                        currentOnModelPicked.value(path)
                    }
                }
            }
        )
    }
}

actual class ModelPickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
