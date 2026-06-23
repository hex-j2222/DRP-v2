package com.gotohex.rdp.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gotohex.rdp.audio.SoundManager
import com.gotohex.rdp.ui.components.LocalSoundManager
import com.gotohex.rdp.ui.screens.HomeScreen
import com.gotohex.rdp.ui.screens.SettingsScreen
import com.gotohex.rdp.ui.theme.HexRDPTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()

            HexRDPTheme(
                darkTheme    = uiState.settings.isDarkMode,
                themeVariant = uiState.settings.themeVariant
            ) {
                CompositionLocalProvider(LocalSoundManager provides soundManager) {
                    // Keep SoundManager in sync with user setting
                    LaunchedEffect(uiState.settings.soundEnabled) {
                        soundManager.setEnabled(uiState.settings.soundEnabled)
                    }

                    val navController = rememberNavController()

                    NavHost(
                        navController    = navController,
                        startDestination = "home",
                        modifier         = Modifier.fillMaxSize(),
                        enterTransition  = {
                            slideInHorizontally(
                                animationSpec = tween(380, easing = FastOutSlowInEasing)
                            ) { it / 4 } + fadeIn(tween(320))
                        },
                        exitTransition   = {
                            slideOutHorizontally(
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) { -it / 5 } + fadeOut(tween(250))
                        },
                        popEnterTransition  = {
                            slideInHorizontally(
                                animationSpec = tween(350, easing = FastOutSlowInEasing)
                            ) { -it / 4 } + fadeIn(tween(300))
                        },
                        popExitTransition   = {
                            slideOutHorizontally(
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) { it / 5 } + fadeOut(tween(250))
                        },
                    ) {
                        composable("home") {
                            HomeScreen(navController = navController)
                        }
                        composable("settings") {
                            SettingsScreen(navController = navController)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // SoundManager is a Singleton — Hilt manages its lifecycle
    }
}
