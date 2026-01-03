package com.example.mycalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mycalc.ui.theme.MyCalcTheme
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CalculatorViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
            val history by viewModel.history.collectAsState()
            val secretCode by viewModel.secretCode.collectAsState()
            val navigateToVault by viewModel.navigateToVault.collectAsState()
            val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

            MyCalcTheme(darkTheme = isDarkTheme) {
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val navController = rememberNavController()

                val startDestination = when {
                    !onboardingCompleted -> "onboarding"
                    secretCode == null -> "setup"
                    else -> "calculator"
                }

                NavHost(navController = navController, startDestination = startDestination) {
                    composable("onboarding") {
                        OnboardingScreen(
                            onComplete = {
                                viewModel.completeOnboarding()
                                navController.navigate("setup") { 
                                    popUpTo("onboarding") { inclusive = true } 
                                }
                            },
                            onSkip = {
                                viewModel.completeOnboarding()
                                navController.navigate("setup") { 
                                    popUpTo("onboarding") { inclusive = true } 
                                }
                            }
                        )
                    }
                    composable("setup") {
                        SetupScreen(
                            onCodeSet = {
                                viewModel.saveSecretCode(it)
                                navController.navigate("calculator") { popUpTo("setup") { inclusive = true } }
                            },
                            showSkip = true
                        )
                    }
                    composable("calculator") {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            drawerContent = {
                                HistoryScreen(
                                    history = history,
                                    onHistoryItemClick = {
                                        viewModel.setFromHistory(it)
                                        scope.launch { drawerState.close() }
                                    },
                                    onNavigateBack = { scope.launch { drawerState.close() } }
                                )
                            }
                        ) {
                            CalculatorScreen(
                                isDarkTheme = isDarkTheme,
                                onThemeChange = viewModel::onThemeChange,
                                viewModel = viewModel,
                                drawerState = drawerState,
                                scope = scope,
                                onNavigateToSettings = { navController.navigate("settings") }
                            )
                        }
                    }
                    composable("vault") {
                        VaultScreen(
                            onCategoryClick = { category -> navController.navigate("vault_category/$category") },
                            onNavigateBack = { navController.popBackStack() },
                            onChangeCodeClick = { navController.navigate("change_code") }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            isDarkTheme = isDarkTheme,
                            onThemeChange = viewModel::onThemeChange,
                            onChangeCodeClick = { navController.navigate("change_code") },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable("change_code") {
                        ChangeCodeScreen(onCodeSet = {
                            viewModel.saveSecretCode(it)
                            navController.popBackStack()
                        })
                    }
                    composable("vault_category/{categoryName}") { backStackEntry ->
                        val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
                        VaultCategoryScreen(
                            categoryName = categoryName, 
                            onNavigateBack = { navController.popBackStack() },
                            onFileClick = { filePath -> 
                                val encodedFilePath = URLEncoder.encode(filePath, StandardCharsets.UTF_8.toString())
                                navController.navigate("file_viewer/$encodedFilePath") 
                            }
                        )
                    }
                    composable("file_viewer/{filePath}") { backStackEntry ->
                        val filePath = backStackEntry.arguments?.getString("filePath") ?: ""
                        FileViewerScreen(filePath = filePath, onNavigateBack = { navController.popBackStack() })
                    }
                }

                if (navigateToVault) {
                    navController.navigate("vault")
                }
            }
        }
    }
}
