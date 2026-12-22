package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.HayaNavHost
import com.example.ui.theme.HayaTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as HayaApplication).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.factory(appContainer)
            )
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

            HayaTheme(themeMode = uiState.preferences.themeMode) {
                HayaNavHost(
                    container = appContainer,
                    mainViewModel = mainViewModel
                )
            }
        }
    }
}
