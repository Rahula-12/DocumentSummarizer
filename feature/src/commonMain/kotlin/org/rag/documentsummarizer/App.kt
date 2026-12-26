package org.rag.documentsummarizer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.di.ServiceLocator
import com.rag.core.rag.RagPipeline
import org.rag.documentsummarizer.chat.ui.ChatScreen
import org.rag.documentsummarizer.chat.ui.RagViewModel
import org.rag.documentsummarizer.home.ui.MainScreen
import org.rag.documentsummarizer.home.ui.MainViewModel
import org.rag.documentsummarizer.settings.ui.SettingsScreen
import org.rag.documentsummarizer.settings.ui.SettingsViewModel

enum class Screen {
    Main, Chat, Settings
}

@Composable
fun App(factory: DatabaseDriverFactory) {
    // Initialize database on first composition
    LaunchedEffect(Unit) {
        ServiceLocator.init(factory)
    }

    val navController = rememberNavController()
    val mainViewModel = viewModel {
        MainViewModel(
            ServiceLocator.appRepository,
            ServiceLocator.settingsRepository,
            ServiceLocator.ingestionPipeline
        )
    }
    val ragViewModel = viewModel {
        RagViewModel(ServiceLocator.ragPipeline, ServiceLocator.chatRepository, ServiceLocator.settingsRepository)
    }
    val settingsViewModel = viewModel {
        SettingsViewModel(ServiceLocator.settingsRepository)
    }

    // Initialize generation model when chat model path changes
    val modelPath by settingsViewModel.modelPath.collectAsState()
    LaunchedEffect(modelPath) {
        val path = modelPath
        if (!path.isNullOrBlank()) {
            ragViewModel.setModelReady(false)
            val ok = ragViewModel.ragPipeline.initializeGenerationModel(path)
            println("App: initializeGenerationModel($path) → $ok")
            ragViewModel.setModelReady(ok)
            if (!ok) {
                ragViewModel.error.value =
                    "Failed to load model. Please check the path in Settings."
            }
        }
    }

    // Initialize embedding model separately when its path changes
    val embeddingModelPath by settingsViewModel.embeddingModelPath.collectAsState()
    LaunchedEffect(embeddingModelPath) {
        val path = embeddingModelPath
        if (!path.isNullOrBlank()) {
            ragViewModel.ragPipeline.initializeEmbeddingModel(path)
        }
    }

    MaterialTheme {
        NavHost(
            startDestination = Screen.Main.name,
            navController = navController,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Screen.Main.name) {
                MainScreen(
                    viewModel = mainViewModel,
                    onSettingsClicked = {
                        navController.navigate(Screen.Settings.name)
                    },
                    onDocClicked = { doc ->
                        ragViewModel.setDocumentId(doc.id)
                        navController.navigate(Screen.Chat.name)
                    }
                )
            }
            composable(Screen.Chat.name) {
                ChatScreen(
                    ragViewModel = ragViewModel,
                    onBackPressed = { navController.popBackStack() },
                    onMenuItemSelected = {index->
                        when(index) {
                            0-> {
                                navController.popBackStack()
                                navController.navigate(Screen.Main.name)
                            }
                            1->navController.navigate(Screen.Settings.name)
                        }
                    }
                )
            }
            composable(Screen.Settings.name) {
                SettingsScreen(
                    settingsViewModel = settingsViewModel,
                    onBackPressed = { navController.popBackStack() }
                )
            }
        }
    }
}