package co.edu.unab.dracofocusapp.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import co.edu.unab.dracofocusapp.R
import co.edu.unab.dracofocusapp.auth.AuthViewModel
import co.edu.unab.dracofocusapp.theme.DracoCyan
import co.edu.unab.dracofocusapp.theme.DracoNavyDark
import co.edu.unab.dracofocusapp.ui.Perfil.MyProfileScreen
import androidx.navigation.compose.currentBackStackEntryAsState
import co.edu.unab.dracofocusapp.ui.Avances.ProgressScreen
import co.edu.unab.dracofocusapp.ui.Draco.HomeScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.MenuLeccionesScreen
import co.edu.unab.dracofocusapp.ui.Pomodoro.DracomodoroScreen
import co.edu.unab.dracofocusapp.DracoFocusApplication
import co.edu.unab.dracofocusapp.navigation.dracoSharedDestinations
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModel
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModelFactory
import androidx.compose.ui.platform.LocalContext

sealed class BottomNavItem(
    val route: String,
    val icon: Int,
    val label: String,
    val vectorIcon: ImageVector? = null,
) {
    object Lecciones : BottomNavItem("lecciones", R.drawable.ic_book, "Lecciones", Icons.Rounded.MenuBook)
    object Pomodoro : BottomNavItem("pomodoro", R.drawable.ic_timer, "Estudiar", Icons.Rounded.Timer)
    object Draco : BottomNavItem("draco", R.drawable.ic_home, "Draco", Icons.Rounded.Home)
    object Avances : BottomNavItem("avances", R.drawable.ic_calendar, "Avances", Icons.Rounded.BarChart)
    object Perfil : BottomNavItem("perfil", R.drawable.ic_user, "Perfil")
}

@Composable
fun MainScreen(
    onNavigateToAuth: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel()
) {
    val navController = rememberNavController()
    Scaffold(
        containerColor = DracoNavyDark,
        bottomBar = { BottomNavigationBar(navController) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            BottomNavGraph(
                navController = navController,
                onNavigateToAuth = onNavigateToAuth,
                onNavigateToProfile = onNavigateToProfile,
                authViewModel = authViewModel
            )
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val items = listOf(
        BottomNavItem.Draco,
        BottomNavItem.Pomodoro,
        BottomNavItem.Lecciones,
        BottomNavItem.Avances,
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 16.dp, shape = RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1B263E), Color(0xFF121A2D)),
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(28.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                val itemColor by animateColorAsState(
                    targetValue = if (isSelected) DracoCyan else Color(0xFF7B8BA5),
                    animationSpec = tween(220),
                    label = "navItemColor",
                )

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = item.vectorIcon ?: Icons.Rounded.Home,
                        contentDescription = item.label,
                        tint = itemColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = item.label,
                        color = itemColor,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavGraph(
    navController: NavHostController,
    onNavigateToAuth: () -> Unit,
    onNavigateToProfile: () -> Unit,
    authViewModel: AuthViewModel
) {
    val app = LocalContext.current.applicationContext as DracoFocusApplication
    val pomodoroDataStore = app.pomodoroDataStore
    val clock = app.clock

    NavHost(
        navController,
        startDestination = BottomNavItem.Draco.route,
        enterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 8 } },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(220)) { it / 8 } },
    ) {
        composable(BottomNavItem.Draco.route) {
            HomeScreen(
                navController = navController,
                onProfileClick = onNavigateToProfile,
            )
        }
        composable(BottomNavItem.Avances.route) { ProgressScreen(navController = navController) }
        composable(BottomNavItem.Perfil.route) { 
            MyProfileScreen(onBack = { navController.popBackStack() }, onLogout = onNavigateToAuth) 
        }
        composable(BottomNavItem.Pomodoro.route) { 
            val pomodoroViewModel: DracomodoroViewModel = viewModel(
                factory = DracomodoroViewModelFactory(pomodoroDataStore, clock, app.applicationContext, app.apiService)
            )
            DracomodoroScreen(viewModel = pomodoroViewModel, onBack = { navController.popBackStack() }) 
        }
        composable(BottomNavItem.Lecciones.route) { MenuLeccionesScreen(navController = navController) }

        dracoSharedDestinations(
            navController = navController,
            app = app,
        )
    }
}
