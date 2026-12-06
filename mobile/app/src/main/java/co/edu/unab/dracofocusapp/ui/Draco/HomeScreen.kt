package co.edu.unab.dracofocusapp.ui.Draco

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import co.edu.unab.dracofocusapp.DracoFocusApplication
import co.edu.unab.dracofocusapp.main.BottomNavItem
import co.edu.unab.dracofocusapp.museum.MuseumCatalog
import co.edu.unab.dracofocusapp.navigation.AppRoutes
import co.edu.unab.dracofocusapp.theme.AppColorScheme
import co.edu.unab.dracofocusapp.theme.DracoGreen
import co.edu.unab.dracofocusapp.ui.components.Draco3DViewer
import co.edu.unab.dracofocusapp.ui.components.DracoMascot
import co.edu.unab.dracofocusapp.ui.components.DracoMood
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroUiState
import co.edu.unab.dracofocusapp.viewmodel.PomodoroMode
import co.edu.unab.dracofocusapp.viewmodel.PomodoroStatus
import co.edu.unab.dracofocusapp.viewmodel.ProfileViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

@Immutable
data class HomeUiState(
    val userName: String = "",
    val avatarUrl: String? = null,
    val currentStreak: Int = 0,
    val dailyXp: Int = 0,
    val dailyGoal: Int = 100,
    val dracoPhrase: String = "",
    val unlockedMuseumCount: Int = 0,
    val totalMuseumCount: Int = MuseumCatalog.ALL_PIECES.size,
) {
    val dailyProgress: Float
        get() = (dailyXp.toFloat() / dailyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val isStreakHot: Boolean
        get() = dailyXp > 0
}

private val ZenBg = Color(0xFF0D1117)
private val ZenCyan = Color(0xFF67E8F9)
private val ZenTrack = Color(0xFF1E293B)

@Composable
fun HomeScreen(
    navController: NavController,
    pomodoroState: DracomodoroUiState? = null,
    onProfileClick: () -> Unit = { navController.navigate(BottomNavItem.Perfil.route) },
) {
    val app = LocalContext.current.applicationContext as DracoFocusApplication
    val profileVm: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(app.apiService))
    val profileState by profileVm.state.collectAsState()
    val sessionXp by app.sessionXpToday.collectAsState()
    val currentUserId by app.tokenManager.userId.collectAsState(initial = null)

    val unlockedIds by remember(currentUserId) {
        val uid = currentUserId
        if (uid != null) app.lessonProgressRepository.observeUnlockedPieceIds(uid)
        else flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    // Refresca daily_progress_xp del backend cada vez que el usuario vuelve a Home
    LaunchedEffect(Unit) { profileVm.load() }

    // Usa el mayor entre backend (incluye Web) y local optimista (XP ganado en esta sesión Android)
    val dailyXp = maxOf(profileState.dailyProgressXp, sessionXp)
    val dailyGoal = profileState.dailyGoal.coerceAtLeast(1)
    val dailyProgress = (dailyXp.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

    var dracoTapCount by remember { mutableIntStateOf(0) }

    val dracoPhrase = remember(dailyXp, dailyGoal, dracoTapCount) {
        if (dracoTapCount == 0) {
            getDracoMotivationalPhrase(dailyXp, dailyGoal)
        } else {
            getDracoTapPhrase(dracoTapCount)
        }
    }

    val dracoMood = remember(dailyProgress, profileState.currentStreak, pomodoroState?.status, pomodoroState?.mode) {
        when {
            pomodoroState?.status == PomodoroStatus.RUNNING && pomodoroState.mode == PomodoroMode.WORK -> DracoMood.FOCUSING
            pomodoroState?.status == PomodoroStatus.RUNNING && pomodoroState.mode == PomodoroMode.BREAK -> DracoMood.RESTING
            dailyProgress >= 0.9f -> DracoMood.CELEBRATING
            profileState.currentStreak >= 3 -> DracoMood.STREAK_FIRE
            dailyProgress >= 0.5f -> DracoMood.IDLE
            else -> DracoMood.SLEEPY
        }
    }

    val uiState = HomeUiState(
        userName = profileState.name,
        avatarUrl = profileState.avatarUrl,
        currentStreak = profileState.currentStreak,
        dailyXp = dailyXp,
        dailyGoal = dailyGoal,
        dracoPhrase = dracoPhrase,
        unlockedMuseumCount = unlockedIds.size,
        totalMuseumCount = MuseumCatalog.ALL_PIECES.size,
    )

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    HomeContent(
        state = uiState,
        onStudyClick = { navigateTab(BottomNavItem.Pomodoro.route) },
        onMuseumClick = {
            navController.navigate(AppRoutes.MUSEO_DRACARTE) {
                launchSingleTop = true
            }
        },
        onProfileClick = onProfileClick,
        mascotContent = {
            Draco3DViewer(
                mood = dracoMood,
                size = 216.dp,
                showMoodBadge = true,
                onTap = { dracoTapCount += 1 },
            )
        },
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onStudyClick: () -> Unit,
    onMuseumClick: () -> Unit,
    onProfileClick: () -> Unit,
    mascotContent: @Composable () -> Unit = {
        DracoMascot(
            mood = DracoMood.IDLE,
            size = 196.dp,
            showBadge = false,
        )
    },
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.dailyProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "zenXpProgress",
    )

    var showStreakBoost by remember { mutableStateOf(false) }
    var previousHotState by remember { mutableStateOf(state.isStreakHot) }
    LaunchedEffect(state.isStreakHot) {
        if (!previousHotState && state.isStreakHot) {
            showStreakBoost = true
            delay(1800)
            showStreakBoost = false
        }
        previousHotState = state.isStreakHot
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZenBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // ---------- HEADER MINIMALISTA (Opción 3: Enfoque Zen) ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "DracoFocus",
                color = Color(0xFFF1F5F9),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ZenStreakBadge(
                    streak = state.currentStreak,
                    isHot = state.isStreakHot,
                    showPlusOne = showStreakBoost,
                )
                ProfileHeaderButton(
                    avatarUrl = state.avatarUrl,
                    onClick = onProfileClick,
                )
            }
        }

        // ---------- CENTRO ZEN: AURA + DRACO 3D + BARRA XP DELGADA ----------
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
        ) {
            mascotContent()

            Spacer(Modifier.height(10.dp))

            Text(
                text = "${state.dailyXp} / ${state.dailyGoal} XP HOY",
                color = Color(0xFFA5F3FC).copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp,
            )

            Spacer(Modifier.height(8.dp))

            // Barra XP ultra delgada (4.dp)
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ZenTrack),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(ZenCyan),
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = state.dracoPhrase,
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 250.dp),
            )

            Spacer(Modifier.height(16.dp))

            // Enlace sutil Museo
            Surface(
                onClick = onMuseumClick,
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.04f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFFCD34D).copy(alpha = 0.9f),
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Museo DracoArte · ${state.unlockedMuseumCount}/${state.totalMuseumCount}",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        // ---------- BOTON PILDORA ELEGANTE (Opción 3) ----------
        Button(
            onClick = onStudyClick,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFF1F5F9),
                contentColor = Color(0xFF020617),
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Estudiar",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
            )
        }
    }
}

@Composable
private fun ZenStreakBadge(
    streak: Int,
    isHot: Boolean,
    showPlusOne: Boolean,
) {
    val iconColor by animateColorAsState(
        targetValue = if (isHot) ZenCyan else Color(0xFF64748B),
        animationSpec = tween(350),
        label = "zenStreakIcon",
    )
    val textColor by animateColorAsState(
        targetValue = if (isHot) Color(0xFFE2E8F0) else Color(0xFF64748B),
        animationSpec = tween(350),
        label = "zenStreakText",
    )

    Box(contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Racha",
                tint = iconColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "$streak",
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        AnimatedVisibility(
            visible = showPlusOne,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.offset(x = 14.dp, y = (-14).dp),
        ) {
            Text(
                text = "+1",
                color = DracoGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun ProfileHeaderButton(
    avatarUrl: String?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "Mi Perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Mi Perfil",
                tint = Color(0xFFCBD5E1),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    MaterialTheme(colorScheme = AppColorScheme) {
        HomeContent(
            state = HomeUiState(
                userName = "Santiago",
                currentStreak = 5,
                dailyXp = 0,
                dailyGoal = 100,
                dracoPhrase = "Draco aún está en frío hoy. Completa una lección o inicia un enfoque.",
                unlockedMuseumCount = 2,
                totalMuseumCount = 6,
            ),
            onStudyClick = {},
            onMuseumClick = {},
            onProfileClick = {},
        )
    }
}

fun getDracoMotivationalPhrase(dailyXp: Int, dailyGoal: Int): String {
    val safeGoal = dailyGoal.coerceAtLeast(1)
    val progress = (dailyXp.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)

    val noXpPhrases = listOf(
        "Draco aún está en frío hoy. Completa una lección o inicia un enfoque.",
        "Draco te está esperando. Una lección puede encender su energía.",
        "Hoy Draco aún no ha recibido XP. ¿Empezamos con una sesión corta?",
        "Aún no empieza la aventura de hoy. Draco confía en tu primer paso.",
    )

    val lowXpPhrases = listOf(
        "Bien hecho. Draco ya empezó a recuperar energía hoy.",
        "Cada minuto de enfoque y cada XP cuenta en esta aventura.",
        "Buen inicio. Una lección más y Draco estará todavía más motivado.",
    )

    val halfXpPhrases = listOf(
        "Muy bien. Draco ya superó la mitad de su energía diaria.",
        "Vas excelente. Estás muy cerca de completar la meta del día.",
        "Tu constancia está dando resultados. Un último esfuerzo y lo logras.",
    )

    val completedPhrases = listOf(
        "Meta diaria completada. Draco está al máximo nivel hoy.",
        "Misión cumplida. Draco está orgulloso de tu esfuerzo de hoy.",
        "Excelente trabajo. Hoy completaste toda la energía diaria.",
    )

    return when {
        dailyXp <= 0 -> noXpPhrases.random()
        progress < 0.5f -> lowXpPhrases.random()
        progress < 1f -> halfXpPhrases.random()
        else -> completedPhrases.random()
    }
}

fun getDracoTapPhrase(tapCount: Int): String {
    val reactions = listOf(
        "Draco está recargando fuego para tu próxima sesión.",
        "Listo para programar. ¿Arrancamos un Dracomodoro?",
        "Cada lección completada desbloquea reliquias en tu museo.",
        "Draco confía en tu constancia. Un bloque de enfoque más.",
        "Choca esas garras. Sigamos sumando XP hoy.",
    )
    return reactions[(tapCount - 1).coerceAtLeast(0) % reactions.size]
}

@Composable
fun DracoVideo(videoRes: Int) {
    val context = LocalContext.current

    val exoPlayer = remember(videoRes) {
        ExoPlayer.Builder(context).build().apply {
            val uri = Uri.parse("android.resource://${context.packageName}/$videoRes")
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = {
            PlayerView(it).apply {
                useController = false
            }
        },
        update = { playerView ->
            playerView.player = exoPlayer
        },
        modifier = Modifier.size(180.dp)
    )
}
