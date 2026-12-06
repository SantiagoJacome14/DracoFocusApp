package co.edu.unab.dracofocusapp.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.unab.dracofocusapp.R
import co.edu.unab.dracofocusapp.theme.AppColorScheme
import co.edu.unab.dracofocusapp.theme.DracoCardBg
import co.edu.unab.dracofocusapp.theme.DracoCyan
import co.edu.unab.dracofocusapp.theme.DracoGreen
import co.edu.unab.dracofocusapp.theme.DracoNavyDark

/**
 * Estados emocionales y de actividad de Draco usando sus poses 3D optimizadas.
 */
enum class DracoMood(
    val badgeLabel: String,
    val accentColor: Color,
    val floatAmplitudeDp: Float,
    val cycleDurationMs: Int,
    @DrawableRes val defaultDrawable: Int,
) {
    IDLE("Listo", Color(0xFF67E8F9), floatAmplitudeDp = 5f, cycleDurationMs = 2800, R.drawable.draco_3d_front),
    FOCUSING("Enfocado", DracoCyan, floatAmplitudeDp = 3.5f, cycleDurationMs = 2100, R.drawable.draco_3d_front),
    RESTING("Descansando", DracoGreen, floatAmplitudeDp = 4f, cycleDurationMs = 3000, R.drawable.draco_3d_coffee),
    STREAK_FIRE("¡En racha!", Color(0xFFFFB74D), floatAmplitudeDp = 6f, cycleDurationMs = 1900, R.drawable.draco_3d_happy),
    CELEBRATING("¡Meta lograda!", DracoGreen, floatAmplitudeDp = 7f, cycleDurationMs = 1600, R.drawable.draco_3d_happy),
    SLEEPY("Esperando XP", Color(0xFF67E8F9), floatAmplitudeDp = 3.5f, cycleDurationMs = 3400, R.drawable.draco_3d_front),
}

@Composable
fun DracoMascot(
    mood: DracoMood,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
    showBadge: Boolean = true,
    onTap: (() -> Unit)? = null,
    @DrawableRes drawableRes: Int? = null,
) {
    val resolvedRes = drawableRes ?: mood.defaultDrawable
    val haptics = LocalHapticFeedback.current
    var tapTrigger by remember { mutableIntStateOf(0) }
    val tapBounce = remember { Animatable(1f) }

    LaunchedEffect(tapTrigger) {
        if (tapTrigger > 0) {
            tapBounce.snapTo(1f)
            tapBounce.animateTo(
                targetValue = 1.12f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
            )
            tapBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
            )
        }
    }

    val accentColor by animateColorAsState(
        targetValue = mood.accentColor,
        animationSpec = tween(durationMillis = 500),
        label = "dracoAccent",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "dracoMotion")

    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -mood.floatAmplitudeDp,
        targetValue = mood.floatAmplitudeDp,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = mood.cycleDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dracoFloat",
    )

    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = mood.cycleDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dracoBreath",
    )

    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = mood.cycleDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dracoAura",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (onTap != null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            tapTrigger += 1
                            onTap()
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = auraAlpha),
                            accentColor.copy(alpha = auraAlpha * 0.25f),
                            Color.Transparent,
                        ),
                    ),
                )
            }

            AnimatedContent(
                targetState = resolvedRes,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260))) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
                },
                label = "dracoPoseTransition",
            ) { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "Draco (${mood.badgeLabel})",
                    modifier = Modifier
                        .size(size * 0.86f)
                        .graphicsLayer {
                            translationY = floatOffset.dp.toPx()
                            val combinedScale = breathScale * tapBounce.value
                            scaleX = combinedScale
                            scaleY = combinedScale
                        },
                )
            }
        }

        if (showBadge) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(DracoCardBg.copy(alpha = 0.9f), RoundedCornerShape(999.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = mood.badgeLabel,
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DracoMascotPreview() {
    MaterialTheme(colorScheme = AppColorScheme) {
        Row(
            modifier = Modifier
                .background(DracoNavyDark)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DracoMascot(mood = DracoMood.FOCUSING, size = 110.dp)
            DracoMascot(mood = DracoMood.RESTING, size = 110.dp)
            DracoMascot(mood = DracoMood.CELEBRATING, size = 110.dp)
        }
    }
}
