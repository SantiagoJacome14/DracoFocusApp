package co.edu.unab.dracofocusapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.edu.unab.dracofocusapp.theme.DracoCyan
import io.github.sceneview.Scene
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Visor 3D interactivo de Draco usando Google Filament / SceneView.
 * Permite rotar el modelo 360° con el dedo y cae de forma segura a [DracoMascot]
 * si el dispositivo no soporta el renderizador 3D o falla la carga del asset.
 */
@Composable
fun Draco3DViewer(
    mood: DracoMood,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    assetPath: String = "draco3d.glb",
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    var modelInstance by remember(assetPath) { mutableStateOf<ModelInstance?>(null) }
    var loadFailed by remember(assetPath) { mutableStateOf(false) }

    LaunchedEffect(assetPath, modelLoader) {
        loadFailed = false
        try {
            val loaded = withContext(Dispatchers.IO) {
                modelLoader.createModelInstance(assetFileLocation = assetPath)
            }
            modelInstance = loaded
        } catch (_: Throwable) {
            loadFailed = true
        }
    }

    if (loadFailed) {
        DracoMascot(mood = mood, size = size, modifier = modifier)
        return
    }

    val containerModifier = if (modifier == Modifier) Modifier.size(size) else modifier

    val instance = modelInstance
    if (instance == null) {
        Box(
            modifier = containerModifier,
            contentAlignment = Alignment.Center,
        ) {
            DracoMascot(mood = mood, size = size * 0.8f, showBadge = false)
            CircularProgressIndicator(
                color = DracoCyan,
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
            )
        }
        return
    }

    val modelNode = remember(instance) {
        ModelNode(
            modelInstance = instance,
            scaleToUnits = 1.45f,
            centerOrigin = Position(0f, -0.15f, 0f),
        )
    }

    val cameraNode = rememberCameraNode(engine) {
        position = Position(x = 0f, y = 0.05f, z = 2.5f)
    }

    val cameraManipulator = rememberCameraManipulator(
        orbitHomePosition = cameraNode.worldPosition,
    )

    val childNodes = rememberNodes {
        add(modelNode)
    }

    var yawAngle by remember { mutableStateOf(0f) }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center,
    ) {
        Scene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            cameraNode = cameraNode,
            cameraManipulator = cameraManipulator,
            childNodes = childNodes,
            isOpaque = false,
            onFrame = {
                yawAngle = (yawAngle + 0.35f) % 360f
                modelNode.rotation = Rotation(x = 0f, y = yawAngle, z = 0f)
            },
        )
    }
}
