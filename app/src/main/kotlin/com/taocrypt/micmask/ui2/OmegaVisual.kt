package com.taocrypt.micmask.ui2

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.taocrypt.micmask.R
import com.taocrypt.micmask.VisualCi
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * No. 42 OMEGA 300 — adaptador visual (Modo A, solo presentación).
 *
 * Motores externos especializados realmente usados por la interfaz:
 * Haze + Haze Materials para cristal/blur, Miuix Blur para vidrio
 * líquido/AGSL (ya integrado y usado en navegación) y Lottie Compose
 * para la onda vectorial del héroe. Este archivo solo adapta esos
 * motores a los tokens de cada diseño; no contiene lógica funcional,
 * datos, servicios ni comportamiento de MicMask.
 */
internal object OmegaVisual {
    const val HAZE_VERSION = "1.7.3"
    const val MIUIX_VERSION = "0.9.4"
    const val LOTTIE_VERSION = "6.7.1"
    const val SCENEVIEW_VERSION = "4.81.0"
    const val FILAMENT_VERSION = "1.77.3"
    val embeddedEngines = listOf(
        "dev.chrisbanes.haze:haze:$HAZE_VERSION",
        "dev.chrisbanes.haze:haze-materials:$HAZE_VERSION",
        "top.yukonga.miuix.kmp:miuix-blur:$MIUIX_VERSION",
        "com.airbnb.android:lottie-compose:$LOTTIE_VERSION",
        "io.github.sceneview:sceneview:$SCENEVIEW_VERSION",
    )
}

/** Perfil de coste visual: se reduce/suspende sin tocar funciones. */
internal enum class OmegaQuality { FULL, REDUCED, STATIC }

internal fun omegaQuality(sdkInt: Int = Build.VERSION.SDK_INT, visualCi: Boolean = VisualCi.active): OmegaQuality = when {
    visualCi -> OmegaQuality.STATIC
    sdkInt >= 33 -> OmegaQuality.FULL
    sdkInt >= 31 -> OmegaQuality.REDUCED
    else -> OmegaQuality.STATIC
}

/**
 * Parámetros de material por familia de referencia. Alimentan textura,
 * reflejo, bisel y densidad hexagonal del material futurista para que
 * cristal, metal, carbono, pastel, perla y madera no se vean iguales.
 */
internal data class OmegaMaterialProfile(
    val textureAlpha: Float,
    val sheenAlpha: Float,
    val bevelAlpha: Float,
    val hexScale: Float,
    val glowBoost: Float,
)

internal fun omegaMaterialProfile(material: DesignMaterial): OmegaMaterialProfile = when (material) {
    DesignMaterial.NEON_GLASS -> OmegaMaterialProfile(1.18f, 0.24f, 0.52f, 0.92f, 1.12f)
    DesignMaterial.GLASS -> OmegaMaterialProfile(1.05f, 0.22f, 0.46f, 1.00f, 1.04f)
    DesignMaterial.METAL -> OmegaMaterialProfile(1.12f, 0.18f, 0.58f, 1.18f, 1.00f)
    DesignMaterial.CARBON -> OmegaMaterialProfile(1.28f, 0.15f, 0.62f, 0.82f, 0.96f)
    DesignMaterial.PEARL -> OmegaMaterialProfile(0.72f, 0.24f, 0.34f, 1.35f, 0.82f)
    DesignMaterial.PASTEL -> OmegaMaterialProfile(0.62f, 0.16f, 0.30f, 1.45f, 0.76f)
    DesignMaterial.WOOD -> OmegaMaterialProfile(0.92f, 0.10f, 0.42f, 1.55f, 0.88f)
    DesignMaterial.MATTE -> OmegaMaterialProfile(0.88f, 0.12f, 0.48f, 1.12f, 1.00f)
}

/**
 * Preset de cristal Haze Materials adaptado al contenedor real del
 * diseño/Personalización. En Android <12 Haze degrada a tinte; el
 * llamador conserva además su fondo opaco de reserva.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun omegaHazeStyle(containerColor: Color, strong: Boolean = false): HazeStyle =
    if (strong) HazeMaterials.regular(containerColor) else HazeMaterials.thin(containerColor)

/**
 * Onda OMEGA renderizada por Lottie desde un recurso local incluido en
 * la APK. Solo se anima en primer plano y cuando la voz está activa;
 * en captura CI queda en un fotograma fijo para comparar sin azar.
 * Al salir de composición, Lottie libera su composición/animación.
 */
@Composable
internal fun OmegaLottieWave(
    active: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.omega_wave),
    )
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val playing = active &&
        lifecycleState.isAtLeast(Lifecycle.State.RESUMED) &&
        omegaQuality() != OmegaQuality.STATIC
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = playing,
        restartOnPlay = false,
        speed = if (omegaQuality() == OmegaQuality.REDUCED) 0.72f else 1f,
    )
    val dynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.COLOR_FILTER,
            value = { PorterDuffColorFilter(tint.toArgb(), PorterDuff.Mode.SRC_IN) },
            keyPath = arrayOf("**"),
        ),
    )
    LottieAnimation(
        composition = composition,
        progress = { if (VisualCi.active) 0.35f else progress },
        modifier = modifier,
        dynamicProperties = dynamicProperties,
    )
}
