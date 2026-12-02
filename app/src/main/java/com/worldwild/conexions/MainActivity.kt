package com.worldwild.conexions

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.worldwild.conexions.data.repository.ChatRepository
import com.worldwild.conexions.translation.DefaultTranslationService
import com.worldwild.conexions.translation.TranslationModelManager
import com.worldwild.conexions.ui.components.PermissionGate
import com.worldwild.conexions.ui.screens.ChatScreen
import com.worldwild.conexions.ui.screens.ChatViewModel
import com.worldwild.conexions.ui.screens.ChatViewModelFactory
import com.worldwild.conexions.ui.screens.HomeScreen
import com.worldwild.conexions.ui.screens.HomeViewModel
import com.worldwild.conexions.ui.screens.HomeViewModelFactory
import com.worldwild.conexions.ui.screens.HostScreen
import com.worldwild.conexions.ui.screens.HostViewModel
import com.worldwild.conexions.ui.screens.HostViewModelFactory
import com.worldwild.conexions.ui.screens.JoinScreen
import com.worldwild.conexions.ui.screens.JoinViewModel
import com.worldwild.conexions.ui.screens.JoinViewModelFactory
import com.worldwild.conexions.ui.screens.LanguageManagerScreen
import com.worldwild.conexions.ui.screens.LanguageManagerViewModel
import com.worldwild.conexions.ui.screens.LanguageManagerViewModelFactory
import com.worldwild.conexions.ui.theme.WorldWildConexionsTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (BuildConfig.DEBUG) {
            DependencySmokeTest.runTest(applicationContext)
        }

        enableEdgeToEdge()
        setContent {
            WorldWildConexionsTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            val context = LocalContext.current
                            val app = context.applicationContext as WorldWildApp
                            val viewModel: HomeViewModel = viewModel(
                                factory = HomeViewModelFactory(app.userPreferences)
                            )
                            HomeScreen(
                                onNavigateToHost = { navController.navigate("host") },
                                onNavigateToJoin = { navController.navigate("join") },
                                onNavigateToChat = { navController.navigate("chat?peerName=Compañero&localLang=es&peerLang=en") },
                                onNavigateToLanguages = { navController.navigate("languages") },
                                viewModel = viewModel
                            )
                        }
                        composable("host") {
                            PermissionGate {
                                val context = LocalContext.current
                                val app = context.applicationContext as WorldWildApp
                                val viewModel: HostViewModel = viewModel(
                                    factory = HostViewModelFactory(app.userPreferences, app.nearbyConnectionManager)
                                )
                                HostScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToChat = { peerName, localLang, peerLang ->
                                        navController.navigate("chat?peerName=$peerName&localLang=$localLang&peerLang=$peerLang")
                                    },
                                    viewModel = viewModel
                                )
                            }
                        }
                        composable("join") {
                            PermissionGate {
                                val context = LocalContext.current
                                val app = context.applicationContext as WorldWildApp
                                val viewModel: JoinViewModel = viewModel(
                                    factory = JoinViewModelFactory(app.userPreferences, app.nearbyConnectionManager)
                                )
                                JoinScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToChat = { peerName, localLang, peerLang ->
                                        navController.navigate("chat?peerName=$peerName&localLang=$localLang&peerLang=$peerLang")
                                    },
                                    viewModel = viewModel
                                )
                            }
                        }
                        composable("languages") {
                            val viewModel: LanguageManagerViewModel = viewModel(
                                factory = LanguageManagerViewModelFactory()
                            )
                            LanguageManagerScreen(
                                onNavigateBack = { navController.popBackStack() },
                                viewModel = viewModel
                            )
                        }
                        composable(
                            route = "chat?peerName={peerName}&localLang={localLang}&peerLang={peerLang}",
                            arguments = listOf(
                                navArgument("peerName") { type = NavType.StringType; defaultValue = "Compañero" },
                                navArgument("localLang") { type = NavType.StringType; defaultValue = "es" },
                                navArgument("peerLang") { type = NavType.StringType; defaultValue = "en" }
                            )
                        ) { backStackEntry ->
                            val peerName = backStackEntry.arguments?.getString("peerName") ?: "Compañero"
                            val localLang = backStackEntry.arguments?.getString("localLang") ?: "es"
                            val peerLang = backStackEntry.arguments?.getString("peerLang") ?: "en"

                            val context = LocalContext.current
                            val app = context.applicationContext as WorldWildApp
                            val modelManager = TranslationModelManager()
                            val translationService = DefaultTranslationService(modelManager)
                            val scope = CoroutineScope(Dispatchers.Main)
                            
                            val chatRepo = ChatRepository(
                                transport = app.nearbyConnectionManager,
                                translationService = translationService,
                                localLanguage = localLang,
                                peerLanguage = peerLang,
                                peerName = peerName,
                                scope = scope
                            )
                            val viewModel: ChatViewModel = viewModel(
                                factory = ChatViewModelFactory(
                                    chatRepository = chatRepo,
                                    peerName = peerName,
                                    localLanguage = localLang,
                                    peerLanguage = peerLang,
                                    savedStateHandle = SavedStateHandle()
                                )
                            )
                            ChatScreen(
                                onNavigateBack = {
                                    navController.popBackStack("home", inclusive = false)
                                },
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
