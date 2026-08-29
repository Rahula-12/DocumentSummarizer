package org.rag.documentsummarizer.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
actual fun rememberFilePicker(onFilePicked: (path: String) -> Unit): FilePickerLauncher {
    val scope = rememberCoroutineScope()

    return remember {
        FilePickerLauncher(
            onLaunch = {
                // Swing must be invoked on the EDT; coroutine bridges that for us.
                scope.launch(Dispatchers.Main) {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Open a document"
                        isAcceptAllFileFilterUsed = false
                        addChoosableFileFilter(
                            FileNameExtensionFilter(
                                "Documents (PDF, DOCX, TXT)",
                                "pdf", "docx", "txt"
                            )
                        )
                    }

                    val result = withContext(Dispatchers.Main) {
                        // showOpenDialog blocks until the user dismisses the dialog.
                        chooser.showOpenDialog(null)
                    }

                    if (result == JFileChooser.APPROVE_OPTION) {
                        val path: String = chooser.selectedFile.absolutePath
                        println("FilePicker: selected file → $path")
                        withContext(Dispatchers.Main) {
                            onFilePicked(path)
                        }
                    }
                }
            }
        )
    }
}

actual class FilePickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
