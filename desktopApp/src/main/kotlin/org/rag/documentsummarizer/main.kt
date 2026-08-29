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

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "DocumentSummarizer",
    ) {
        var dbInitialized by remember {
            mutableStateOf(false)
        }
        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                ServiceLocator.init(DatabaseDriverFactory())
                dbInitialized = true
            }
        }
        if(dbInitialized)  App()
    }
}