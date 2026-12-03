package co.edu.unab.dracofocusapp.ui.Draco

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import co.edu.unab.dracofocusapp.R
import co.edu.unab.dracofocusapp.main.BottomNavItem
import co.edu.unab.dracofocusapp.museum.MuseumCatalog
import co.edu.unab.dracofocusapp.navigation.AppRoutes
import co.edu.unab.dracofocusapp.theme.AppColorScheme
import co.edu.unab.dracofocusapp.theme.DracoCardBg
import co.edu.unab.dracofocusapp.theme.DracoCyan
import co.edu.unab.dracofocusapp.theme.DracoGradientBackground
import co.edu.unab.dracofocusapp.theme.DracoGreen
import co.edu.unab.dracofocusapp.ui.components.Draco3DViewer
import co.edu.unab.dracofocusapp.ui.components.DracoMood
import co.edu.unab.dracofocusapp.viewmodel.ProfileViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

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

@Composable
fun HomeScreen(
    navController: NavController,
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
        else kotlinx.coroutines.flow.flowOf(emptySet())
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

    val dracoMood = remember(dailyProgress, profileState.currentStreak) {
        when {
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
        onMuseumClick = { navigateTab(AppRoutes.MUSEO_DRACARTE) },
        onProfileClick = onProfileClick,
        mascotContent = {
            Draco3DViewer(
                mood = dracoMood,
                modifier = Modifier.fillMaxSize(0.76f),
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
        Image(
            painter = painterResource(id = R.drawable.dragon_dracofocus1),
            contentDescription = "Draco",
            modifier = Modifier.fillMaxSize(0.72f),
        )
    },
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.dailyProgress,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "xpRingProgress",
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DracoGradientBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // ---------- HEADER (Estilo 8: Brand + Racha fría/caliente + Perfil) ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "DracoFocus",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                    )
                    StreakHeaderPill(
                        streak = state.currentStreak,
                        isHot = state.isStreakHot,
                        showPlusOne = showStreakBoost,
                    )
                }

                ProfileHeaderButton(
                    avatarUrl = state.avatarUrl,
                    onClick = onProfileClick,
                )
            }

            Spacer(Modifier.height(14.dp))

            // ---------- HERO: DRACO 3D + ANILLO XP + MUSEO CHIP ----------
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 264.dp)
                        .fillMaxWidth(0.72f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 9.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.08f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(DracoCyan, DracoGreen, DracoCyan)),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }

                    mascotContent()
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DracoCardBg,
                    border = BorderStroke(1.dp, DracoCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.offset(y = (-10).dp),
                ) {
                    Text(
                        text = "${state.dailyXp} / ${state.dailyGoal} XP hoy",
                        color = DracoCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = state.dracoPhrase,
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

                Spacer(Modifier.height(14.dp))

                MuseumChip(
                    unlockedCount = state.unlockedMuseumCount,
                    totalCount = state.totalMuseumCount,
                    onClick = onMuseumClick,
                )
            }

            Spacer(Modifier.height(20.dp))

            // ---------- CTA UNICO TACTIL 3D (Estilo 6) ----------
            TactilePlayButton(
                label = "Estudiar",
                onClick = onStudyClick,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StreakHeaderPill(
    streak: Int,
    isHot: Boolean,
    showPlusOne: Boolean,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isHot) Color(0xFFFFA726).copy(alpha = 0.2f) else Color(0xFF94A3B8).copy(alpha = 0.13f),
        animationSpec = tween(400),
        label = "streakBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHot) Color(0xFFFFB74D).copy(alpha = 0.78f) else Color(0xFF94A3B8).copy(alpha = 0.3f),
        animationSpec = tween(400),
        label = "streakBorder",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isHot) Color(0xFFFFD180) else Color(0xFF94A3B8),
        animationSpec = tween(400),
        label = "streakContent",
    )

    Box(contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Racha",
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "$streak",
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        AnimatedVisibility(
            visible = showPlusOne,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.offset(x = 18.dp, y = (-16).dp),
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
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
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
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun MuseumChip(
    unlockedCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = Color(0xFFF5C451),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Museo DracoArte · $unlockedCount/$totalCount",
                color = Color(0xFFE2E8F0),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TactilePlayButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = tween(durationMillis = 80),
        label = "tactilePress",
    )

    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0EA5B7)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp)
                .offset(y = pressOffset)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF5BF2FF), DracoCyan),
                    )
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF061423),
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = label,
                    color = Color(0xFF061423),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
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
                dailyXp = 65,
                dailyGoal = 100,
                dracoPhrase = "Draco está listo. ¿Hacemos una sesión corta?",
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
