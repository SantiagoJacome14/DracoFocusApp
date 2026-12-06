package co.edu.unab.dracofocusapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.unab.dracofocusapp.theme.DracoCyan
import io.github.sceneview.Scene
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberOnGestureListener
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Visor 3D interactivo de Draco usando Google Filament / SceneView (~1.9 MB).
 * Adapta postura, movimiento y efectos de aura/partículas según [DracoMood],
 * permite rotar 360° con el dedo y hace un giro alegre al tocarlo.
 */
@Composable
fun Draco3DViewer(
    mood: DracoMood,
    modifier: Modifier = Modifier,
    size: Dp = 216.dp,
    assetPath: String = "draco3d.glb",
    showMoodBadge: Boolean = false,
    onTap: () -> Unit = {},
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val haptics = LocalHapticFeedback.current

    var modelInstance by remember(assetPath) { mutableStateOf<ModelInstance?>(null) }
    var loadFailed by remember(assetPath) { mutableStateOf(false) }
    var tapTrigger by remember { mutableIntStateOf(0) }

    val accentColor by animateColorAsState(
        targetValue = mood.accentColor,
        animationSpec = tween(450),
        label = "draco3dAccent",
    )

    val bounceScale = remember { Animatable(1f) }
    val tapSpin = remember { Animatable(0f) }

    LaunchedEffect(mood) {
        if (mood == DracoMood.CELEBRATING) {
            tapSpin.snapTo(0f)
            tapSpin.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 850),
            )
            tapSpin.snapTo(0f)
        }
    }

    LaunchedEffect(tapTrigger) {
        if (tapTrigger > 0) {
            bounceScale.snapTo(1f)
            bounceScale.animateTo(
                targetValue = 1.12f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
            )
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
            )
        }
    }

    LaunchedEffect(tapTrigger) {
        if (tapTrigger > 0) {
            tapSpin.snapTo(0f)
            tapSpin.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 650),
            )
            tapSpin.snapTo(0f)
        }
    }

    LaunchedEffect(assetPath, modelLoader) {
        loadFailed = false
        try {
            modelInstance = modelLoader.loadModelInstance(fileLocation = assetPath)
        } catch (_: Throwable) {
            loadFailed = true
        }
    }

    val containerModifier = (if (modifier == Modifier) Modifier.size(size) else modifier)
        .clip(RoundedCornerShape(24.dp))

    if (loadFailed) {
        DracoMascot(mood = mood, size = size, showBadge = showMoodBadge, onTap = onTap, modifier = containerModifier)
        return
    }

    val instance = modelInstance
    if (instance == null) {
        Box(
            modifier = containerModifier,
            contentAlignment = Alignment.Center,
        ) {
            DracoMascot(mood = mood, size = size * 0.85f, showBadge = false)
            CircularProgressIndicator(
                color = DracoCyan,
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
            )
        }
        return
    }

    val modelNode = remember(instance) {
        ModelNode(
            modelInstance = instance,
            scaleToUnits = 1.22f,
            centerOrigin = Position(0f, 0f, 0f),
        )
    }

    val cameraNode = rememberCameraNode(engine) {
        position = Position(x = 0f, y = 0.02f, z = 2.65f)
    }

    val cameraManipulator = rememberCameraManipulator(
        orbitHomePosition = cameraNode.worldPosition,
    )

    val childNodes = rememberNodes {
        add(modelNode)
    }

    var elapsedFrames by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center,
    ) {
        // Aura + partículas reactivas según estado de ánimo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pulse = 0.16f + 0.09f * sin(elapsedFrames * 1.4f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = pulse),
                        accentColor.copy(alpha = pulse * 0.28f),
                        Color.Transparent,
                    ),
                ),
            )

            when (mood) {
                DracoMood.STREAK_FIRE -> {
                    // Chispas doradas ascendentes
                    for (i in 0..5) {
                        val phase = (elapsedFrames * 0.6f + i * 0.9f) % 1f
                        val x = this.size.width * (0.22f + 0.11f * i + 0.03f * sin(elapsedFrames + i))
                        val y = this.size.height * (0.85f - phase * 0.68f)
                        drawCircle(
                            color = Color(0xFFFFB74D).copy(alpha = (1f - phase) * 0.65f),
                            radius = (2.5f + (i % 2) * 1.5f).dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
                DracoMood.CELEBRATING -> {
                    // Destellos orbitales alegres
                    for (i in 0..5) {
                        val angle = elapsedFrames * 1.2f + i * 1.05f
                        val r = this.size.minDimension * 0.38f
                        val x = center.x + cos(angle) * r
                        val y = center.y + sin(angle) * r * 0.7f
                        drawCircle(
                            color = accentColor.copy(alpha = 0.55f),
                            radius = 3.dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
                else -> Unit
            }
        }

        Scene(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = bounceScale.value
                    scaleY = bounceScale.value
                },
            engine = engine,
            modelLoader = modelLoader,
            cameraNode = cameraNode,
            cameraManipulator = cameraManipulator,
            childNodes = childNodes,
            isOpaque = false,
            onGestureListener = rememberOnGestureListener(
                onSingleTapConfirmed = { _, _ ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    tapTrigger += 1
                    onTap()
                },
            ),
            onFrame = {
                val speed = when (mood) {
                    DracoMood.SLEEPY -> 0.02f
                    DracoMood.RESTING -> 0.025f
                    DracoMood.FOCUSING -> 0.03f
                    DracoMood.IDLE -> 0.035f
                    DracoMood.STREAK_FIRE -> 0.05f
                    DracoMood.CELEBRATING -> 0.065f
                }
                elapsedFrames += speed

                val (posY, rotX, rotY, rotZ) = when (mood) {
                    DracoMood.SLEEPY -> Quad(
                        -0.07f + sin(elapsedFrames) * 0.014f,
                        22f + sin(elapsedFrames) * 3f,
                        sin(elapsedFrames * 0.45f) * 5f,
                        0f,
                    )
                    DracoMood.FOCUSING -> Quad(
                        sin(elapsedFrames) * 0.012f,
                        -4f,
                        sin(elapsedFrames * 0.6f) * 3.5f,
                        0f,
                    )
                    DracoMood.RESTING -> Quad(
                        sin(elapsedFrames) * 0.024f,
                        4f,
                        sin(elapsedFrames * 0.5f) * 9f,
                        sin(elapsedFrames * 0.8f) * 4.5f,
                    )
                    DracoMood.STREAK_FIRE -> Quad(
                        0.02f + sin(elapsedFrames) * 0.032f,
                        -6f,
                        sin(elapsedFrames * 0.9f) * 12f,
                        0f,
                    )
                    DracoMood.CELEBRATING -> Quad(
                        abs(sin(elapsedFrames * 1.5f)) * 0.085f,
                        -6f,
                        sin(elapsedFrames * 1.2f) * 18f,
                        sin(elapsedFrames * 1.5f) * 5f,
                    )
                    DracoMood.IDLE -> Quad(
                        sin(elapsedFrames) * 0.024f,
                        0f,
                        sin(elapsedFrames * 0.7f) * 8f,
                        0f,
                    )
                }

                modelNode.position = Position(x = 0f, y = posY, z = 0f)
                modelNode.rotation = Rotation(x = rotX, y = rotY + tapSpin.value, z = rotZ)
                modelNode.scale = Scale(bounceScale.value)
            },
        )

        if (mood == DracoMood.SLEEPY) {
            val zOffset = (sin(elapsedFrames) * 5f).dp
            Text(
                text = "Z z",
                color = Color(0xFF94A3B8).copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp + zOffset.coerceAtLeast(0.dp), end = 24.dp),
            )
        }

        if (showMoodBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .background(Color(0xFF0D1117).copy(alpha = 0.82f), RoundedCornerShape(999.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = mood.badgeLabel,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)
