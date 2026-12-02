package co.edu.unab.dracofocusapp.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import co.edu.unab.dracofocusapp.DracoFocusApplication
import co.edu.unab.dracofocusapp.auth.ForgotPasswordScreen
import co.edu.unab.dracofocusapp.auth.RegisterScreen
import co.edu.unab.dracofocusapp.main.MainScreen
import co.edu.unab.dracofocusapp.auth.AuthScreen
import co.edu.unab.dracofocusapp.auth.AuthViewModel
import co.edu.unab.dracofocusapp.ui.Lecciones.FeedbackScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.Grupales.IngresarCodigoGrupoScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.Grupales.LeccionesGrupalesScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.MenuLeccionesScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.RespuestaLeccionesScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.LeccionRetoScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.Solitario.LeccionesDracoSolitarioScreen
import co.edu.unab.dracofocusapp.ui.MuseoDracoArteScreen
import co.edu.unab.dracofocusapp.ui.Perfil.MyProfileScreen
import co.edu.unab.dracofocusapp.ui.Pomodoro.CicloCompletadoScreen
import co.edu.unab.dracofocusapp.ui.Pomodoro.DracomodoroScreen
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModel
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModelFactory
import co.edu.unab.dracofocusapp.ui.SplashScreen
import co.edu.unab.dracofocusapp.viewmodel.FeedbackViewModel

object AppRoutes {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val MAIN = "main"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val PROFILE = "profile"
    const val DRACOMODORO = "dracomodoro"
    const val CICLO_COMPLETADO = "ciclo_completado"
    const val LECCION_DECISIONES_DE_FUEGO = "leccion_decisiones_de_fuego"
    const val LECCION_VUELO_INFINITO = "leccion_vuelo_infinito"
    const val LECCION_LIBRO_TAREAS = "leccion_libro_tareas"
    const val MUSEO_DRACARTE = "museo_dracarte"
    const val LECCIONES_SOLO = "lecciones_solitario"
    const val LECCIONES_GRUPALES = "lecciones_grupales"
    const val RESPUESTA_LECCION_S = "respuesta_leccion_s"
    const val MENU_LECCIONES = "menu_lecciones"
    const val FEEDBACK_SCREEN = "feedback_screen"
    const val INGRESAR_CODIGO_GRUPO = "ingresar_codigo_grupo/{leccionId}"
    const val LECCION_RETO = "leccion_reto/{lessonId}?review={review}"
    const val LECCION_RETO_COOP = "leccion_reto_coop/{lessonId}/{roomId}"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as DracoFocusApplication
    
    val tokenManager = app.tokenManager
    val repository = app.lessonProgressRepository
    val apiService = app.apiService
    val pomodoroDataStore = app.pomodoroDataStore
    val clock = app.clock

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH,
        enterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 8 } },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(220)) { it / 8 } },
    ) {
        composable(AppRoutes.SPLASH) {
            SplashScreen(navController = navController, tokenManager = tokenManager)
        }

        composable(AppRoutes.AUTH) {
            val authViewModel: AuthViewModel = viewModel()
            AuthScreen(
                viewModel = authViewModel,
                onNavigateToMain = {
                    navController.navigate(AppRoutes.MAIN) {
                        popUpTo(AppRoutes.AUTH) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToRegister = { navController.navigate(AppRoutes.REGISTER) },
                onNavigateToForgotPassword = { navController.navigate(AppRoutes.FORGOT_PASSWORD) }
            )
        }

        composable(AppRoutes.REGISTER) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate(AppRoutes.MAIN) {
                        popUpTo(AppRoutes.AUTH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }

        composable(AppRoutes.MAIN) {
            MainScreen(
                onNavigateToAuth = {
                    navController.navigate(AppRoutes.AUTH) {
                        popUpTo(AppRoutes.MAIN) { inclusive = true }
                    }
                },
                onNavigateToProfile = { navController.navigate(AppRoutes.PROFILE) }
            )
        }

        composable(AppRoutes.MENU_LECCIONES) {
            MenuLeccionesScreen(navController = navController)
        }

        dracoSharedDestinations(
            navController = navController,
            app = app,
        )

        composable(AppRoutes.RESPUESTA_LECCION_S) {
            RespuestaLeccionesScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = AppRoutes.INGRESAR_CODIGO_GRUPO,
            arguments = listOf(navArgument("leccionId") { type = NavType.StringType })
        ) { backStackEntry ->
            IngresarCodigoGrupoScreen(
                navController = navController,
                backStackEntry = backStackEntry,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.PROFILE) {
            MyProfileScreen(
                onBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(AppRoutes.AUTH) {
                        popUpTo(AppRoutes.MAIN) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

/**
 * Destinos compartidos entre el grafo raíz ([AppNavigation]) y el grafo interno de pestañas ([MainScreen]).
 */
fun NavGraphBuilder.dracoSharedDestinations(
    navController: NavHostController,
    app: DracoFocusApplication,
) {
    composable(AppRoutes.DRACOMODORO) {
        val pomodoroViewModel: DracomodoroViewModel = viewModel(
            factory = DracomodoroViewModelFactory(
                app.pomodoroDataStore,
                app.clock,
                app.applicationContext,
                app.apiService,
            )
        )
        DracomodoroScreen(
            viewModel = pomodoroViewModel,
            onBack = { navController.popBackStack() }
        )
    }

    composable(AppRoutes.CICLO_COMPLETADO) {
        CicloCompletadoScreen(onBack = { navController.popBackStack() })
    }

    composable(AppRoutes.MUSEO_DRACARTE) {
        MuseoDracoArteScreen(onBack = { navController.popBackStack() })
    }

    composable(AppRoutes.LECCIONES_SOLO) {
        LeccionesDracoSolitarioScreen(
            navController = navController,
            onBack = { navController.popBackStack() }
        )
    }

    composable(AppRoutes.LECCIONES_GRUPALES) {
        LeccionesGrupalesScreen(
            navController = navController,
            onBack = { navController.popBackStack() }
        )
    }

    composable(AppRoutes.LECCION_DECISIONES_DE_FUEGO) {
        LeccionRetoScreen(
            navController = navController,
            lessonId = "decisiones_de_fuego",
            coopRoomId = null,
            onBack = { navController.popBackStack() },
        )
    }

    composable(AppRoutes.LECCION_VUELO_INFINITO) {
        LeccionRetoScreen(
            navController = navController,
            lessonId = "vuelo_infinito",
            coopRoomId = null,
            onBack = { navController.popBackStack() },
        )
    }

    composable(AppRoutes.LECCION_LIBRO_TAREAS) {
        LeccionRetoScreen(
            navController = navController,
            lessonId = "el_libro_de_tareas",
            coopRoomId = null,
            onBack = { navController.popBackStack() },
        )
    }

    composable(
        route = AppRoutes.LECCION_RETO,
        arguments = listOf(
            navArgument("lessonId") { type = NavType.StringType },
            navArgument("review") { type = NavType.BoolType; defaultValue = false },
        ),
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getString("lessonId") ?: return@composable
        val review = backStackEntry.arguments?.getBoolean("review") ?: false
        LeccionRetoScreen(
            navController = navController,
            lessonId = id,
            coopRoomId = null,
            onBack = { navController.popBackStack() },
            reviewMode = review,
        )
    }

    @Suppress("DEPRECATION")
    composable(
        route = AppRoutes.LECCION_RETO_COOP,
        arguments = listOf(
            navArgument("lessonId") { type = NavType.StringType },
            navArgument("roomId") { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val id = backStackEntry.arguments?.getString("lessonId") ?: return@composable
        val room = backStackEntry.arguments?.getString("roomId") ?: return@composable
        LeccionRetoScreen(
            navController = navController,
            lessonId = id,
            coopRoomId = room,
            onBack = { navController.popBackStack() },
        )
    }

    composable(AppRoutes.FEEDBACK_SCREEN) {
        val feedbackViewModel: FeedbackViewModel = viewModel()
        FeedbackScreen(
            navController = navController,
            retroalimentacion = feedbackViewModel.retroalimentacion.value
        )
    }
}
