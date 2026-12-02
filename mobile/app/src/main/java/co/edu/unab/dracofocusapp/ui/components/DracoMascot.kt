package co.edu.unab.dracofocusapp.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
 * Estados emocionales y de actividad de Draco.
 * Desacoplado del asset final para poder conectar renders 3D o Lottie en el futuro.
 */
enum class DracoMood(
    val badgeLabel: String,
    val accentColor: Color,
    val floatAmplitudeDp: Float,
    val cycleDurationMs: Int,
) {
    IDLE("Listo", DracoCyan, floatAmplitudeDp = 5f, cycleDurationMs = 2600),
    FOCUSING("Enfocado", DracoCyan, floatAmplitudeDp = 3.5f, cycleDurationMs = 1900),
    RESTING("Descansando", DracoGreen, floatAmplitudeDp = 4f, cycleDurationMs = 3000),
    STREAK_FIRE("¡En racha!", Color(0xFFFFB74D), floatAmplitudeDp = 6.5f, cycleDurationMs = 1700),
    CELEBRATING("¡Meta lograda!", DracoGreen, floatAmplitudeDp = 8f, cycleDurationMs = 1400),
    SLEEPY("Esperando XP", Color(0xFF7C8DB5), floatAmplitudeDp = 2.5f, cycleDurationMs = 3400),
}

@Composable
fun DracoMascot(
    mood: DracoMood,
    modifier: Modifier = Modifier,
    size: Dp = 136.dp,
    showBadge: Boolean = true,
    @DrawableRes drawableRes: Int = R.drawable.dragon_dracofocus1,
) {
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
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = mood.cycleDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dracoBreath",
    )

    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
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
            modifier = Modifier.size(size),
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
                targetState = mood,
                transitionSpec = {
                    (fadeIn(tween(300)) + scaleIn(initialScale = 0.9f, animationSpec = tween(300))) togetherWith
                        (fadeOut(tween(200)) + scaleOut(targetScale = 0.92f, animationSpec = tween(200)))
                },
                label = "dracoMoodTransition",
            ) { _ ->
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = "Draco (${mood.badgeLabel})",
                    modifier = Modifier
                        .size(size * 0.84f)
                        .graphicsLayer {
                            translationY = floatOffset.dp.toPx()
                            scaleX = breathScale
                            scaleY = breathScale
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
            DracoMascot(mood = DracoMood.STREAK_FIRE, size = 110.dp)
        }
    }
}
