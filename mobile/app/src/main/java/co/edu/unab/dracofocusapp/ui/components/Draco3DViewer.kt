package co.edu.unab.dracofocusapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import kotlin.math.sin

/**
 * Visor 3D interactivo de Draco usando Google Filament / SceneView con el modelo
 * optimizado (~1.9 MB). Permite rotar 360° con el dedo y reacciona al toque.
 */
@Composable
fun Draco3DViewer(
    mood: DracoMood,
    modifier: Modifier = Modifier,
    size: Dp = 216.dp,
    assetPath: String = "draco3d.glb",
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
    var spinImpulse by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(tapTrigger) {
        if (tapTrigger > 0) {
            spinImpulse = 6.5f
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
        DracoMascot(mood = mood, size = size, showBadge = false, onTap = onTap, modifier = containerModifier)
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

    val tapSpin = remember { Animatable(0f) }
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

    var elapsedFrames by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.22f),
                        accentColor.copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                ),
            )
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
                elapsedFrames += 0.035f
                val idleFloatY = sin(elapsedFrames) * 0.025f
                val gentleSway = sin(elapsedFrames * 0.7f) * 8f
                modelNode.position = Position(x = 0f, y = idleFloatY, z = 0f)
                modelNode.rotation = Rotation(x = 0f, y = gentleSway + tapSpin.value, z = 0f)
                modelNode.scale = Scale(bounceScale.value)
            },
        )
    }
}
