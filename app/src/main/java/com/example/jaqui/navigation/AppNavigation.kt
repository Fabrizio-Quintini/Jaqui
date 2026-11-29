package com.example.jaqui.navigation

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.jaqui.ui.screens.FormularioScreen
import com.example.jaqui.ui.screens.LoginScreen
import com.example.jaqui.ui.screens.MemoriaScreen
import com.example.jaqui.ui.screens.MenuScreen
import com.example.jaqui.ui.screens.PostScreen
import com.example.jaqui.ui.screens.PronunciacionScreen
import com.example.jaqui.ui.screens.QuizScreen
import com.example.jaqui.ui.screens.TarjetasScreen
import com.example.jaqui.ui.screens.TraductorScreen
import com.example.jaqui.viewmodel.JaquiViewModelFactory

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val application = LocalContext.current.applicationContext as Application
    val factory = remember { JaquiViewModelFactory(application) }

    NavHost(
        navController = navController,
        startDestination = "inicio",
        modifier = modifier
    ) {
        composable("posts") {
            PostScreen(
                viewModel = viewModel(),
                onVolver = { navController.popBackStack() }
            )
        }

        composable("inicio") {
            TraductorScreen(
                onInvitadoClick = {
                    navController.navigate("menu")
                },
                onLoginClick = {
                    navController.navigate("login")
                },
                onRegistroClick = {
                    navController.navigate("registro")
                }
            )
        }

        composable("menu") {
            MenuScreen(
                onTarjetasClick = {
                    navController.navigate("tarjetas")
                },
                onQuizClick = {
                    navController.navigate("quiz")
                },
                onMemoriaClick = {
                    navController.navigate("memoria")
                },
                onPronunciacionClick = {
                    navController.navigate("pronunciacion")
                },
                onPostsClick = {
                    navController.navigate("posts")
                }
            )
        }

        composable("registro") {
            FormularioScreen(
                viewModel = viewModel(),
                onRegistroExitoso = {
                    navController.navigate("menu") {
                        popUpTo("inicio") { inclusive = true }
                    }
                },
                onLoginClick = {
                    navController.navigate("login")
                }
            )
        }

        composable("login") {
            LoginScreen(
                viewModel = viewModel(),
                onLoginExitoso = {
                    navController.navigate("menu") {
                        popUpTo("inicio") { inclusive = true }
                    }
                },
                onRegistroClick = {
                    navController.navigate("registro")
                }
            )
        }

        composable("tarjetas") {
            TarjetasScreen(
                viewModel = viewModel(factory = factory),
                onVolver = { navController.popBackStack() }
            )
        }

        composable("quiz") {
            QuizScreen(onVolver = { navController.popBackStack() })
        }

        composable("memoria") {
            MemoriaScreen(
                viewModel = viewModel(),
                onVolver = { navController.popBackStack() }
            )
        }

        composable("pronunciacion") {
            PronunciacionScreen(
                viewModel = viewModel(),
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
