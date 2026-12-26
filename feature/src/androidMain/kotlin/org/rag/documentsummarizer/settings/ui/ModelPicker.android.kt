package org.rag.documentsummarizer.settings.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private val copyMutex = Mutex()

private suspend fun copyModelToInternalStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        copyMutex.withLock {
            var displayName: String? = null
            var expectedSize: Long = -1L

            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) expectedSize = cursor.getLong(sizeIdx)
                }
            }

            val safeName = (displayName ?: "model_${System.currentTimeMillis()}.gguf")
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .ifBlank { "model_${System.currentTimeMillis()}.gguf" }

            val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
            val destFile = File(modelsDir, safeName)

            // Reuse existing copy if file size matches to avoid re-copying multi-GB GGUF files
            if (destFile.exists() && expectedSize > 0 && destFile.length() == expectedSize) {
                println("ModelPicker: reusing cached model → ${destFile.absolutePath}")
                return@withLock destFile.absolutePath
            }

            val tmpFile = File(modelsDir, "$safeName.${System.nanoTime()}.tmp")
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withLock null
                inputStream.use { input ->
                    tmpFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }

                if (destFile.exists()) destFile.delete()
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                }

                destFile.absolutePath
            } finally {
                if (tmpFile.exists()) tmpFile.delete()
            }
        }
    }

@Composable
actual fun rememberModelPicker(onModelPicked: (path: String) -> Unit): ModelPickerLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val path = copyModelToInternalStorage(context, it)
                if (path != null) {
                    println("ModelPicker: selected model → $path")
                    onModelPicked(path)
                } else {
                    println("ModelPicker: failed to resolve/copy model URI → $it")
                }
            }
        }
    }

    return remember(launcher) {
        ModelPickerLauncher(
            onLaunch = {
                // .gguf files have no registered MIME type; most file managers report
                // them inconsistently (octet-stream, empty, etc.), so use */* to ensure
                // the file is always selectable and the result callback fires.
                launcher.launch(arrayOf("*/*"))
            }
        )
    }
}

actual class ModelPickerLauncher(private val onLaunch: () -> Unit) {
    actual fun launch() = onLaunch()
}
