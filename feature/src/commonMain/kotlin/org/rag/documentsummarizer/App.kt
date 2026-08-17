package org.rag.documentsummarizer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.rag.documentsummarizer.chat.ui.ChatScreen
import org.rag.documentsummarizer.home.ui.MainScreen
import org.rag.documentsummarizer.settings.ui.SettingsScreen


enum class Screen {
    Main, Chat, Settings
}
@Composable
@Preview
fun App() {
    val navController=rememberNavController()
    MaterialTheme {
        NavHost(
            startDestination = Screen.Main.name,
            navController = navController,
            modifier = Modifier.fillMaxSize()
        ){
            composable(Screen.Main.name){
                MainScreen(onSettingsClicked = {
                    navController.navigate(Screen.Settings.name)
                }, onDocClicked = {
                    navController.navigate(Screen.Chat.name)
                })
            }
            composable(Screen.Chat.name){
                ChatScreen(onBackPressed = {
                    navController.popBackStack()
                })
            }
            composable(Screen.Settings.name){
                SettingsScreen(onBackPressed = {
                    navController.popBackStack()
                })
            }
        }
    }
}