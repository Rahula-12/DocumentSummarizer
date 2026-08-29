package org.rag.documentsummarizer.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
actual fun rememberModelPicker(onModelPicked: (path: String) -> Unit): ModelPickerLauncher {
    val scope = rememberCoroutineScope()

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
                        withContext(Dispatchers.Main) {
                            onModelPicked(path)
                        }
                    }
                }
            }
        )
    }
}

actual class ModelPickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
