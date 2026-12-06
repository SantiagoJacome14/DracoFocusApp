package co.edu.unab.dracofocusapp.main

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import co.edu.unab.dracofocusapp.R
import co.edu.unab.dracofocusapp.theme.DracoCyan
import co.edu.unab.dracofocusapp.theme.DracoGreen
import co.edu.unab.dracofocusapp.theme.DracoNavyDark
import co.edu.unab.dracofocusapp.ui.Perfil.MyProfileScreen
import androidx.navigation.compose.currentBackStackEntryAsState
import co.edu.unab.dracofocusapp.ui.Avances.ProgressScreen
import co.edu.unab.dracofocusapp.ui.Draco.HomeScreen
import co.edu.unab.dracofocusapp.ui.Lecciones.MenuLeccionesScreen
import co.edu.unab.dracofocusapp.ui.Pomodoro.DracomodoroScreen
import co.edu.unab.dracofocusapp.DracoFocusApplication
import co.edu.unab.dracofocusapp.navigation.dracoSharedDestinations
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroUiState
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModel
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModelFactory
import co.edu.unab.dracofocusapp.viewmodel.PomodoroMode
import co.edu.unab.dracofocusapp.viewmodel.PomodoroStatus
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

sealed class BottomNavItem(
    val route: String,
    val icon: Int,
    val label: String,
    val vectorIcon: ImageVector? = null,
) {
    object Lecciones : BottomNavItem("lecciones", R.drawable.ic_book, "Lecciones", Icons.AutoMirrored.Rounded.MenuBook)
    object Pomodoro : BottomNavItem("pomodoro", R.drawable.ic_timer, "Estudiar", Icons.Rounded.Timer)
    object Draco : BottomNavItem("draco", R.drawable.ic_home, "Draco", Icons.Rounded.Home)
    object Avances : BottomNavItem("avances", R.drawable.ic_calendar, "Avances", Icons.Rounded.BarChart)
    object Perfil : BottomNavItem("perfil", R.drawable.ic_user, "Perfil")
}

@Composable
fun MainScreen(
    onNavigateToAuth: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as DracoFocusApplication
    val pomodoroViewModel: DracomodoroViewModel = viewModel(
        factory = DracomodoroViewModelFactory(
            app.pomodoroDataStore,
            app.clock,
            app.applicationContext,
            app.apiService,
        )
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val pomoState = pomodoroViewModel.uiState
    val showMiniTimer = (pomoState.status == PomodoroStatus.RUNNING || pomoState.status == PomodoroStatus.PAUSED) &&
        currentRoute != BottomNavItem.Pomodoro.route

    Scaffold(
        containerColor = Color(0xFF0D1117),
        bottomBar = { BottomNavigationBar(navController) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedVisibility(visible = showMiniTimer) {
                MiniPomodoroBar(
                    state = pomoState,
                    onOpenPomodoro = {
                        navController.navigate(BottomNavItem.Pomodoro.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onTogglePause = {
                        if (pomoState.status == PomodoroStatus.RUNNING) pomodoroViewModel.onPause()
                        else pomodoroViewModel.onResume()
                    },
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                BottomNavGraph(
                    navController = navController,
                    pomodoroViewModel = pomodoroViewModel,
                    onNavigateToAuth = onNavigateToAuth,
                    onNavigateToProfile = onNavigateToProfile,
                )
            }
        }
    }
}

@Composable
private fun MiniPomodoroBar(
    state: DracomodoroUiState,
    onOpenPomodoro: () -> Unit,
    onTogglePause: () -> Unit,
) {
    val isWork = state.mode == PomodoroMode.WORK
    val isRunning = state.status == PomodoroStatus.RUNNING
    val accent = if (isWork) Color(0xFF67E8F9) else DracoGreen
    val timeText = String.format(Locale.getDefault(), "%02d:%02d", state.secondsLeft / 60, state.secondsLeft % 60)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D1117))
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF161B22))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .clickable(onClick = onOpenPomodoro)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isRunning) accent else Color(0xFF64748B))
            )
            Text(
                text = timeText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (isWork) "· Enfoque" else "· Descanso",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .clickable(onClick = onTogglePause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) "Pausar" else "Reanudar",
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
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
            .background(Color(0xFF0D1117))
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 16.dp, shape = RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF161B22))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                val itemColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF67E8F9) else Color(0xFF64748B),
                    animationSpec = tween(220),
                    label = "navItemColor",
                )

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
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
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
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
                        fontSize = 9.5.sp,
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
    pomodoroViewModel: DracomodoroViewModel,
    onNavigateToAuth: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as DracoFocusApplication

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
                pomodoroState = pomodoroViewModel.uiState,
                onProfileClick = onNavigateToProfile,
            )
        }
        composable(BottomNavItem.Avances.route) { ProgressScreen(navController = navController) }
        composable(BottomNavItem.Perfil.route) { 
            MyProfileScreen(onBack = { navController.popBackStack() }, onLogout = onNavigateToAuth) 
        }
        composable(BottomNavItem.Pomodoro.route) { 
            DracomodoroScreen(
                viewModel = pomodoroViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToLessons = {
                    navController.navigate(BottomNavItem.Lecciones.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
        composable(BottomNavItem.Lecciones.route) { MenuLeccionesScreen(navController = navController) }

        dracoSharedDestinations(
            navController = navController,
            app = app,
        )
    }
}
