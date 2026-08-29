package org.rag.documentsummarizer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rag.core.db.createDatabase
import com.rag.core.db.di.ServiceLocator
import org.rag.documentsummarizer.chat.ui.ChatScreen
import org.rag.documentsummarizer.chat.ui.ChatViewModel
import org.rag.documentsummarizer.home.ui.MainScreen
import org.rag.documentsummarizer.home.ui.MainViewModel
import org.rag.documentsummarizer.settings.ui.SettingsScreen
import org.rag.documentsummarizer.settings.ui.SettingsViewModel


enum class Screen {
    Main, Chat, Settings
}
@Composable
@Preview
fun App() {
    val navController=rememberNavController()
    val mainViewModel= viewModel {
        MainViewModel(ServiceLocator.appRepository, ServiceLocator.settingsRepository)
    }
    val chatViewModel=viewModel {
        ChatViewModel(ServiceLocator.chatRepository)
    }
    val settingsViewModel=viewModel {
        SettingsViewModel(ServiceLocator.settingsRepository)
    }
    MaterialTheme {
        NavHost(
            startDestination = Screen.Main.name,
            navController = navController,
            modifier = Modifier.fillMaxSize()
        ){
            composable(Screen.Main.name){
                MainScreen(mainViewModel,onSettingsClicked = {
                    navController.navigate(Screen.Settings.name)
                }, onDocClicked = {
                    navController.navigate(Screen.Chat.name)
                })
            }
            composable(Screen.Chat.name){
                ChatScreen(chatViewModel,onBackPressed = {
                    navController.popBackStack()
                })
            }
            composable(Screen.Settings.name){
                SettingsScreen(settingsViewModel,onBackPressed = {
                    navController.popBackStack()
                })
            }
        }
    }
}