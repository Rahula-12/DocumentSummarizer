package org.rag.documentsummarizer.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.rag.core.db.Document
import com.rag.core.extraction.platform.Context as PlatformContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
actual fun rememberFilePicker(onFilePicked: (Document, PlatformContext?) -> Unit): FilePickerLauncher {
    val scope = rememberCoroutineScope()

    return remember {
        FilePickerLauncher(
            onLaunch = {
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
                        chooser.showOpenDialog(null)
                    }

                    if (result == JFileChooser.APPROVE_OPTION) {
                        val selectedFile = chooser.selectedFile
                        val path = selectedFile.absolutePath
                        println("FilePicker: selected file → $path")
                        
                        val fileName = selectedFile.name
                        val fileType = when {
                            fileName.lowercase().endsWith(".pdf") -> "PDF"
                            fileName.lowercase().endsWith(".docx") -> "DOCX"
                            fileName.lowercase().endsWith(".txt") -> "TXT"
                            else -> "UNKNOWN"
                        }
                        val fileSize = selectedFile.length()
                        
                        val document = Document(
                            id = UUID.randomUUID().toString(),
                            name = fileName,
                            path = path,
                            type = fileType,
                            sizeBytes = fileSize,
                            pageCount = null,
                            createdAt = System.currentTimeMillis()
                        )
                        withContext(Dispatchers.Main) {
                            onFilePicked(document, null)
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
