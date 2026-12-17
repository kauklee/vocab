package com.example.chinesepractice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.chinesepractice.audio.GoogleTranslateTtsPlayer
import com.example.chinesepractice.data.PracticeRepository
import com.example.chinesepractice.ui.ChineseFontManager
import com.example.chinesepractice.ui.PracticeScreen
import com.example.chinesepractice.ui.PracticeViewModel
import com.example.chinesepractice.ui.SettingsScreen
import com.example.chinesepractice.ui.theme.ChinesePracticeTheme

private object Routes {
    const val PRACTICE = "practice"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = PracticeRepository(applicationContext)
        val ttsPlayer = GoogleTranslateTtsPlayer(applicationContext)
        val fontManager = ChineseFontManager(applicationContext)
        val factory = PracticeViewModel.Factory(repository, ttsPlayer, fontManager)

        setContent {
            ChinesePracticeTheme {
                val viewModel: PracticeViewModel = viewModel(factory = factory)
                val uiState by viewModel.uiState.collectAsState()
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = Routes.PRACTICE,
                ) {
                    composable(Routes.PRACTICE) {
                        PracticeScreen(
                            uiState = uiState,
                            onSelectPracticeType = viewModel::selectPracticeType,
                            onPronounce = viewModel::pronounceCurrent,
                            onPrevious = viewModel::previousItem,
                            onNext = viewModel::nextItem,
                            onReshuffle = viewModel::reshuffleActiveDeck,
                            onTogglePinyin = viewModel::togglePinyin,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            onImportFile = viewModel::importFile,
                            onClearDeck = viewModel::clearDeck,
                            onSelectOrderMode = viewModel::setOrderMode,
                            onSelectFont = viewModel::selectFont,
                            onDismissFeedback = viewModel::dismissImportFeedback,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
