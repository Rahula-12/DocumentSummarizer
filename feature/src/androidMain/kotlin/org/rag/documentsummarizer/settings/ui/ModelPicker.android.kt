package org.rag.documentsummarizer.settings.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private fun resolveModelPath(context: Context, uri: Uri): String {
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    val displayName = cursor?.use {
        val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (it.moveToFirst() && nameIndex >= 0) it.getString(nameIndex) else null
    }
    return displayName?.let { "$uri  ($it)" } ?: uri.toString()
}

@Composable
actual fun rememberModelPicker(onModelPicked: (path: String) -> Unit): ModelPickerLauncher {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val path = resolveModelPath(context, it)
            println("ModelPicker: selected model → $path")
            onModelPicked(path)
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
