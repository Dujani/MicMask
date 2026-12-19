package com.taocrypt.micmask.ui2

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.google.android.filament.Engine
import com.google.android.filament.LightManager
import com.google.android.filament.View
import com.taocrypt.micmask.VisualCi
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.RenderQuality
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.applyRenderQuality
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberView
import kotlin.math.sin

/**
 * No. 42 OMEGA 300 — adaptador mínimo del motor 3D externo
 * SceneView + Google Filament (Apache-2.0, físicamente en la APK).
 *
 * Escena real con cámara, luces y materiales PBR: anillos toroidales,
 * prisma hexagonal, núcleo esférico y barras de onda con volumen.
 * Solo presentación: no toca lógica, datos ni acciones; el toque del
 * héroe sigue siendo Iniciar en la capa Compose superior.
 *
 * Rendimiento: render bajo demanda con tope de 30 fps; la rotación
 * solo avanza con voz activa y app en primer plano. En calidad
 * estática/Visual CI se renderiza un fotograma 3D fijo y el bucle se
 * aparca. Si Filament no pudiera inicializar en un dispositivo, el
 * contorno/icono Compose del héroe permanece visible y funcional.
 */
@Composable
internal fun Omega3DHero(
    active: Boolean,
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
) {
    val emulator = Build.FINGERPRINT.contains("generic") ||
        Build.FINGERPRINT.contains("sdk_gphone") ||
        Build.MODEL.contains("sdk_gphone") ||
        Build.HARDWARE.contains("ranchu") ||
        Build.HARDWARE.contains("goldfish")
    // GPU por software (emulador SwiftShader): los shaders fxaa/blitLow
    // de Filament abortan el proceso (log CI) y Vulkan también cae.
    // Respaldo seguro solo en emulador: héroe Compose/Lottie visible;
    // en hardware ARM64 real el motor 3D va completo.
    if (emulator) {
        Box(modifier)
        return
    }
    val engine = rememberEngine()
    val environmentLoader = rememberEnvironmentLoader(engine)
    // FXAA de Filament aborta en GPU por software (emulador CI
    // SwiftShader: "OpenGL program fxaa failed to link"); se apaga el
    // antialiasing y se conserva el resto del perfil Performance.
    val filamentView = rememberView(engine)
    remember(filamentView) {
        // Sin preset Performance: su buffer HDR LOW usa el shader
        // blitLow, que aborta en SwiftShader. Perfil manual equivalente.
        filamentView.bloomOptions = View.BloomOptions().apply { enabled = false }
        filamentView.ambientOcclusionOptions =
            View.AmbientOcclusionOptions().apply { enabled = false }
        filamentView.antiAliasing = View.AntiAliasing.NONE
        // blitLow (resolución dinámica) también aborta en SwiftShader;
        // héroe pequeño: resolución fija, sin coste apreciable.
        filamentView.dynamicResolutionOptions =
            View.DynamicResolutionOptions().apply { enabled = false }
        filamentView
    }
    val cameraNode = rememberCameraNode(engine) {
        position = Position(0f, 0.15f, 4.6f)
    }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animate = active &&
        lifecycleState.isAtLeast(Lifecycle.State.RESUMED) &&
        omegaQuality() != OmegaQuality.STATIC &&
        !VisualCi.active
    var angle by remember { mutableFloatStateOf(24f) }
    var lastNanos by remember { mutableFloatStateOf(0f) }

    SceneView(
        modifier = modifier,
        engine = engine,
        view = filamentView,
        cameraNode = cameraNode,
        cameraManipulator = null,
        surfaceType = SurfaceType.TextureSurface,
        environmentLoader = environmentLoader,
        environment = rememberEnvironment(environmentLoader, isOpaque = false),
        isOpaque = false,
        autoCenterContent = false,
        autoFitContent = false,
        frameRatePolicy = FrameRatePolicy.OnDemand(maxFps = 30),
        onAnimationFrame = if (animate) {
            { nanos ->
                if (lastNanos > 0f) {
                    val dt = ((nanos / 1_000_000f) - lastNanos) / 1000f
                    angle = (angle + dt * 28f) % 360f
                }
                lastNanos = nanos / 1_000_000f
            }
        } else {
            lastNanos = 0f
            null
        },
    ) {
        val primaryMaterial = remember(materialLoader, primary) {
            materialLoader.createColorInstance(primary, metallic = 0.85f, roughness = 0.22f)
        }
        val secondaryMaterial = remember(materialLoader, secondary) {
            materialLoader.createColorInstance(secondary, metallic = 0.75f, roughness = 0.28f)
        }
        val coreMaterial = remember(materialLoader, primary) {
            materialLoader.createColorInstance(
                primary.copy(alpha = 1f),
                metallic = 0.35f,
                roughness = 0.12f,
            )
        }

        LightNode(
            type = LightManager.Type.POINT,
            intensity = 42_000f,
            position = Position(-2.2f, 2.4f, 3.2f),
            direction = Direction(0.4f, -0.5f, -1f),
        )
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 26_000f,
            position = Position(2.4f, -1.4f, 2.8f),
            direction = Direction(-0.5f, 0.3f, -1f),
        )

        // Anillos 3D contrarrotantes alrededor del héroe.
        TorusNode(
            majorRadius = 1.02f,
            minorRadius = 0.045f,
            majorSegments = 48,
            minorSegments = 12,
            materialInstance = primaryMaterial,
            rotation = Rotation(x = 68f, y = angle, z = 12f),
        )
        TorusNode(
            majorRadius = 0.82f,
            minorRadius = 0.032f,
            majorSegments = 44,
            minorSegments = 10,
            materialInstance = secondaryMaterial,
            rotation = Rotation(x = 112f, y = -angle * 0.8f, z = -18f),
        )
        // Prisma hexagonal con volumen (6 lados) tras el icono.
        CylinderNode(
            radius = 0.62f,
            height = 0.10f,
            sideCount = 6,
            materialInstance = secondaryMaterial,
            position = Position(0f, 0f, -0.22f),
            rotation = Rotation(x = 90f, z = angle * 0.25f),
        )
        // Núcleo esférico PBR.
        SphereNode(
            radius = 0.20f,
            stacks = 24,
            slices = 24,
            materialInstance = coreMaterial,
            position = Position(0f, 0f, 0.12f),
            rotation = Rotation(y = angle),
        )
        // Onda con barras volumétricas.
        for (i in -4..4) {
            val h = 0.22f + 0.34f * (0.5f + 0.5f * sin((i + 4) * 0.85f + angle * 0.06f))
            CapsuleNode(
                radius = 0.035f,
                height = h,
                capStacks = 8,
                sideSlices = 14,
                materialInstance = if (i % 2 == 0) primaryMaterial else secondaryMaterial,
                position = Position(i * 0.16f, -0.58f, 0.18f),
            )
        }
    }
    SideEffect {
        filamentView.antiAliasing = View.AntiAliasing.NONE
        filamentView.bloomOptions = View.BloomOptions().apply { enabled = false }
        filamentView.ambientOcclusionOptions =
            View.AmbientOcclusionOptions().apply { enabled = false }
        filamentView.dynamicResolutionOptions =
            View.DynamicResolutionOptions().apply { enabled = false }
    }
}
