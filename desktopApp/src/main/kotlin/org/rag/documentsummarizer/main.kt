package org.rag.documentsummarizer

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.di.ServiceLocator

fun main() = application {
    LaunchedEffect(Unit) {
        ServiceLocator.init(DatabaseDriverFactory())
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = "DocumentSummarizer",
    ) {
        App()
    }
}