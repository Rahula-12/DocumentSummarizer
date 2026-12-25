package org.rag.documentsummarizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val app = application as DocmindApp
            val factory by app.factory.collectAsStateWithLifecycle()
            val isDbInitialized by app.isDbInitialized.collectAsStateWithLifecycle()
            val currentFactory = factory
            if (isDbInitialized && currentFactory != null) {
                App(currentFactory)
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    // Preview can't construct a DatabaseDriverFactory (needs Context), show placeholder
}