package co.edu.unab.dracofocusapp.ui.Pomodoro

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import co.edu.unab.dracofocusapp.theme.AppColorScheme
import co.edu.unab.dracofocusapp.theme.DracoGreen
import co.edu.unab.dracofocusapp.ui.components.Draco3DViewer
import co.edu.unab.dracofocusapp.ui.components.DracoMascot
import co.edu.unab.dracofocusapp.ui.components.DracoMood
import co.edu.unab.dracofocusapp.util.SoundEffect
import co.edu.unab.dracofocusapp.util.SoundManager
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroUiState
import co.edu.unab.dracofocusapp.viewmodel.DracomodoroViewModel
import co.edu.unab.dracofocusapp.viewmodel.PomodoroMode
import co.edu.unab.dracofocusapp.viewmodel.PomodoroStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ZenBg = Color(0xFF0D1117)
private val ZenCyan = Color(0xFF67E8F9)
private val ZenCard = Color(0xFF161B22)

@Composable
fun DracomodoroScreen(
    viewModel: DracomodoroViewModel,
    onBack: () -> Unit = {},
    onNavigateToLessons: () -> Unit = {},
) {
    val uiState = viewModel.uiState
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* si la niega, simplemente no se muestran notificaciones de cambio de fase */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val totalPhaseSeconds = (if (uiState.mode == PomodoroMode.WORK) uiState.workMinutes else uiState.restMinutes)
        .coerceAtLeast(1) * 60

    DracomodoroContent(
        uiState = uiState,
        totalPhaseSeconds = totalPhaseSeconds,
        onStartOrResume = {
            SoundManager.play(context, SoundEffect.TIMER_START)
            if (uiState.status == PomodoroStatus.PAUSED) viewModel.onResume()
            else viewModel.onStart()
        },
        onPause = { viewModel.onPause() },
        onReset = { viewModel.onReset() },
        onSkipPhase = { viewModel.onSkipPhase() },
        onAdjustWork = { viewModel.adjustWorkMinutes(it) },
        onAdjustRest = { viewModel.adjustRestMinutes(it) },
        onApplyPreset = { workDelta, restDelta ->
            if (workDelta != 0) viewModel.adjustWorkMinutes(workDelta)
            if (restDelta != 0) viewModel.adjustRestMinutes(restDelta)
        },
        onNavigateToLessons = onNavigateToLessons,
        mascotSlot = { mood ->
            Draco3DViewer(
                mood = mood,
                size = 136.dp,
                showMoodBadge = true,
            )
        },
    )
}

@Composable
fun DracomodoroContent(
    uiState: DracomodoroUiState,
    totalPhaseSeconds: Int = (if (uiState.mode == PomodoroMode.WORK) uiState.workMinutes else uiState.restMinutes).coerceAtLeast(1) * 60,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSkipPhase: () -> Unit,
    onAdjustWork: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onApplyPreset: (workDelta: Int, restDelta: Int) -> Unit = { _, _ -> },
    onNavigateToLessons: () -> Unit = {},
    mascotSlot: @Composable (DracoMood) -> Unit = { mood ->
        DracoMascot(mood = mood, size = 136.dp, showBadge = true)
    },
) {
    if (!uiState.isInitialized) {
        Box(
            modifier = Modifier.fillMaxSize().background(ZenBg),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ZenCyan)
        }
        return
    }

    val haptics = LocalHapticFeedback.current
    val isWorkMode = uiState.mode == PomodoroMode.WORK
    val isRunning = uiState.status == PomodoroStatus.RUNNING
    val accentColor by animateColorAsState(
        targetValue = if (isWorkMode) ZenCyan else DracoGreen,
        animationSpec = tween(durationMillis = 450),
        label = "pomoAccent",
    )

    val dracoMood = when {
        uiState.status == PomodoroStatus.COMPLETED -> DracoMood.CELEBRATING
        isRunning && isWorkMode -> DracoMood.FOCUSING
        !isWorkMode -> DracoMood.RESTING
        uiState.status == PomodoroStatus.PAUSED -> DracoMood.SLEEPY
        else -> DracoMood.IDLE
    }

    val rawProgress = (uiState.secondsLeft.toFloat() / totalPhaseSeconds.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = rawProgress * 360f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "pomoSweep",
    )

    val timeDisplay = String.format(Locale.getDefault(), "%02d:%02d", uiState.secondsLeft / 60, uiState.secondsLeft % 60)

    var dismissedLessonPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.status) {
        if (uiState.status == PomodoroStatus.IDLE || uiState.status == PomodoroStatus.COMPLETED) {
            dismissedLessonPrompt = false
        }
    }

    val circleScale = remember { Animatable(1f) }
    var isFirstModeRender by remember { mutableStateOf(true) }
    LaunchedEffect(uiState.mode) {
        if (isFirstModeRender) {
            isFirstModeRender = false
        } else {
            launch {
                circleScale.snapTo(1f)
                circleScale.animateTo(1.08f, tween(200))
                circleScale.animateTo(1f, tween(320))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZenBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header minimalista
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Dracomodoro",
                color = Color(0xFFF1F5F9),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            AnimatedContent(
                targetState = isWorkMode,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "modeLabel",
            ) { workMode ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = if (workMode) "Enfoque" else "Descanso",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedVisibility(
            visible = isRunning && isWorkMode && !dismissedLessonPrompt,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(18.dp),
                color = ZenCard,
                border = BorderStroke(1.dp, ZenCyan.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Enfoque iniciado",
                        color = ZenCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "¿Practicas una lección mientras corre el tiempo?",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onNavigateToLessons,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZenCyan,
                                contentColor = ZenBg,
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Text(
                                text = "Ir a Lecciones →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        TextButton(
                            onClick = { dismissedLessonPrompt = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Solo cronómetro",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        // Draco 3D reactivo
        mascotSlot(dracoMood)

        Spacer(modifier = Modifier.height(16.dp))

        // Anillo circular animado
        Box(
            modifier = Modifier
                .size(214.dp)
                .scale(circleScale.value),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = Color(0xFF1E293B),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, accentColor.copy(alpha = 0.65f), accentColor)),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeDisplay,
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = when (uiState.status) {
                        PomodoroStatus.RUNNING -> "En curso"
                        PomodoroStatus.PAUSED -> "En pausa"
                        PomodoroStatus.COMPLETED -> "Completado"
                        PomodoroStatus.IDLE -> "Listo"
                    },
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Controles principales (Píldora blanca + Reiniciar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (isRunning) onPause() else onStartOrResume()
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) ZenCard else Color(0xFFF1F5F9),
                    contentColor = if (isRunning) Color.White else Color(0xFF020617),
                ),
                border = if (isRunning) BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isRunning) "Pausar" else if (uiState.status == PomodoroStatus.PAUSED) "Reanudar" else "Iniciar",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReset()
                },
                shape = RoundedCornerShape(999.dp),
                color = ZenCard,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reiniciar",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        SkipPhaseButton(
            isWorkMode = isWorkMode,
            onSkip = onSkipPhase,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Presets rápidos cuando está IDLE
        if (uiState.status == PomodoroStatus.IDLE) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                PresetChip(
                    label = "25 / 5",
                    selected = uiState.workMinutes == 25 && uiState.restMinutes == 5,
                    onClick = { onApplyPreset(25 - uiState.workMinutes, 5 - uiState.restMinutes) },
                )
                PresetChip(
                    label = "50 / 10",
                    selected = uiState.workMinutes == 50 && uiState.restMinutes == 10,
                    onClick = { onApplyPreset(50 - uiState.workMinutes, 10 - uiState.restMinutes) },
                )
            }
        }

        // Ajustadores de tiempo
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TimeAdjuster(
                label = "TRABAJO",
                value = uiState.workMinutes,
                color = ZenCyan,
                enabled = uiState.status == PomodoroStatus.IDLE,
                onDelta = onAdjustWork,
            )
            TimeAdjuster(
                label = "DESCANSO",
                value = uiState.restMinutes,
                color = DracoGreen,
                enabled = uiState.status == PomodoroStatus.IDLE,
                onDelta = onAdjustRest,
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) ZenCyan.copy(alpha = 0.16f) else ZenCard,
        border = BorderStroke(
            1.dp,
            if (selected) ZenCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.1f),
        ),
    ) {
        Text(
            text = label,
            color = if (selected) ZenCyan else Color(0xFF94A3B8),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/**
 * Botón para saltar a la otra fase (trabajo <-> descanso). Tras usarlo, se bloquea
 * 3 segundos (con cuenta regresiva visible) para evitar saltos en cadena por error.
 */
@Composable
fun SkipPhaseButton(
    isWorkMode: Boolean,
    onSkip: () -> Unit
) {
    var cooldownSeconds by remember { mutableStateOf(0) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds -= 1
        }
    }

    val canSkip = cooldownSeconds == 0
    TextButton(
        onClick = {
            onSkip()
            cooldownSeconds = 3
        },
        enabled = canSkip,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            if (canSkip) {
                if (isWorkMode) "Saltar trabajo →" else "Saltar descanso →"
            } else {
                "Podrás saltar de nuevo en ${cooldownSeconds}s"
            },
            color = if (canSkip) Color(0xFF94A3B8) else Color(0xFF475569),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun TimeAdjuster(
    label: String,
    value: Int,
    color: Color,
    enabled: Boolean,
    onDelta: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ZenCard)
            .border(1.dp, color.copy(alpha = if (enabled) 0.25f else 0.08f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            color = if (enabled) Color(0xFF94A3B8) else Color(0xFF475569),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            RepeatingIconButton(
                onClick = { onDelta(-1) },
                enabled = enabled,
                icon = Icons.Default.Remove,
                contentDescription = "Menos",
                tint = if (enabled) Color.White else Color(0xFF475569)
            )
            Text(
                "$value",
                color = if (enabled) Color.White else Color(0xFF64748B),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            RepeatingIconButton(
                onClick = { onDelta(1) },
                enabled = enabled,
                icon = Icons.Default.Add,
                contentDescription = "Más",
                tint = if (enabled) Color.White else Color(0xFF475569)
            )
        }
    }
}

/**
 * IconButton que repite onClick mientras se mantenga presionado
 * (tras un breve delay inicial), en vez de solo reaccionar a un tap.
 */
@Composable
fun RepeatingIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    icon: ImageVector,
    contentDescription: String,
    tint: Color
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed, enabled) {
        if (isPressed && enabled) {
            delay(350L)
            while (isPressed) {
                onClick()
                delay(100L)
            }
        }
    }

    IconButton(onClick = onClick, enabled = enabled, interactionSource = interactionSource) {
        Icon(icon, contentDescription, tint = tint)
    }
}

@Preview(showBackground = true)
@Composable
private fun DracomodoroContentPreview() {
    MaterialTheme(colorScheme = AppColorScheme) {
        DracomodoroContent(
            uiState = DracomodoroUiState(
                status = PomodoroStatus.IDLE,
                mode = PomodoroMode.WORK,
                secondsLeft = 25 * 60,
                workMinutes = 25,
                restMinutes = 5,
                isInitialized = true,
            ),
            onStartOrResume = {},
            onPause = {},
            onReset = {},
            onSkipPhase = {},
            onAdjustWork = {},
            onAdjustRest = {},
        )
    }
}
