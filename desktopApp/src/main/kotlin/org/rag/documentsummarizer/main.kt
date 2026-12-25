package org.rag.documentsummarizer

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.di.ServiceLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun main() {
    // Force CPU-only mode for llama.cpp BEFORE any native library loads.
    // GGML_NO_METAL=1 is the variable llama.cpp native code actually checks.
    System.setProperty("GGML_NO_METAL", "1")
    System.setProperty("LLAMA_NO_METAL", "1")

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "DocumentSummarizer",
        ) {
            val factory = remember {
                DatabaseDriverFactory()
            }
            var dbInitialized by remember {
                mutableStateOf(false)
            }
            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    ServiceLocator.init(factory)
                    dbInitialized = true
                }
            }
            if (dbInitialized) App(factory)
        }
    }
}