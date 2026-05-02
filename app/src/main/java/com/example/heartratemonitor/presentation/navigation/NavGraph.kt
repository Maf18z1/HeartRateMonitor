package com.example.heartratemonitor.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.heartratemonitor.HeartRateApplication
import com.example.heartratemonitor.presentation.screen.main.MainScreen
import com.example.heartratemonitor.presentation.screen.main.MainViewModel

@Composable
fun NavGraph(navController: NavHostController) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as HeartRateApplication).container

    NavHost(navController = navController, startDestination = "main") {
        composable("main") {
            val viewModel: MainViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                            @Suppress("UNCHECKED_CAST")
                            return MainViewModel(appContainer.bleRepository) as T
                        }
                        throw IllegalArgumentException("Unknown ViewModel class")
                    }
                }
            )
            MainScreen(viewModel = viewModel)
        }
    }
}