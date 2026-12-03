package co.edu.unab.dracofocusapp.ui.Draco

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import co.edu.unab.dracofocusapp.DracoFocusApplication
import co.edu.unab.dracofocusapp.R
import co.edu.unab.dracofocusapp.main.BottomNavItem
import co.edu.unab.dracofocusapp.theme.AppColorScheme
import co.edu.unab.dracofocusapp.ui.components.Draco3DViewer
import co.edu.unab.dracofocusapp.ui.components.DracoMood
import co.edu.unab.dracofocusapp.viewmodel.ProfileViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@Immutable
data class HomeUiState(
    val userName: String = "",
    val avatarUrl: String? = null,
    val currentStreak: Int = 0,
    val dailyXp: Int = 0,
    val dailyGoal: Int = 100,
    val dracoPhrase: String = "",
) {
    val dailyProgress: Float
        get() = (dailyXp.toFloat() / dailyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

@Composable
fun HomeScreen(navController: NavController) {
    val app = LocalContext.current.applicationContext as DracoFocusApplication
    val profileVm: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(app.apiService))
    val profileState by profileVm.state.collectAsState()
    val sessionXp by app.sessionXpToday.collectAsState()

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
        onLessonsClick = { navigateTab("lecciones") },
        onMuseumClick = { navigateTab("museo_dracarte") },
        onProgressClick = { navigateTab(BottomNavItem.Avances.route) },
        mascotContent = {
            Draco3DViewer(
                mood = dracoMood,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 190.dp, max = 250.dp)
                    .aspectRatio(1.15f),
                onTap = { dracoTapCount += 1 },
            )
        },
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onStudyClick: () -> Unit,
    onLessonsClick: () -> Unit,
    onMuseumClick: () -> Unit,
    onProgressClick: () -> Unit,
    mascotContent: @Composable () -> Unit = {
        Image(
            painter = painterResource(id = R.drawable.dragon_dracofocus1),
            contentDescription = "Draco",
            modifier = Modifier.size(180.dp),
        )
    },
) {
    val dailyXp = state.dailyXp
    val dailyGoal = state.dailyGoal.coerceAtLeast(1)
    val dailyProgress = state.dailyProgress

    val gradientBackground = Brush.verticalGradient(
        listOf(Color(0xFF0B132B), Color(0xFF1C2541))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBackground)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Scroll
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // ---------- SALUDO PERSONALIZADO ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    if (state.avatarUrl.isNullOrBlank()) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_avatar),
                            contentDescription = "Avatar",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    } else {
                        AsyncImage(
                            model = state.avatarUrl,
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.userName.isNotBlank()) "¡Hola, ${state.userName.substringBefore(" ")}!" else "¡Bienvenido de nuevo!",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (state.currentStreak > 0) {
                        Text(
                            text = "🔥 ${state.currentStreak} día${if (state.currentStreak == 1) "" else "s"} seguidos",
                            color = Color(0xFFB0BEC5),
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // CARD INICIAL
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(Color(0xFF0F1A2A)),
                border = BorderStroke(2.dp, Color(0xFF22DDF2))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    mascotContent()

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = state.dracoPhrase,
                        color = Color(0xFFBBD8F4),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // ---------- OBJETIVO DIARIO ----------
            Text("Objetivo Diario", color = Color(0xFF22DDF2), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { dailyProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(12.dp)),
                color = Color(0xFF22DDF2)
            )
            Spacer(Modifier.height(4.dp))
            Text("$dailyXp / $dailyGoal XP hoy", color = Color.White, fontSize = 13.sp)

            Spacer(Modifier.height(30.dp))

            // ---------- BOTONES ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MejorButton("ESTUDIAR", R.drawable.ic_study, Color(0xFF1F0980), Modifier.weight(1f), onStudyClick)
                MejorButton("LECCIONES", R.drawable.ic_book, Color(0xFF22DDF2), Modifier.weight(1f), onLessonsClick)
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MejorButton("MUSEO", R.drawable.ic_museum, Color(0xFF22DDF2), Modifier.weight(1f), onMuseumClick)
                MejorButton("AVANCES", R.drawable.ic_calendar, Color(0xFF1F0980), Modifier.weight(1f), onProgressClick)
            }

            Spacer(Modifier.height(30.dp)) // margen final para que no quede pegado al borde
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
                dracoPhrase = "¡Muy bien! Draco ya tiene más de la mitad de su energía diaria. Sigue así 🐉✨",
            ),
            onStudyClick = {},
            onLessonsClick = {},
            onMuseumClick = {},
            onProgressClick = {},
        )
    }
}

fun getDracoMotivationalPhrase(dailyXp: Int, dailyGoal: Int): String {
    val safeGoal = dailyGoal.coerceAtLeast(1)
    val progress = (dailyXp.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)

    val noXpPhrases = listOf(
        "Draco está un poco triste… todavía no has hecho ninguna lección hoy. Haz una y ayúdalo a recuperar energía 🐉",
        "Draco te está esperando con sus gafitas puestas. Una lección puede animarlo mucho 📚",
        "Hoy Draco aún no ha recibido energía de estudio. ¿Lo ayudas completando una lección?",
        "Draco está algo dormido porque todavía no has estudiado hoy. ¡Despiértalo con una lección!",
        "Tu compañero Draco necesita un poco de XP para sonreír. Empieza con una lección corta.",
        "Draco mira su museo mágico y nota que falta energía hoy. ¡Haz una lección y dale vida!",
        "Aún no empieza la aventura de hoy. Draco confía en que puedes dar el primer paso.",
        "Draco está esperando tu primera misión del día. Una lección es suficiente para comenzar."
    )

    val lowXpPhrases = listOf(
        "¡Bien! Draco ya empezó a recuperar energía. Sigue con otra lección para hacerlo más fuerte ⚡",
        "Draco ya se está animando. Cada XP cuenta en esta aventura.",
        "Vas comenzando muy bien. Draco siente que hoy puede ser un gran día.",
        "La energía de Draco está despertando. Continúa y verás cómo sube tu progreso.",
        "Buen inicio. Una lección más y Draco estará todavía más motivado.",
        "Draco ya notó tu esfuerzo. Sigue avanzando poco a poco.",
        "¡Primeros pasos completados! Ahora sigue alimentando la energía de Draco.",
        "La misión de hoy ya empezó. Draco camina contigo en este reto."
    )

    val halfXpPhrases = listOf(
        "¡Muy bien! Draco ya tiene más de la mitad de su energía diaria. Sigue así 🐉✨",
        "Draco está orgulloso de ti. Ya pasaste la mitad del camino.",
        "Vas excelente. Estás muy cerca de completar la misión del día.",
        "Draco está feliz: tu constancia está dando resultados.",
        "¡Qué buen avance! Solo falta un poco más para que Draco complete su energía.",
        "Draco ya está celebrando tu progreso. No te detengas ahora.",
        "Estás en la mejor parte de la misión. Un último esfuerzo y lo logras.",
        "Draco siente que hoy será un día exitoso. Sigue sumando XP."
    )

    val completedPhrases = listOf(
        "¡Felicidades! Completaste tu meta diaria. Hoy Draco podrá dormir tranquilo 😴🐉",
        "Misión cumplida. Draco está feliz y orgulloso de tu esfuerzo.",
        "¡Excelente trabajo! Hoy le diste a Draco toda la energía que necesitaba.",
        "Draco puede descansar feliz: cumpliste tu objetivo diario.",
        "¡Meta alcanzada! Tu esfuerzo de hoy hizo sonreír a Draco.",
        "Draco está celebrando contigo. Hoy completaste la aventura diaria.",
        "¡Lo lograste! Draco cerrará el día con energía completa.",
        "Hoy Draco duerme tranquilo porque tú cumpliste tu misión de aprendizaje."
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
        "¡Hey! Draco está recargando fuego para tu próxima sesión 🔥",
        "¡Listo para programar! ¿Arrancamos un Dracomodoro? ⏱️",
        "¡Cada lección completada desbloquea piezas en tu museo! 🏛️",
        "Draco confía en tu constancia. ¡Un bloque de enfoque más! ⚡",
        "¡Choca esas garras! Sigamos sumando XP hoy 🐉✨",
    )
    return reactions[(tapCount - 1).coerceAtLeast(0) % reactions.size]
}
@Composable
fun MejorButton(
    text: String,
    icon: Int,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .heightIn(min = 64.dp)
            .height(68.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
    }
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